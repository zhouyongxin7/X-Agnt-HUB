import Foundation

struct ChatTurn { let role: String; let content: String }

enum APIError: LocalizedError {
    case message(String)
    var errorDescription: String? { if case .message(let m) = self { return m }; return nil }
}

/// OpenAI-compatible chat completions client (same adapter contract as Android).
enum APIClient {
    private static let maxCompletionTokenProviders: Set<String> = ["openai", "kimi", "qwen", "grok", "groq", "minimax"]

    private static func endpoint(_ baseURL: String) throws -> URL {
        var base = baseURL.trimmingCharacters(in: .whitespaces)
        while base.hasSuffix("/") { base.removeLast() }
        if base.isEmpty { throw APIError.message("接口地址为空，请先填写 Base URL") }
        let full = base.hasSuffix("/chat/completions") ? base : base + "/chat/completions"
        guard let url = URL(string: full) else { throw APIError.message("接口地址格式不正确") }
        return url
    }

    private static func request(model: ModelConfig, key: String, turns: [ChatTurn],
                                stream: Bool, tokenBudget: Int?) throws -> URLRequest {
        var req = URLRequest(url: try endpoint(model.baseURL))
        req.httpMethod = "POST"
        req.timeoutInterval = 120
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        let trimmedKey = key.trimmingCharacters(in: .whitespacesAndNewlines)
        if !trimmedKey.isEmpty { req.setValue("Bearer \(trimmedKey)", forHTTPHeaderField: "Authorization") }
        var body: [String: Any] = [
            "model": model.modelID,
            "messages": turns.map { ["role": $0.role, "content": $0.content] },
            "stream": stream
        ]
        if let budget = tokenBudget {
            if maxCompletionTokenProviders.contains(model.provider) {
                body["max_completion_tokens"] = budget
            } else if model.provider != "custom" {
                body["max_tokens"] = budget
            }
        }
        // Default temperature is not sent (several vendors reject/fix it);
        // only a user-changed value goes out, matching the Android build.
        if abs(model.temperature - 0.7) > 0.001 { body["temperature"] = model.temperature }
        req.httpBody = try JSONSerialization.data(withJSONObject: body)
        return req
    }

    private static func httpError(status: Int, data: Data) -> APIError {
        var detail = ""
        if let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
           let err = obj["error"] as? [String: Any], let msg = err["message"] as? String {
            detail = "：" + String(msg.prefix(160))
        }
        switch status {
        case 401, 403: return .message("API Key 无效或无权限（HTTP \(status)）\(detail)")
        case 404: return .message("接口或模型不存在（HTTP 404），检查 Base URL 与模型 ID\(detail)")
        case 429: return .message("请求被限流或余额/额度不足（HTTP 429）\(detail)")
        case 500...599: return .message("厂商服务异常（HTTP \(status)），稍后再试\(detail)")
        default: return .message("请求失败（HTTP \(status)）\(detail)")
        }
    }

    private static func extractContent(_ data: Data) -> String? {
        guard let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let choices = obj["choices"] as? [[String: Any]],
              let first = choices.first,
              let message = first["message"] as? [String: Any] else { return nil }
        if let text = message["content"] as? String { return text }
        if let parts = message["content"] as? [[String: Any]] {
            return parts.compactMap { $0["text"] as? String }.joined()
        }
        return nil
    }

    /// Non-streaming completion (connection test, agents, automation).
    static func complete(model: ModelConfig, key: String, turns: [ChatTurn],
                         tokenBudget: Int? = nil) async throws -> String {
        let req = try request(model: model, key: key, turns: turns, stream: false, tokenBudget: tokenBudget)
        let (data, response): (Data, URLResponse)
        do { (data, response) = try await URLSession.shared.data(for: req) }
        catch let e as URLError {
            throw APIError.message(e.code == .notConnectedToInternet ? "网络未连接" : "网络请求失败：\(e.localizedDescription)")
        }
        guard let http = response as? HTTPURLResponse else { throw APIError.message("无响应") }
        guard http.statusCode == 200 else { throw httpError(status: http.statusCode, data: data) }
        guard let content = extractContent(data), !content.isEmpty else {
            throw APIError.message("模型返回为空")
        }
        return content
    }

    /// Streaming completion; onDelta receives incremental text.
    static func stream(model: ModelConfig, key: String, turns: [ChatTurn],
                       onDelta: @escaping (String) -> Void) async throws -> String {
        let req = try request(model: model, key: key, turns: turns, stream: true, tokenBudget: nil)
        let (bytes, response): (URLSession.AsyncBytes, URLResponse)
        do { (bytes, response) = try await URLSession.shared.bytes(for: req) }
        catch let e as URLError {
            throw APIError.message(e.code == .notConnectedToInternet ? "网络未连接" : "网络请求失败：\(e.localizedDescription)")
        }
        guard let http = response as? HTTPURLResponse else { throw APIError.message("无响应") }
        if http.statusCode != 200 {
            var data = Data()
            for try await byte in bytes { data.append(byte); if data.count > 8192 { break } }
            throw httpError(status: http.statusCode, data: data)
        }
        var full = ""
        for try await line in bytes.lines {
            try Task.checkCancellation()
            guard line.hasPrefix("data:") else { continue }
            let payload = String(line.dropFirst(5)).trimmingCharacters(in: .whitespaces)
            if payload == "[DONE]" { break }
            guard let data = payload.data(using: .utf8),
                  let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { continue }
            if let err = obj["error"] as? [String: Any], let msg = err["message"] as? String {
                throw APIError.message("模型返回错误：\(String(msg.prefix(160)))")
            }
            guard let choices = obj["choices"] as? [[String: Any]],
                  let delta = choices.first?["delta"] as? [String: Any] else { continue }
            var piece = ""
            if let text = delta["content"] as? String { piece = text }
            else if let parts = delta["content"] as? [[String: Any]] {
                piece = parts.compactMap { $0["text"] as? String }.joined()
            }
            if !piece.isEmpty { full += piece; onDelta(piece) }
        }
        if full.isEmpty { throw APIError.message("模型返回为空") }
        return full
    }

    /// Real minimal chat completion as the connection test (1024 budget so
    /// thinking models are not falsely failed, same as Android).
    static func testConnection(model: ModelConfig, key: String) async throws {
        _ = try await complete(model: model, key: key,
                               turns: [ChatTurn(role: "user", content: "ping")],
                               tokenBudget: 1024)
    }
}
