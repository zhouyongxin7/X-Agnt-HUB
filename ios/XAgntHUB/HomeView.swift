import SwiftUI

struct HomeView: View {
    @EnvironmentObject var store: HubStore
    var goTab: (Int) -> Void
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                PageHeader(title: "X Agnt HUB", subtitle: "集成 AI 智能控制")
                GlassCard {
                    VStack(alignment: .leading, spacing: 12) {
                        Text("总控状态").font(.headline)
                        HStack(spacing: 20) {
                            stat("已连接模型", "\(store.connectedCount)/\(store.models.count)")
                            stat("启用 Agent", "\(store.agents.filter { $0.enabled }.count)")
                            stat("累计调用", "\(store.totalCalls)")
                            stat("对话", "\(store.conversations.count)")
                        }
                        Text(store.connectedCount > 0 ? "总控就绪，可在 AI 对话使用总控协作" : "尚未连接模型，去个人中心填入 API Key 并测试连接")
                            .font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                HStack(spacing: 12) {
                    quick("AI 对话", "bubble.left.and.bubble.right.fill") { goTab(1) }
                    quick("Agent 管理", "person.3.fill") { goTab(2) }
                    quick("自动化", "bolt.fill") { goTab(3) }
                }
                Text("模型连接状态").font(.headline)
                ForEach(store.models) { model in
                    GlassCard(padding: 14) {
                        HStack(spacing: 12) {
                            ProviderLogo(model: model, size: 40)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(model.name).font(.body.weight(.semibold)).lineLimit(1)
                                Text(model.modelID.isEmpty ? "未填写模型 ID" : model.modelID)
                                    .font(.caption).foregroundStyle(.secondary).lineLimit(1)
                            }
                            Spacer()
                            StatusDot(connected: model.lastTestOk, configured: store.hasKey(model), isOn: model.enabled)
                            Text(store.statusText(model)).font(.caption).foregroundStyle(.secondary)
                        }
                    }
                }
                if !store.conversations.isEmpty {
                    Text("最近对话").font(.headline)
                    ForEach(store.conversations.prefix(5)) { conv in
                        GlassCard(padding: 14) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(conv.title).font(.body.weight(.medium)).lineLimit(1)
                                Text("\(conv.messages.count) 条消息").font(.caption).foregroundStyle(.secondary)
                            }
                        }
                    }
                }
                Spacer(minLength: 84)
            }
            .padding(20)
        }
    }
    private func stat(_ label: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(value).font(.title3.weight(.bold))
            Text(label).font(.caption).foregroundStyle(.secondary)
        }
    }
    private func quick(_ title: String, _ icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 8) {
                Image(systemName: icon).font(.title3)
                Text(title).font(.caption.weight(.semibold))
            }
            .frame(maxWidth: .infinity).padding(.vertical, 16)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous)
                .strokeBorder(Color.white.opacity(0.4), lineWidth: 1))
        }
        .buttonStyle(.plain)
    }
}
