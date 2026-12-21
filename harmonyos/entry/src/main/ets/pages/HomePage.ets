import { Glass, GlassCard, PageHeader, SectionTitle, StatusDot } from '../components/Glass';
import { HubStore } from '../data/HubStore';
import { Agent, ModelConfig } from '../model/Types';

@Component
export struct HomePage {
  @Prop refreshTick: number = 0;
  onGoChat: () => void = () => {};
  onGoProfile: () => void = () => {};

  private store(): HubStore {
    return HubStore.getInstance();
  }

  build() {
    Scroll() {
      Column({ space: 12 }) {
        PageHeader({
          title: 'X Agnt HUB',
          subtitle: '集成 AI 智能控制 · 所有数据保存在本机'
        })

        GlassCard() {
          Column({ space: 10 }) {
            Text('总控状态')
              .fontSize(17)
              .fontWeight(FontWeight.Bold)
              .fontColor(Glass.TEXT)
            Text(this.store().connectedCount() > 0
              ? '已有 ' + this.store().connectedCount().toString() +
                ' 个模型通过连接测试，可以开始对话或派总控协作任务。'
              : '尚未连接任何模型。先到个人中心填入 API Key 并通过连接测试，总控才能工作。')
              .fontSize(14)
              .fontColor(Glass.TEXT_SECONDARY)
            Row({ space: 10 }) {
              Button('开始对话')
                .layoutWeight(1)
                .height(46)
                .borderRadius(Glass.PILL_RADIUS)
                .backgroundColor('#FFFFFF')
                .fontColor('#0B0B0D')
                .onClick(() => { this.onGoChat(); })
              Button('配置模型')
                .layoutWeight(1)
                .height(46)
                .borderRadius(Glass.PILL_RADIUS)
                .backgroundColor(Glass.CARD_FILL_STRONG)
                .fontColor(Glass.TEXT)
                .onClick(() => { this.onGoProfile(); })
            }
            .width('100%')
          }
          .alignItems(HorizontalAlign.Start)
          .width('100%')
        }

        GlassCard() {
          Row() {
            this.StatBlock(this.store().connectedCount().toString() + '/' +
              this.store().models.length.toString(), '已连接模型')
            this.StatBlock(
              this.store().agents.filter((a: Agent) => a.enabled).length.toString(),
              '可用 Agent')
            this.StatBlock(this.store().conversations.length.toString(), '对话')
            this.StatBlock(this.store().totalCalls().toString(), '模型调用')
          }
          .width('100%')
        }

        SectionTitle({ text: '模型连接状态' })
        ForEach(this.store().models, (model: ModelConfig) => {
          GlassCard() {
            Row() {
              Column({ space: 3 }) {
                Text(model.name)
                  .fontSize(16)
                  .fontWeight(FontWeight.Bold)
                  .fontColor(Glass.TEXT)
                Text(model.modelId.length > 0 ? model.modelId : '未填写模型 ID')
                  .fontSize(13)
                  .fontColor(Glass.TEXT_SECONDARY)
              }
              .alignItems(HorizontalAlign.Start)
              .layoutWeight(1)
              StatusDot({
                connected: model.lastTestOk === 1,
                configured: model.encryptedKey.length > 0 || model.provider === 'ollama',
                enabled: model.enabled
              })
            }
            .width('100%')
          }
        }, (model: ModelConfig) => model.id.toString())

        Text('永鑫科技（YONGXIN TECHNOLOGY）· 作者：周永鑫（GitHub: zhouyongxin7）')
          .fontSize(12)
          .fontColor(Glass.TEXT_SECONDARY)
          .padding({ top: 16, bottom: 24 })
      }
      .padding({ left: 20, right: 20 })
      .width('100%')
    }
    .width('100%')
    .height('100%')
    .scrollBar(BarState.Off)
  }

  @Builder
  StatBlock(value: string, label: string) {
    Column({ space: 3 }) {
      Text(value)
        .fontSize(24)
        .fontWeight(FontWeight.Bold)
        .fontColor(Glass.TEXT)
      Text(label)
        .fontSize(12)
        .fontColor(Glass.TEXT_SECONDARY)
    }
    .layoutWeight(1)
  }
}
