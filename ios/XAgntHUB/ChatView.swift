import SwiftUI

struct ChatView: View {
    @EnvironmentObject var store: HubStore
    @State private var conversationID: UUID? = nil
    @State private var input = ""
    @State private var modelID: UUID? = nil
    @State private var agentID: UUID? = nil
    @State private var controllerMode = false
    @State private var sending = false
    @State private var sendTask: Task<Void, Never>? = nil
    @State private var showHistory = false

    private var conversation: Conversation? { store.conversations.first { $0.id == conversationID } }
    private var model: ModelConfig? { store.model(byID: modelID) ?? store.usableModels.first }

    var body: some View {
        VStack(spacing: 10) {
            header
            ScrollViewReader { proxy in
                ScrollView {
                    VStack(alignment: .leading, spacing: 14) {
                        if let conv = conversation {
                            ForEach(conv.messages) { message in bubble(message).id(message.id) }
                        } else {
                            EmptyHint(text: store.usableModels.isEmpty
                                ? "还没有可用模型。先到个人中心填入 API Key、启用并测试连接。"
                                : "新对话：选好模型（或总控协作）后输入问题发送。")
                        }
                        Spacer(minLength: 8)
                    }
                    .padding(.horizontal, 18).padding(.top, 6)
                }
                .onChange(of: conversation?.messages.count ?? 0) { _, _ in
                    if let last = conversation?.messages.last {
                        withAnimation { proxy.scrollTo(last.id, anchor: .bottom) }
                    }
                }
            }
            inputBar.padding(.horizontal, 14).padding(.bottom, 76)
        }
        .sheet(isPresented: $showHistory) { historySheet }
        .onAppear { if modelID == nil { modelID = store.usableModels.first?.id } }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("AI 对话").font(.largeTitle.weight(.bold))
                Spacer()
                Button { showHistory = true } label: { Image(systemName: "clock.arrow.circlepath").font(.title3) }
                Button { conversationID = nil } label: { Image(systemName: "square.and.pencil").font(.title3) }
            }
            HStack(spacing: 8) {
                Menu {
                    ForEach(store.usableModels) { m in
                        Button(m.name) { modelID = m.id }
                    }
                } label: {
                    chip(model?.name ?? "未选择模型", "cpu")
                }
                Menu {
                    Button("不指定 Agent") { agentID = nil }
                    ForEach(store.agents.filter { $0.enabled }) { a in
                        Button(a.name) { agentID = a.id }
                    }
                } label: {
                    chip(store.agents.first { $0.id == agentID }?.name ?? "指定 Agent", "person")
                }
                Button { controllerMode.toggle() } label: {
                    chip("总控协作", "person.3", active: controllerMode)
                }
                Spacer()
            }
        }
        .padding(.horizontal, 18).padding(.top, 14)
    }

    private func chip(_ text: String, _ icon: String, active: Bool = false) -> some View {
        HStack(spacing: 5) {
            Image(systemName: icon).font(.caption)
            Text(text).font(.caption.weight(.semibold)).lineLimit(1)
        }
        .padding(.horizontal, 12).padding(.vertical, 8)
        .background(active ? Color.primary.opacity(0.85) : Color.primary.opacity(0.07), in: Capsule())
        .foregroundStyle(active ? Color(.systemBackground) : Color.primary)
    }

    private func bubble(_ message: ChatMessage) -> some View {
        Group {
            if message.role == "user" {
                HStack {
                    Spacer(minLength: 48)
                    Text(message.content)
                        .padding(.horizontal, 16).padding(.vertical, 11)
                        .background(Color.primary.opacity(0.08),
                                    in: RoundedRectangle(cornerRadius: 24, style: .continuous))
                }
            } else if message.isProcess {
                Text(message.content)
                    .font(.footnote).foregroundStyle(.secondary)
                    .padding(.horizontal, 14).padding(.vertical, 9)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            } else {
                Text(message.content.isEmpty ? "思考中…" : message.content)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .textSelection(.enabled)
            }
        }
    }

    private var inputBar: some View {
        HStack(alignment: .bottom, spacing: 10) {
            TextField(controllerMode ? "给总控派一个任务…" : "输入消息…", text: $input, axis: .vertical)
                .lineLimit(1...5)
                .padding(.horizontal, 16).padding(.vertical, 11)
                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 26, style: .continuous)
                    .strokeBorder(Color.white.opacity(0.4), lineWidth: 1))
            Button {
                if sending { sendTask?.cancel() } else { send() }
            } label: {
                Image(systemName: sending ? "stop.fill" : "arrow.up")
                    .font(.body.weight(.bold))
                    .frame(width: 44, height: 44)
                    .background(Color.primary, in: Circle())
                    .foregroundStyle(Color(.systemBackground))
            }
            .disabled(!sending && input.trimmingCharacters(in: .whitespaces).isEmpty)
        }
    }

    private var historySheet: some View {
        NavigationStack {
            List {
                ForEach(store.conversations) { conv in
                    Button {
                        conversationID = conv.id; showHistory = false
                    } label: {
                        VStack(alignment: .leading) {
                            Text(conv.title).lineLimit(1)
                            Text("\(conv.messages.count) 条消息").font(.caption).foregroundStyle(.secondary)
                        }
                    }
                }
                .onDelete { offsets in
                    let ids = offsets.map { store.conversations[$0].id }
                    store.conversations.removeAll { ids.contains($0.id) }
                    if let cid = conversationID, ids.contains(cid) { conversationID = nil }
                    store.save()
                }
            }
            .navigationTitle("对话历史")
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("完成") { showHistory = false } } }
        }
    }

    // MARK: - Sending

    private func ensureConversation(firstText: String) -> UUID {
        if let id = conversationID, store.conversations.contains(where: { $0.id == id }) { return id }
        let conv = Conversation(title: String(firstText.prefix(24)))
        store.conversations.insert(conv, at: 0)
        conversationID = conv.id
        return conv.id
    }

    private func append(_ message: ChatMessage, to id: UUID) {
        guard let idx = store.conversations.firstIndex(where: { $0.id == id }) else { return }
        store.conversations[idx].messages.append(message)
        store.save()
    }

    private func updateMessage(_ messageID: UUID, in convID: UUID, content: String) {
        guard let cIdx = store.conversations.firstIndex(where: { $0.id == convID }),
              let mIdx = store.conversations[cIdx].messages.firstIndex(where: { $0.id == messageID }) else { return }
        store.conversations[cIdx].messages[mIdx].content = content
    }

    private func send() {
        let text = input.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty, let model else { return }
        input = ""
        let convID = ensureConversation(firstText: text)
        append(ChatMessage(role: "user", content: text), to: convID)
        sending = true
        sendTask = Task { @MainActor in
            defer { sending = false }
            do {
                if controllerMode { try await runController(convID: convID, task: text, controller: model) }
                else { try await runChat(convID: convID, model: model) }
            } catch is CancellationError {
                append(ChatMessage(role: "assistant", content: "已停止。", isProcess: true), to: convID)
            } catch {
                let msg = (error as? LocalizedError)?.errorDescription ?? "发送失败"
                append(ChatMessage(role: "assistant", content: "⚠️ \(msg)"), to: convID)
            }
            store.save()
        }
    }

    private func contextTurns(convID: UUID, system: String?) -> [ChatTurn] {
        var turns: [ChatTurn] = []
        if let system, !system.isEmpty { turns.append(ChatTurn(role: "system", content: system)) }
        let history = (conversation?.messages ?? []).filter { !$0.isProcess && !$0.content.isEmpty }
        for message in history.suffix(20) {
            turns.append(ChatTurn(role: message.role == "user" ? "user" : "assistant", content: message.content))
        }
        return turns
    }

    private func runChat(convID: UUID, model: ModelConfig) async throws {
        let agent = store.agents.first { $0.id == agentID }
        let placeholder = ChatMessage(role: "assistant", content: "")
        append(placeholder, to: convID)
        var accumulated = ""
        do {
            _ = try await APIClient.stream(model: model, key: store.apiKey(for: model),
                                           turns: contextTurns(convID: convID, system: agent?.prompt)) { piece in
                accumulated += piece
                Task { @MainActor in self.updateMessage(placeholder.id, in: convID, content: accumulated) }
            }
            updateMessage(placeholder.id, in: convID, content: accumulated)
            store.recordCall(modelID: model.id)
        } catch {
            if accumulated.isEmpty {
                updateMessage(placeholder.id, in: convID, content: "")
                if let cIdx = store.conversations.firstIndex(where: { $0.id == convID }) {
                    store.conversations[cIdx].messages.removeAll { $0.id == placeholder.id }
                }
            }
            throw error
        }
    }

    /// 总控协作：controller decomposes → agents execute sequentially with real
    /// APIs (results passed forward) → controller integrates (streaming).
    private func runController(convID: UUID, task: String, controller: ModelConfig) async throws {
        let enabledAgents = store.agents.filter { $0.enabled }
        guard !enabledAgents.isEmpty else {
            append(ChatMessage(role: "assistant", content: "没有已启用的 Agent，先到 Agent 管理启用。", isProcess: true), to: convID)
            return
        }
        append(ChatMessage(role: "assistant", content: "🧭 总控正在拆解任务…", isProcess: true), to: convID)
        let names = enabledAgents.map { $0.name }.joined(separator: "、")
        let planText = try await APIClient.complete(
            model: controller, key: store.apiKey(for: controller),
            turns: [ChatTurn(role: "system", content: "你是总控。把用户任务拆成最多 4 个子任务并分配给 Agent。可用 Agent：\(names)。严格每行输出：Agent名|子任务。不要输出其他内容。"),
                    ChatTurn(role: "user", content: task)])
        store.recordCall(modelID: controller.id)
        var plan: [(Agent, String)] = []
        for line in planText.split(separator: "\n") {
            let parts = line.split(separator: "|", maxSplits: 1)
            guard parts.count == 2 else { continue }
            let name = parts[0].trimmingCharacters(in: .whitespaces)
            if let agent = enabledAgents.first(where: { $0.name == name || $0.name.contains(name) || name.contains($0.name) }) {
                plan.append((agent, String(parts[1]).trimmingCharacters(in: .whitespaces)))
            }
            if plan.count >= 4 { break }
        }
        if plan.isEmpty {
            plan = enabledAgents.prefix(2).map { ($0, task) }
            append(ChatMessage(role: "assistant", content: "总控未给出可解析计划，按角色分配给前 \(plan.count) 个 Agent。", isProcess: true), to: convID)
        }
        append(ChatMessage(role: "assistant",
                           content: "📋 计划：\n" + plan.map { "· \($0.0.name)：\($0.1)" }.joined(separator: "\n"),
                           isProcess: true), to: convID)
        var results: [String] = []
        for (agent, subtask) in plan {
            try Task.checkCancellation()
            append(ChatMessage(role: "assistant", content: "▶ \(agent.name) 执行中…", isProcess: true), to: convID)
            let bound = store.model(byID: agent.modelConfigID)
            let useModel = (bound != nil && store.usableModels.contains(bound!)) ? bound! : controller
            let prior = results.isEmpty ? "" : "\n\n前面 Agent 的结果：\n" + results.joined(separator: "\n---\n")
            let result = try await APIClient.complete(
                model: useModel, key: store.apiKey(for: useModel),
                turns: [ChatTurn(role: "system", content: agent.prompt),
                        ChatTurn(role: "user", content: "总任务：\(task)\n你的子任务：\(subtask)\(prior)")])
            store.recordCall(modelID: useModel.id)
            results.append("【\(agent.name)】\(result)")
            append(ChatMessage(role: "assistant", content: "✓ \(agent.name) 完成", isProcess: true), to: convID)
        }
        try Task.checkCancellation()
        let placeholder = ChatMessage(role: "assistant", content: "")
        append(placeholder, to: convID)
        var accumulated = ""
        _ = try await APIClient.stream(
            model: controller, key: store.apiKey(for: controller),
            turns: [ChatTurn(role: "system", content: "你是总控，整合各 Agent 的结果，给用户最终成果。"),
                    ChatTurn(role: "user", content: "任务：\(task)\n\n各 Agent 结果：\n" + results.joined(separator: "\n---\n"))]) { piece in
            accumulated += piece
            Task { @MainActor in self.updateMessage(placeholder.id, in: convID, content: accumulated) }
        }
        updateMessage(placeholder.id, in: convID, content: accumulated)
        store.recordCall(modelID: controller.id)
    }
}
