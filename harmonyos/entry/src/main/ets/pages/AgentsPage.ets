import { promptAction } from '@kit.ArkUI';
import { Glass, GlassCard, GlassChip, PageHeader } from '../components/Glass';
import { HubStore } from '../data/HubStore';
import { Agent, ModelConfig } from '../model/Types';

const PERMISSIONS: string[] = ['仅对话', '可执行自动化', '敏感操作需确认'];

@Component
export struct AgentsPage {
  @Prop refreshTick: number = 0;
  onChanged: () => void = () => {};
  @State private editingId: number = -1; // -1 none, 0 creating, >0 editing
  @State private editName: string = '';
  @State private editRole: string = '';
  @State private editPrompt: string = '';
  @State private editPermissions: string = '敏感操作需确认';
  @State private editModelId: number = 0;

  private store(): HubStore {
    return HubStore.getInstance();
  }

  private boundModelLabel(agent: Agent): string {
    if (agent.modelConfigId === 0) {
      return '跟随总控/当前模型';
    }
    const bound: ModelConfig | undefined = this.store().modelById(agent.modelConfigId);
    if (bound === undefined) {
      return '绑定模型已不存在，协作时改用总控模型';
    }
    if (!this.store().isUsable(bound)) {
      return '绑定 ' + bound.name + '（未启用/未填 Key，协作时改用总控模型）';
    }
    return '绑定 ' + bound.name;
  }

  private startCreate(): void {
    this.editingId = 0;
    this.editName = '';
    this.editRole = '';
    this.editPrompt = '';
    this.editPermissions = '敏感操作需确认';
    this.editModelId = 0;
  }

  private startEdit(agent: Agent): void {
    this.editingId = agent.id;
    this.editName = agent.name;
    this.editRole = agent.role;
    this.editPrompt = agent.systemPrompt;
    this.editPermissions = agent.permissions;
    this.editModelId = agent.modelConfigId;
  }

  private async saveEdit(): Promise<void> {
    if (this.editName.trim().length === 0) {
      promptAction.showToast({ message: '请填写 Agent 名称' });
      return;
    }
    if (this.editingId === 0) {
      this.store().agents.push({
        id: this.store().nextId(), name: this.editName.trim(),
        role: this.editRole.trim(), systemPrompt: this.editPrompt,
        modelConfigId: this.editModelId, enabled: true,
        permissions: this.editPermissions, createdAt: Date.now()
      });
    } else {
      for (const agent of this.store().agents) {
        if (agent.id === this.editingId) {
          agent.name = this.editName.trim();
          agent.role = this.editRole.trim();
          agent.systemPrompt = this.editPrompt;
          agent.permissions = this.editPermissions;
          agent.modelConfigId = this.editModelId;
        }
      }
    }
    this.editingId = -1;
    await this.store().saveAll();
    this.onChanged();
  }

  private confirmDelete(agent: Agent): void {
    promptAction.showDialog({
      title: '删除 Agent',
      message: '确定删除「' + agent.name + '」吗？',
      buttons: [
        { text: '取消', color: Glass.TEXT_SECONDARY },
        { text: '删除', color: Glass.RED }
      ]
    }).then(async (result: promptAction.ShowDialogSuccessResponse) => {
      if (result.index === 1) {
        this.store().agents = this.store().agents
          .filter((a: Agent) => a.id !== agent.id);
        await this.store().saveAll();
        this.onChanged();
      }
    }).catch((_err: Error) => {});
  }

  build() {
    Scroll() {
      Column({ space: 12 }) {
        PageHeader({
          title: 'Agent 管理',
          subtitle: '总控调度 · 部门角色 · 权限范围'
        })

        Row() {
          Blank()
          Button('+ 新建 Agent')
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

        ForEach(this.store().agents, (agent: Agent) => {
          GlassCard() {
            Column({ space: 8 }) {
              Row({ space: 10 }) {
                Column({ space: 3 }) {
                  Text(agent.name)
                    .fontSize(17)
                    .fontWeight(FontWeight.Bold)
                    .fontColor(Glass.TEXT)
                  Text(agent.role)
                    .fontSize(13)
                    .fontColor(Glass.TEXT_SECONDARY)
                }
                .alignItems(HorizontalAlign.Start)
                .layoutWeight(1)
                Toggle({ type: ToggleType.Switch, isOn: agent.enabled })
                  .selectedColor(Glass.GREEN)
                  .onChange(async (isOn: boolean) => {
                    agent.enabled = isOn;
                    await this.store().saveAll();
                    this.onChanged();
                  })
              }
              .width('100%')
              Text(this.boundModelLabel(agent) + ' · 权限：' + agent.permissions)
                .fontSize(13)
                .fontColor(Glass.TEXT_SECONDARY)
              if (agent.systemPrompt.length > 0) {
                Text(agent.systemPrompt)
                  .fontSize(13)
                  .fontColor(Glass.TEXT_SECONDARY)
                  .maxLines(3)
                  .textOverflow({ overflow: TextOverflow.Ellipsis })
              }
              Row({ space: 10 }) {
                Button('编辑')
                  .layoutWeight(1)
                  .height(42)
                  .borderRadius(Glass.PILL_RADIUS)
                  .backgroundColor(Glass.CARD_FILL_STRONG)
                  .fontColor(Glass.TEXT)
                  .onClick(() => { this.startEdit(agent); })
                Button('删除')
                  .layoutWeight(1)
                  .height(42)
                  .borderRadius(Glass.PILL_RADIUS)
                  .backgroundColor(Glass.CARD_FILL_STRONG)
                  .fontColor(Glass.RED)
                  .onClick(() => { this.confirmDelete(agent); })
              }
              .width('100%')
            }
            .alignItems(HorizontalAlign.Start)
            .width('100%')
          }
        }, (agent: Agent) => agent.id.toString())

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
  EditorCard() {
    GlassCard() {
      Column({ space: 10 }) {
        Text(this.editingId === 0 ? '新建 Agent' : '编辑 Agent')
          .fontSize(16)
          .fontWeight(FontWeight.Bold)
          .fontColor(Glass.TEXT)
        TextInput({ placeholder: '名称，如 数据部', text: this.editName })
          .height(48)
          .borderRadius(Glass.INNER_RADIUS)
          .backgroundColor(Glass.CARD_FILL_STRONG)
          .fontColor(Glass.TEXT)
          .onChange((value: string) => { this.editName = value; })
        TextInput({ placeholder: '职责，如 数据处理与报告', text: this.editRole })
          .height(48)
          .borderRadius(Glass.INNER_RADIUS)
          .backgroundColor(Glass.CARD_FILL_STRONG)
          .fontColor(Glass.TEXT)
          .onChange((value: string) => { this.editRole = value; })
        TextArea({ placeholder: '系统提示词', text: this.editPrompt })
          .height(96)
          .borderRadius(Glass.INNER_RADIUS)
          .backgroundColor(Glass.CARD_FILL_STRONG)
          .fontColor(Glass.TEXT)
          .onChange((value: string) => { this.editPrompt = value; })
        Text('权限范围')
          .fontSize(13)
          .fontColor(Glass.TEXT_SECONDARY)
        Row({ space: 8 }) {
          ForEach(PERMISSIONS, (permission: string) => {
            GlassChip({
              label: permission,
              selected: this.editPermissions === permission,
              onTap: () => { this.editPermissions = permission; }
            })
          }, (permission: string) => permission)
        }
        Text('绑定模型')
          .fontSize(13)
          .fontColor(Glass.TEXT_SECONDARY)
        Scroll() {
          Row({ space: 8 }) {
            GlassChip({
              label: '跟随总控',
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
