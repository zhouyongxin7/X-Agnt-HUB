import SwiftUI
import BackgroundTasks

@main
struct XAgntHUBApp: App {
    @StateObject private var store = HubStore()
    init() { AutomationScheduler.register() }
    var body: some Scene {
        WindowGroup { RootView().environmentObject(store) }
    }
}

/// Best-effort periodic automation via BGAppRefreshTask (iOS decides timing).
enum AutomationScheduler {
    static let taskID = "com.zhouyongxin.xagnthub.automation"
    static func register() {
        BGTaskScheduler.shared.register(forTaskWithIdentifier: taskID, using: nil) { task in
            schedule()
            Task { @MainActor in
                let store = HubStore()
                await AutomationRunner.runDue(store: store)
                task.setTaskCompleted(success: true)
            }
        }
    }
    static func schedule(intervalHours: Int = 1) {
        let request = BGAppRefreshTaskRequest(identifier: taskID)
        request.earliestBeginDate = Date(timeIntervalSinceNow: TimeInterval(max(intervalHours, 1)) * 3600)
        try? BGTaskScheduler.shared.submit(request)
    }
}

enum AutomationRunner {
    @MainActor
    static func run(store: HubStore, task: AutomationTask) async {
        var current = task
        guard let model = store.model(byID: task.modelConfigID) ?? store.usableModels.first,
              store.hasKey(model) else {
            current.lastStatus = "失败：无可用模型"; current.lastRunAt = Date()
            replace(store: store, task: current)
            store.logs.insert(AutomationLog(taskID: task.id, success: false, summary: "无可用模型，请先在个人中心配置并启用模型"), at: 0)
            store.save(); return
        }
        do {
            let result = try await APIClient.complete(model: model, key: store.apiKey(for: model),
                                                      turns: [ChatTurn(role: "user", content: task.prompt)])
            store.recordCall(modelID: model.id)
            current.lastStatus = "成功"; current.lastRunAt = Date()
            replace(store: store, task: current)
            store.logs.insert(AutomationLog(taskID: task.id, success: true, summary: result), at: 0)
        } catch {
            current.lastStatus = "失败"; current.lastRunAt = Date()
            replace(store: store, task: current)
            store.logs.insert(AutomationLog(taskID: task.id, success: false,
                                            summary: (error as? LocalizedError)?.errorDescription ?? "运行失败"), at: 0)
        }
        store.save()
    }
    @MainActor
    private static func replace(store: HubStore, task: AutomationTask) {
        if let idx = store.tasks.firstIndex(where: { $0.id == task.id }) { store.tasks[idx] = task }
    }
    @MainActor
    static func runDue(store: HubStore) async {
        for task in store.tasks where task.enabled && task.intervalHours > 0 {
            let due = task.lastRunAt.map { Date().timeIntervalSince($0) >= Double(task.intervalHours) * 3600 } ?? true
            if due { await run(store: store, task: task) }
        }
    }
}
