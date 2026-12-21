import SwiftUI

struct ProfileView: View {
    @EnvironmentObject var store: HubStore
    @Environment(\.openURL) var openURL
    @State private var editing: ModelConfig? = nil
    @State private var testingID: UUID? = nil
    @State private var toast: String? = nil

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                PageHeader(title: "个人中心", subtitle: "API 管理 · 模型管理")
                ForEach([("free", "免费"), ("freemium", "有免费额度"), ("paid", "付费")], id: \.0) { tier, title in
                    let group = store.models.filter { $0.tier == tier }
                    if !group.isEmpty {
                        Text(title).font(.headline)
                        ForEach(group) { model in modelCard(model) }
                    }
                }
                aboutCard
                Spacer(minLength: 84)
            }
            .padding(20)
        }
        .sheet(item: $editing) { model in ModelEditor(model: model) }
        .alert("提示", isPresented: Binding(get: { toast != nil }, set: { if !$0 { toast = nil } })) {
            Button("好") { toast = nil }
        } message: { Text(toast ?? "") }
    }

    private func modelCard(_ model: ModelConfig) -> some View {
        GlassCard(padding: 18) {
            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 14) {
                    ProviderLogo(model: model, size: 52)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(model.name).font(.title3.weight(.bold)).lineLimit(1)
                        Text(model.modelID.isEmpty ? "未填写模型 ID" : model.modelID)
                            .font(.caption).foregroundStyle(.secondary).lineLimit(1)
                    }
                    Spacer()
                    Toggle("", isOn: binding(model)).labelsHidden().tint(.green)
                        .scaleEffect(1.15)
                }
                HStack(spacing: 8) {
                    TierBadge(tier: model.tier)
                    StatusDot(connected: model.lastTestOk, configured: store.hasKey(model), isOn: model.enabled)
                    Text(store.statusText(model)).font(.caption).foregroundStyle(.secondary)
                    Text("调用 \(model.callCount) 次").font(.caption).foregroundStyle(.secondary)
                    Spacer()
                    Button("编辑") { editing = model }
                    if model.provider == "custom" {
                        Button("删除", role: .destructive) { store.deleteModel(model) }
                    }
                }
                .font(.subheadline.weight(.semibold))
                if let note = model.preset?.note, !note.isEmpty {
                    Text(note).font(.caption).foregroundStyle(.secondary)
                }
                HStack(spacing: 12) {
                    if let keyURL = model.preset?.keyURL, !keyURL.isEmpty, let url = URL(string: keyURL) {
                        Button("申请 API Key") { openURL(url) }
                            .buttonStyle(.bordered)
                    }
                    Button(testingID == model.id ? "测试中…" : "测试连接") { test(model) }
                        .buttonStyle(.borderedProminent)
                        .disabled(testingID != nil)
                }
            }
        }
    }

    private var aboutCard: some View {
        GlassCard {
            VStack(alignment: .leading, spacing: 8) {
                Text("关于").font(.headline)
                Text("X Agnt HUB").font(.title3.weight(.bold))
                Text("版本 V26.12.22 · iOS 移动端 AI 智能中枢")
                    .font(.subheadline).foregroundStyle(.secondary)
                Text("永鑫科技（YONGXIN TECHNOLOGY）").font(.subheadline)
                Text("作者：周永鑫（GitHub: zhouyongxin7）")
                    .font(.subheadline).foregroundStyle(.secondary)
                Button {
                    if let url = URL(string: "https://github.com/zhouyongxin7/X-Agnt-HUB/releases") { openURL(url) }
                } label: {
                    Text("检查版本更新").frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .padding(.top, 6)
            }
        }
    }

    private func binding(_ model: ModelConfig) -> Binding<Bool> {
        Binding(get: { store.models.first { $0.id == model.id }?.enabled ?? false },
                set: { value in
                    if let idx = store.models.firstIndex(where: { $0.id == model.id }) {
                        store.models[idx].enabled = value; store.save()
                    }
                })
    }

    private func test(_ model: ModelConfig) {
        testingID = model.id
        Task { @MainActor in
            defer { testingID = nil }
            var current = model
            do {
                try await APIClient.testConnection(model: model, key: store.apiKey(for: model))
                current.lastTestOk = true; current.lastTestAt = Date()
                store.updateModel(current)
                toast = "\(model.name)：连接成功"
            } catch {
                current.lastTestOk = false; current.lastTestAt = Date()
                store.updateModel(current)
                toast = "\(model.name)：\((error as? LocalizedError)?.errorDescription ?? "连接失败")"
            }
        }
    }
}

struct ModelEditor: View {
    @EnvironmentObject var store: HubStore
    @Environment(\.dismiss) var dismiss
    @State var model: ModelConfig
    @State private var apiKey: String = ""
    var body: some View {
        NavigationStack {
            Form {
                Section("模型") {
                    TextField("名称", text: $model.name)
                    TextField("Base URL", text: $model.baseURL)
                        .autocapitalization(.none).autocorrectionDisabled()
                    TextField("模型 ID", text: $model.modelID)
                        .autocapitalization(.none).autocorrectionDisabled()
                }
                Section("API Key（保存在 iOS 钥匙串）") {
                    SecureField(model.needsKey ? "填入你的 API Key" : "本地模型可不填", text: $apiKey)
                        .autocapitalization(.none).autocorrectionDisabled()
                }
                Section("参数") {
                    HStack {
                        Text("温度 \(model.temperature, specifier: "%.2f")")
                        Slider(value: $model.temperature, in: 0...2, step: 0.05)
                    }
                    Text("默认 0.70 不发送给厂商；改动后才发送。")
                        .font(.caption).foregroundStyle(.secondary)
                    Toggle("启用", isOn: $model.enabled)
                }
            }
            .navigationTitle(model.name)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("取消") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("保存") {
                        let oldKey = store.apiKey(for: model)
                        if apiKey != oldKey { model.lastTestOk = false }
                        store.setAPIKey(apiKey, for: model)
                        store.updateModel(model)
                        dismiss()
                    }
                }
            }
            .onAppear { apiKey = store.apiKey(for: model) }
        }
    }
}
