import SwiftUI

struct AutomationView: View {
    @EnvironmentObject var store: HubStore
    @State private var editing: AutomationTask? = nil
    @State private var creating = false
    @State private var confirmRun: AutomationTask? = nil
    @State private var confirmDelete: AutomationTask? = nil
    @State private var logTask: AutomationTask? = nil
    @State private var runningID: UUID? = nil

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    PageHeader(title: "自动化", subtitle: "任务、定时与运行日志")
                    Button { creating = true } label: { Image(systemName: "plus.circle.fill").font(.title2) }
                }
                if store.tasks.isEmpty {
                    EmptyHint(text: "还没有自动化任务。新建一个，填好指令和模型，可立即运行或设定时周期（iOS 后台调度为尽力而为）。")
                }
                ForEach(store.tasks) { task in
                    GlassCard {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Text(task.name).font(.title3.weight(.bold))
                                Spacer()
                                Toggle("", isOn: binding(task)).labelsHidden().tint(.green)
                            }
                            Text(task.prompt).font(.subheadline).foregroundStyle(.secondary).lineLimit(3)
                            Text("\(task.intervalHours == 0 ? "仅手动" : "每 \(task.intervalHours) 小时") · \(task.lastStatus)")
                                .font(.caption).foregroundStyle(.secondary)
                            HStack(spacing: 16) {
                                Button(runningID == task.id ? "运行中…" : "立即运行") { confirmRun = task }
                                    .disabled(runningID != nil)
                                Button("日志") { logTask = task }
                                Button("编辑") { editing = task }
                                Spacer()
                                Button("删除", role: .destructive) { confirmDelete = task }
                            }
                            .font(.subheadline.weight(.semibold))
                        }
                    }
                }
                Spacer(minLength: 84)
            }
            .padding(20)
        }
        .sheet(item: $editing) { task in TaskEditor(task: task) { save($0) } }
        .sheet(isPresented: $creating) {
            TaskEditor(task: AutomationTask(name: "", prompt: "")) { save($0) }
        }
        .sheet(item: $logTask) { task in
            NavigationStack {
                List(store.logs.filter { $0.taskID == task.id }) { log in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(log.success ? "成功" : "失败").font(.caption.weight(.bold))
                            .foregroundStyle(log.success ? .green : .red)
                        Text(log.summary).font(.subheadline)
                        Text(log.date, style: .date).font(.caption).foregroundStyle(.secondary)
                    }
                }
                .navigationTitle("运行日志")
            }
        }
        .confirmationDialog("立即运行这个任务？会真实调用模型并消耗额度。",
                            isPresented: Binding(get: { confirmRun != nil }, set: { if !$0 { confirmRun = nil } }),
                            titleVisibility: .visible) {
            Button("运行") {
                if let task = confirmRun {
                    runningID = task.id
                    Task { @MainActor in
                        await AutomationRunner.run(store: store, task: task)
                        runningID = nil
                    }
                }
                confirmRun = nil
            }
            Button("取消", role: .cancel) { confirmRun = nil }
        }
        .confirmationDialog("删除这个任务？",
                            isPresented: Binding(get: { confirmDelete != nil }, set: { if !$0 { confirmDelete = nil } }),
                            titleVisibility: .visible) {
            Button("删除", role: .destructive) {
                if let task = confirmDelete {
                    store.tasks.removeAll { $0.id == task.id }
                    store.logs.removeAll { $0.taskID == task.id }
                    store.save()
                }
                confirmDelete = nil
            }
            Button("取消", role: .cancel) { confirmDelete = nil }
        }
    }
    private func binding(_ task: AutomationTask) -> Binding<Bool> {
        Binding(get: { store.tasks.first { $0.id == task.id }?.enabled ?? false },
                set: { value in
                    if let idx = store.tasks.firstIndex(where: { $0.id == task.id }) {
                        store.tasks[idx].enabled = value; store.save()
                        if value && store.tasks[idx].intervalHours > 0 {
                            AutomationScheduler.schedule(intervalHours: store.tasks[idx].intervalHours)
                        }
                    }
                })
    }
    private func save(_ task: AutomationTask) {
        if let idx = store.tasks.firstIndex(where: { $0.id == task.id }) { store.tasks[idx] = task }
        else { store.tasks.append(task) }
        store.save()
        if task.enabled && task.intervalHours > 0 {
            AutomationScheduler.schedule(intervalHours: task.intervalHours)
        }
    }
}

struct TaskEditor: View {
    @EnvironmentObject var store: HubStore
    @Environment(\.dismiss) var dismiss
    @State var task: AutomationTask
    var onSave: (AutomationTask) -> Void
    var body: some View {
        NavigationStack {
            Form {
                Section("任务") {
                    TextField("名称", text: $task.name)
                    TextEditor(text: $task.prompt).frame(minHeight: 110)
                }
                Section("模型") {
                    Picker("模型", selection: $task.modelConfigID) {
                        Text("第一个可用模型").tag(UUID?.none)
                        ForEach(store.models) { model in Text(model.name).tag(UUID?.some(model.id)) }
                    }
                }
                Section("定时周期") {
                    Picker("周期", selection: $task.intervalHours) {
                        Text("仅手动").tag(0)
                        Text("每小时").tag(1)
                        Text("每 6 小时").tag(6)
                        Text("每 12 小时").tag(12)
                        Text("每天").tag(24)
                    }
                    .pickerStyle(.segmented)
                    Text("iOS 后台调度由系统决定时机，为尽力而为，不保证准点。")
                        .font(.caption).foregroundStyle(.secondary)
                }
            }
            .navigationTitle("自动化任务")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("取消") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("保存") { onSave(task); dismiss() }
                        .disabled(task.name.trimmingCharacters(in: .whitespaces).isEmpty
                                  || task.prompt.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }
}
