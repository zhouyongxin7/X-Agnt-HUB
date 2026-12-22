import { promptAction } from '@kit.ArkUI';
import { Glass, GlassCard, GlassChip, PageHeader } from '../components/Glass';
import { HubStore } from '../data/HubStore';
import { AutomationLog, AutomationTask, ModelConfig } from '../model/Types';
import { AutomationRunner } from '../service/AutomationRunner';
import { Scheduler } from '../service/Scheduler';

interface IntervalOption {
  hours: number;
  label: string;
}

const INTERVALS: IntervalOption[] = [
  { hours: 0, label: '仅手动' },
  { hours: 1, label: '每小时' },
  { hours: 6, label: '每 6 小时' },
  { hours: 12, label: '每 12 小时' },
  { hours: 24, label: '每天' }
];

@Component
export struct AutomationPage {
  @Prop refreshTick: number = 0;
  onChanged: () => void = () => {};
  @State private editingId: number = -1; // -1 none, 0 creating, >0 editing
  @State private editTitle: string = '';
  @State private editDescription: string = '';
  @State private editModelId: number = 0;
  @State private editInterval: number = 0;
  @State private runningId: number = 0;
  @State private logsTaskId: number = 0;

  private store(): HubStore {
    return HubStore.getInstance();
  }

  private intervalLabel(hours: number): string {
    for (const option of INTERVALS) {
      if (option.hours === hours) {
        return option.label;
      }
    }
    return '每 ' + hours.toString() + ' 小时';
  }

  private startCreate(): void {
    this.editingId = 0;
    this.editTitle = '';
    this.editDescription = '';
    this.editModelId = 0;
    this.editInterval = 0;
  }

  private startEdit(task: AutomationTask): void {
    this.editingId = task.id;
    this.editTitle = task.title;
    this.editDescription = task.description;
    this.editModelId = task.modelConfigId;
    this.editInterval = task.intervalHours;
  }

  private async saveEdit(): Promise<void> {
    if (this.editTitle.trim().length === 0) {
      promptAction.showToast({ message: '请填写任务标题' });
      return;
    }
    let saved: AutomationTask | undefined = undefined;
    if (this.editingId === 0) {
      saved = {
        id: this.store().nextId(), title: this.editTitle.trim(),
        description: this.editDescription, schedule: '', enabled: true,
        lastRunAt: 0, modelConfigId: this.editModelId,
        intervalHours: this.editInterval, lastStatus: '', lastResult: '',
        createdAt: Date.now()
      };
      this.store().tasks.push(saved);
    } else {
      for (const task of this.store().tasks) {
        if (task.id === this.editingId) {
          task.title = this.editTitle.trim();
          task.description = this.editDescription;
          task.modelConfigId = this.editModelId;
          task.intervalHours = this.editInterval;
          saved = task;
        }
      }
    }
    this.editingId = -1;
    await this.store().saveAll();
    if (saved !== undefined) {
      await Scheduler.syncTask(saved);
    }
    this.onChanged();
  }

  private confirmRun(task: AutomationTask): void {
    promptAction.showDialog({
      title: '立即运行',
      message: '将调用模型真实执行「' + task.title + '」，会消耗 API 额度。确定运行吗？',
      buttons: [
        { text: '取消', color: Glass.TEXT_SECONDARY },
        { text: '运行', color: Glass.ACCENT }
      ]
    }).then(async (result: promptAction.ShowDialogSuccessResponse) => {
      if (result.index === 1) {
        this.runningId = task.id;
        const log: AutomationLog =
          await AutomationRunner.runTask(this.store(), task, '手动');
        this.runningId = 0;
        promptAction.showToast({
          message: task.title + '：' + log.status,
          duration: 3000
        });
        this.onChanged();
      }
    }).catch((_err: Error) => {});
  }

  private confirmDelete(task: AutomationTask): void {
    promptAction.showDialog({
      title: '删除自动化任务',
      message: '确定删除「' + task.title + '」吗？运行日志也会一并删除。',
      buttons: [
        { text: '取消', color: Glass.TEXT_SECONDARY },
        { text: '删除', color: Glass.RED }
      ]
    }).then(async (result: promptAction.ShowDialogSuccessResponse) => {
      if (result.index === 1) {
        await Scheduler.cancelTask(task);
        this.store().tasks = this.store().tasks
          .filter((t: AutomationTask) => t.id !== task.id);
        this.store().logs = this.store().logs
          .filter((l: AutomationLog) => l.taskId !== task.id);
        await this.store().saveAll();
        this.onChanged();
      }
    }).catch((_err: Error) => {});
  }

  private formatTime(timestamp: number): string {
    if (timestamp === 0) {
      return '从未运行';
    }
    const date: Date = new Date(timestamp);
    return date.getFullYear().toString() + '-' +
      (date.getMonth() + 1).toString() + '-' + date.getDate().toString() + ' ' +
      date.getHours().toString() + ':' +
      (date.getMinutes() < 10 ? '0' : '') + date.getMinutes().toString();
  }

  build() {
    Scroll() {
      Column({ space: 12 }) {
        PageHeader({
          title: '自动化',
          subtitle: '任务运行 · 定时调度 · 运行日志'
        })

        Row() {
          Blank()
          Button('+ 新建任务')
            .height(40)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor('#FFFFFF')
            .fontColor('#0B0B0D')
            .onClick(() => { this.startCreate(); })
        }
        .width('100%')

        if (this.editingId >= 0) {
          this.EditorCard()
        }

        if (this.store().tasks.length === 0) {
          GlassCard() {
            Column({ space: 8 }) {
              Text('还没有自动化任务')
                .fontSize(16)
                .fontWeight(FontWeight.Bold)
                .fontColor(Glass.TEXT)
              Text('新建任务后可立即运行，或设定时周期由系统后台执行（WorkScheduler）。' +
                '目前只生成文字结果，不会删除文件、发送信息或支付。')
                .fontSize(14)
                .fontColor(Glass.TEXT_SECONDARY)
            }
            .alignItems(HorizontalAlign.Start)
            .width('100%')
          }
        }

        ForEach(this.store().tasks, (task: AutomationTask) => {
          this.TaskCard(task)
        }, (task: AutomationTask) => task.id.toString())

        Blank().height(24)
      }
      .padding({ left: 20, right: 20 })
      .width('100%')
    }
    .width('100%')
    .height('100%')
    .scrollBar(BarState.Off)
  }

  @Builder
  TaskCard(task: AutomationTask) {
    GlassCard() {
      Column({ space: 8 }) {
        Row({ space: 10 }) {
          Column({ space: 3 }) {
            Text(task.title)
              .fontSize(17)
              .fontWeight(FontWeight.Bold)
              .fontColor(Glass.TEXT)
            Text(this.intervalLabel(task.intervalHours) + ' · 上次：' +
              this.formatTime(task.lastRunAt) +
              (task.lastStatus.length > 0 ? ' · ' + task.lastStatus : ''))
              .fontSize(13)
              .fontColor(Glass.TEXT_SECONDARY)
          }
          .alignItems(HorizontalAlign.Start)
          .layoutWeight(1)
          Toggle({ type: ToggleType.Switch, isOn: task.enabled })
            .selectedColor(Glass.GREEN)
            .onChange(async (isOn: boolean) => {
              task.enabled = isOn;
              await this.store().saveAll();
              await Scheduler.syncTask(task);
              this.onChanged();
            })
        }
        .width('100%')

        if (task.description.length > 0) {
          Text(task.description)
            .fontSize(13)
            .fontColor(Glass.TEXT_SECONDARY)
            .maxLines(3)
            .textOverflow({ overflow: TextOverflow.Ellipsis })
        }
        if (task.lastResult.length > 0) {
          Text('上次结果：' + task.lastResult)
            .fontSize(13)
            .fontColor(task.lastStatus === '成功' ? Glass.TEXT : Glass.RED)
            .maxLines(4)
            .textOverflow({ overflow: TextOverflow.Ellipsis })
        }

        Row({ space: 8 }) {
          Button(this.runningId === task.id ? '运行中…' : '立即运行')
            .layoutWeight(1)
            .height(42)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor('#FFFFFF')
            .fontColor('#0B0B0D')
            .enabled(this.runningId === 0)
            .onClick(() => { this.confirmRun(task); })
          Button(this.logsTaskId === task.id ? '收起日志' : '运行日志')
            .layoutWeight(1)
            .height(42)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor(Glass.CARD_FILL_STRONG)
            .fontColor(Glass.TEXT)
            .onClick(() => {
              this.logsTaskId = this.logsTaskId === task.id ? 0 : task.id;
            })
          Button('编辑')
            .layoutWeight(1)
            .height(42)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor(Glass.CARD_FILL_STRONG)
            .fontColor(Glass.TEXT)
            .onClick(() => { this.startEdit(task); })
          Button('删除')
            .layoutWeight(1)
            .height(42)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor(Glass.CARD_FILL_STRONG)
            .fontColor(Glass.RED)
            .onClick(() => { this.confirmDelete(task); })
        }
        .width('100%')

        if (this.logsTaskId === task.id) {
          Column({ space: 8 }) {
            if (this.store().logsOf(task.id).length === 0) {
              Text('暂无运行日志')
                .fontSize(13)
                .fontColor(Glass.TEXT_SECONDARY)
            }
            ForEach(this.store().logsOf(task.id), (log: AutomationLog) => {
              Column({ space: 3 }) {
                Text(this.formatTime(log.startedAt) + ' · ' + log.triggerSource +
                  ' · ' + log.status)
                  .fontSize(13)
                  .fontWeight(FontWeight.Bold)
                  .fontColor(log.status === '成功' ? Glass.GREEN : Glass.RED)
                Text(log.output)
                  .fontSize(13)
                  .fontColor(Glass.TEXT_SECONDARY)
              }
              .alignItems(HorizontalAlign.Start)
              .width('100%')
              .padding(12)
              .borderRadius(Glass.INNER_RADIUS)
              .backgroundColor(Glass.CARD_FILL_STRONG)
            }, (log: AutomationLog) => log.id.toString())
          }
          .width('100%')
        }
      }
      .alignItems(HorizontalAlign.Start)
      .width('100%')
    }
  }

  @Builder
  EditorCard() {
    GlassCard() {
      Column({ space: 10 }) {
        Text(this.editingId === 0 ? '新建自动化任务' : '编辑自动化任务')
          .fontSize(16)
          .fontWeight(FontWeight.Bold)
          .fontColor(Glass.TEXT)
        TextInput({ placeholder: '任务标题，如 每日行业简报', text: this.editTitle })
          .height(48)
          .borderRadius(Glass.INNER_RADIUS)
          .backgroundColor(Glass.CARD_FILL_STRONG)
          .fontColor(Glass.TEXT)
          .onChange((value: string) => { this.editTitle = value; })
        TextArea({
          placeholder: '任务说明（发给模型的具体要求）',
          text: this.editDescription
        })
          .height(96)
          .borderRadius(Glass.INNER_RADIUS)
          .backgroundColor(Glass.CARD_FILL_STRONG)
          .fontColor(Glass.TEXT)
          .onChange((value: string) => { this.editDescription = value; })
        Text('执行模型')
          .fontSize(13)
          .fontColor(Glass.TEXT_SECONDARY)
        Scroll() {
          Row({ space: 8 }) {
            GlassChip({
              label: '自动选择',
              selected: this.editModelId === 0,
              onTap: () => { this.editModelId = 0; }
            })
            ForEach(this.store().models, (model: ModelConfig) => {
              GlassChip({
                label: model.name,
                selected: this.editModelId === model.id,
                onTap: () => { this.editModelId = model.id; }
              })
            }, (model: ModelConfig) => model.id.toString())
          }
        }
        .scrollable(ScrollDirection.Horizontal)
        .scrollBar(BarState.Off)
        .width('100%')
        Text('定时周期（系统后台执行，可能延迟）')
          .fontSize(13)
          .fontColor(Glass.TEXT_SECONDARY)
        Row({ space: 8 }) {
          ForEach(INTERVALS, (option: IntervalOption) => {
            GlassChip({
              label: option.label,
              selected: this.editInterval === option.hours,
              onTap: () => { this.editInterval = option.hours; }
            })
          }, (option: IntervalOption) => option.hours.toString())
        }
        Row({ space: 10 }) {
          Button('取消')
            .layoutWeight(1)
            .height(44)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor(Glass.CARD_FILL_STRONG)
            .fontColor(Glass.TEXT)
            .onClick(() => { this.editingId = -1; })
          Button('保存')
            .layoutWeight(1)
            .height(44)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor('#FFFFFF')
            .fontColor('#0B0B0D')
            .onClick(() => { this.saveEdit(); })
        }
        .width('100%')
      }
      .alignItems(HorizontalAlign.Start)
      .width('100%')
    }
  }
}
