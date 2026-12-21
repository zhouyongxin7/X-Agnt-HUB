import SwiftUI

struct AgentsView: View {
    @EnvironmentObject var store: HubStore
    @State private var editing: Agent? = nil
    @State private var creating = false
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    PageHeader(title: "Agent 管理", subtitle: "总控 + 专业部门")
                    Button { creating = true } label: { Image(systemName: "plus.circle.fill").font(.title2) }
                }
                ForEach(store.agents) { agent in
                    GlassCard {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Text(agent.name).font(.title3.weight(.bold))
                                Spacer()
                                Toggle("", isOn: binding(agent)).labelsHidden().tint(.green)
                            }
                            Text(agent.role).font(.subheadline).foregroundStyle(.secondary)
                            Text("权限：\(agent.permission)").font(.caption).foregroundStyle(.secondary)
                            Text(boundModelText(agent)).font(.caption).foregroundStyle(.secondary)
                            HStack {
                                Button("编辑") { editing = agent }
                                Spacer()
                                Button("删除", role: .destructive) {
                                    store.agents.removeAll { $0.id == agent.id }; store.save()
                                }
                            }
                            .font(.subheadline.weight(.semibold))
                        }
                    }
                }
                Spacer(minLength: 84)
            }
            .padding(20)
        }
        .sheet(item: $editing) { agent in AgentEditor(agent: agent) { save($0) } }
        .sheet(isPresented: $creating) {
            AgentEditor(agent: Agent(name: "", role: "", prompt: "")) { save($0) }
        }
    }
    private func binding(_ agent: Agent) -> Binding<Bool> {
        Binding(get: { store.agents.first { $0.id == agent.id }?.enabled ?? false },
                set: { value in
                    if let idx = store.agents.firstIndex(where: { $0.id == agent.id }) {
                        store.agents[idx].enabled = value; store.save()
                    }
                })
    }
    private func boundModelText(_ agent: Agent) -> String {
        guard let model = store.model(byID: agent.modelConfigID) else { return "绑定模型：跟随对话选择" }
        return store.usableModels.contains(model) ? "绑定模型：\(model.name)" : "绑定模型：\(model.name)（不可用，协作时跟随总控）"
    }
    private func save(_ agent: Agent) {
        if let idx = store.agents.firstIndex(where: { $0.id == agent.id }) { store.agents[idx] = agent }
        else { store.agents.append(agent) }
        store.save()
    }
}

struct AgentEditor: View {
    @EnvironmentObject var store: HubStore
    @Environment(\.dismiss) var dismiss
    @State var agent: Agent
    var onSave: (Agent) -> Void
    private let permissions = ["仅对话", "可执行自动化", "敏感操作需确认"]
    var body: some View {
        NavigationStack {
            Form {
                Section("基本") {
                    TextField("名称", text: $agent.name)
                    TextField("职责", text: $agent.role)
                }
                Section("系统提示词") {
                    TextEditor(text: $agent.prompt).frame(minHeight: 110)
                }
                Section("绑定模型") {
                    Picker("模型", selection: $agent.modelConfigID) {
                        Text("跟随对话选择").tag(UUID?.none)
                        ForEach(store.models) { model in
                            Text(model.name).tag(UUID?.some(model.id))
                        }
                    }
                }
                Section("权限范围") {
                    Picker("权限", selection: $agent.permission) {
                        ForEach(permissions, id: \.self) { Text($0).tag($0) }
                    }
                    .pickerStyle(.segmented)
                }
            }
            .navigationTitle("Agent")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("取消") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("保存") { onSave(agent); dismiss() }
                        .disabled(agent.name.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }
}
