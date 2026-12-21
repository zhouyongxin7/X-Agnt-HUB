import SwiftUI

struct RootView: View {
    @EnvironmentObject var store: HubStore
    @State private var tab = 0
    private let tabs: [(String, String)] = [
        ("首页", "house.fill"), ("AI 对话", "bubble.left.and.bubble.right.fill"),
        ("Agent 管理", "person.3.fill"), ("自动化", "bolt.fill"), ("个人中心", "person.crop.circle.fill")
    ]
    var body: some View {
        ZStack(alignment: .bottom) {
            Group {
                switch tab {
                case 0: HomeView(goTab: { tab = $0 })
                case 1: ChatView()
                case 2: AgentsView()
                case 3: AutomationView()
                default: ProfileView()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            tabBar.padding(.horizontal, 18).padding(.bottom, 6)
        }
        .background(Color(.systemGroupedBackground).ignoresSafeArea())
    }

    private var tabBar: some View {
        GeometryReader { geo in
            let itemW = geo.size.width / CGFloat(tabs.count)
            ZStack(alignment: .leading) {
                Capsule().fill(.ultraThinMaterial)
                    .overlay(Capsule().strokeBorder(Color.white.opacity(0.45), lineWidth: 1))
                Capsule()
                    .fill(Color.primary.opacity(0.10))
                    .overlay(Capsule().strokeBorder(Color.white.opacity(0.7), lineWidth: 1))
                    .frame(width: itemW - 6, height: 50)
                    .offset(x: itemW * CGFloat(tab) + 3)
                    .animation(.spring(response: 0.42, dampingFraction: 0.42), value: tab)
                HStack(spacing: 0) {
                    ForEach(tabs.indices, id: \.self) { i in
                        VStack(spacing: 2) {
                            Image(systemName: tabs[i].1).font(.system(size: 18))
                            Text(tabs[i].0).font(.system(size: 10, weight: tab == i ? .semibold : .regular))
                        }
                        .foregroundStyle(tab == i ? Color.primary : Color.secondary)
                        .frame(width: itemW, height: 56)
                        .contentShape(Rectangle())
                        .onTapGesture { tab = i }
                    }
                }
            }
            .gesture(DragGesture(minimumDistance: 8).onChanged { value in
                let idx = Int((value.location.x / itemW).rounded(.down))
                tab = min(max(idx, 0), tabs.count - 1)
            })
        }
        .frame(height: 56)
    }
}
