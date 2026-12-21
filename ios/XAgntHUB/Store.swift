import Foundation
import Security

/// API keys live only in the iOS Keychain, never in the JSON store or source.
enum Keychain {
    private static let service = "com.zhouyongxin.xagnthub.apikeys"
    static func set(_ value: String, account: String) {
        let base: [String: Any] = [kSecClass as String: kSecClassGenericPassword,
                                   kSecAttrService as String: service,
                                   kSecAttrAccount as String: account]
        SecItemDelete(base as CFDictionary)
        if value.isEmpty { return }
        var add = base
        add[kSecValueData as String] = Data(value.utf8)
        add[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlock
        SecItemAdd(add as CFDictionary, nil)
    }
    static func get(account: String) -> String {
        let query: [String: Any] = [kSecClass as String: kSecClassGenericPassword,
                                    kSecAttrService as String: service,
                                    kSecAttrAccount as String: account,
                                    kSecReturnData as String: true,
                                    kSecMatchLimit as String: kSecMatchLimitOne]
        var item: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
              let data = item as? Data else { return "" }
        return String(data: data, encoding: .utf8) ?? ""
    }
}

private struct Persisted: Codable {
    var models: [ModelConfig] = []
    var agents: [Agent] = []
    var conversations: [Conversation] = []
    var tasks: [AutomationTask] = []
    var logs: [AutomationLog] = []
    var totalCalls: Int = 0
}

@MainActor
final class HubStore: ObservableObject {
    @Published var models: [ModelConfig] = []
    @Published var agents: [Agent] = []
    @Published var conversations: [Conversation] = []
    @Published var tasks: [AutomationTask] = []
    @Published var logs: [AutomationLog] = []
    @Published var totalCalls: Int = 0

    private var fileURL: URL {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir.appendingPathComponent("hub-store.json")
    }

    init() { load(); seedIfNeeded() }

    private func load() {
        guard let data = try? Data(contentsOf: fileURL),
              let decoded = try? JSONDecoder().decode(Persisted.self, from: data) else { return }
        models = decoded.models; agents = decoded.agents
        conversations = decoded.conversations; tasks = decoded.tasks
        logs = decoded.logs; totalCalls = decoded.totalCalls
    }

    func save() {
        let persisted = Persisted(models: models, agents: agents, conversations: conversations,
                                  tasks: tasks, logs: logs, totalCalls: totalCalls)
        if let data = try? JSONEncoder().encode(persisted) {
            try? data.write(to: fileURL, options: .atomic)
        }
    }

    private func seedIfNeeded() {
        var changed = false
        for preset in ProviderPresets.all where !models.contains(where: { $0.provider == preset.provider }) {
            models.append(ModelConfig(provider: preset.provider, name: preset.displayName,
                                      baseURL: preset.baseURL, modelID: preset.modelID))
            changed = true
        }
        if agents.isEmpty {
            agents = DepartmentSeeds.all.map { Agent(name: $0.name, role: $0.role, prompt: $0.prompt) }
            changed = true
        }
        if changed { save() }
    }

    func apiKey(for model: ModelConfig) -> String { Keychain.get(account: model.id.uuidString) }
    func setAPIKey(_ key: String, for model: ModelConfig) {
        Keychain.set(key.trimmingCharacters(in: .whitespacesAndNewlines), account: model.id.uuidString)
    }
    func hasKey(_ model: ModelConfig) -> Bool { !model.needsKey || !apiKey(for: model).isEmpty }

    /// Honest connection state: only a passed real test counts as connected.
    func statusText(_ model: ModelConfig) -> String {
        if model.lastTestOk { return "已连接" }
        if hasKey(model) && !model.baseURL.isEmpty && !model.modelID.isEmpty { return "已配置 · 未验证" }
        return "未连接"
    }

    var usableModels: [ModelConfig] { models.filter { $0.enabled && hasKey($0) && !$0.baseURL.isEmpty && !$0.modelID.isEmpty } }
    var connectedCount: Int { models.filter { $0.lastTestOk }.count }

    func model(byID id: UUID?) -> ModelConfig? {
        guard let id else { return nil }
        return models.first { $0.id == id }
    }

    func updateModel(_ model: ModelConfig) {
        if let idx = models.firstIndex(where: { $0.id == model.id }) { models[idx] = model; save() }
    }
    func deleteModel(_ model: ModelConfig) {
        Keychain.set("", account: model.id.uuidString)
        models.removeAll { $0.id == model.id }; save()
    }
    func recordCall(modelID: UUID) {
        totalCalls += 1
        if let idx = models.firstIndex(where: { $0.id == modelID }) { models[idx].callCount += 1 }
        save()
    }
}
