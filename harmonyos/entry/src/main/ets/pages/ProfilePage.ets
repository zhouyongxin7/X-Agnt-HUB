import { common } from '@kit.AbilityKit';
import { promptAction } from '@kit.ArkUI';
import { Glass, GlassCard, PageHeader, SectionTitle, StatusDot } from '../components/Glass';
import { HubStore } from '../data/HubStore';
import { ModelConfig, ModelEndpoint, ProviderPreset } from '../model/Types';
import { presetByProvider } from '../model/Presets';
import { ModelApi } from '../service/ModelApi';

interface TierGroup {
  tier: string;
  label: string;
}

const TIERS: TierGroup[] = [
  { tier: 'free', label: '免费' },
  { tier: 'freemium', label: '有免费额度' },
  { tier: 'paid', label: '付费' }
];

@Component
export struct ProfilePage {
  @Prop refreshTick: number = 0;
  onChanged: () => void = () => {};
  @State private editingId: number = 0;
  @State private editKey: string = '';
  @State private editBaseUrl: string = '';
  @State private editModelId: string = '';
  @State private testingId: number = 0;

  private store(): HubStore {
    return HubStore.getInstance();
  }

  private tierOf(model: ModelConfig): string {
    const preset: ProviderPreset | undefined = presetByProvider(model.provider);
    return preset?.tier ?? 'paid';
  }

  private tierLabel(model: ModelConfig): string {
    const tier: string = this.tierOf(model);
    if (tier === 'free') {
      return '免费';
    }
    return tier === 'freemium' ? '免费额度' : '付费';
  }

  private tierColor(model: ModelConfig): string {
    const tier: string = this.tierOf(model);
    if (tier === 'free') {
      return Glass.GREEN;
    }
    return tier === 'freemium' ? Glass.ORANGE : Glass.TEXT_SECONDARY;
  }

  private async saveEdit(model: ModelConfig): Promise<void> {
    model.baseUrl = this.editBaseUrl.trim();
    model.modelId = this.editModelId.trim();
    if (this.editKey.trim().length > 0) {
      await this.store().setModelKey(model, this.editKey);
    } else {
      await this.store().saveAll();
    }
    this.editingId = 0;
    this.editKey = '';
    this.onChanged();
    promptAction.showToast({ message: model.name + ' 已保存' });
  }

  private async testModel(model: ModelConfig): Promise<void> {
    this.testingId = model.id;
    try {
      const endpoint: ModelEndpoint = {
        provider: model.provider,
        baseUrl: model.baseUrl,
        modelId: model.modelId,
        apiKey: await this.store().plainKeyOf(model),
        temperature: model.temperature
      };
      await ModelApi.testConnection(endpoint);
      model.lastTestOk = 1;
      model.lastTestAt = Date.now();
      promptAction.showToast({ message: model.name + '：连接成功' });
    } catch (err) {
      model.lastTestOk = 0;
      model.lastTestAt = Date.now();
      const message: string = err instanceof Error ? err.message : '未知错误';
      promptAction.showToast({ message: model.name + '：' + message, duration: 4000 });
    }
    this.testingId = 0;
    await this.store().saveAll();
    this.onChanged();
  }

  private openKeyPage(model: ModelConfig): void {
    const preset: ProviderPreset | undefined = presetByProvider(model.provider);
    const url: string = preset?.keyUrl ?? '';
    if (url.length === 0) {
      promptAction.showToast({ message: '该厂商没有预置申请链接' });
      return;
    }
    const context: common.UIAbilityContext =
      getContext(this) as common.UIAbilityContext;
    context.openLink(url).catch((_err: Error) => {
      promptAction.showToast({ message: '打开失败，申请地址：' + url, duration: 5000 });
    });
  }

  build() {
    Scroll() {
      Column({ space: 12 }) {
        PageHeader({
          title: '个人中心',
          subtitle: 'API 管理 · 模型管理 · 安全设置'
        })

        ForEach(TIERS, (group: TierGroup) => {
          SectionTitle({ text: group.label })
          ForEach(
            this.store().models.filter((m: ModelConfig) => this.tierOf(m) === group.tier),
            (model: ModelConfig) => {
              this.ModelCard(model)
            },
            (model: ModelConfig) => model.id.toString()
          )
        }, (group: TierGroup) => group.tier)

        SectionTitle({ text: '安全与数据' })
        GlassCard() {
          Column({ space: 8 }) {
            Text('本地优先')
              .fontSize(16)
              .fontWeight(FontWeight.Bold)
              .fontColor(Glass.TEXT)
            Text('API Key 使用 AES-256-GCM 加密后保存在本机，不写入源码、不上传。' +
              '对话、Agent 与自动化任务默认只存本地。网络请求走 HTTPS（本地 Ollama 除外）。')
              .fontSize(14)
              .fontColor(Glass.TEXT_SECONDARY)
            Text('永鑫科技（YONGXIN TECHNOLOGY）')
              .fontSize(14)
              .fontColor(Glass.TEXT)
            Text('作者：周永鑫（GitHub: zhouyongxin7）')
              .fontSize(13)
              .fontColor(Glass.TEXT_SECONDARY)
          }
          .alignItems(HorizontalAlign.Start)
          .width('100%')
        }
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
  ModelCard(model: ModelConfig) {
    GlassCard() {
      Column({ space: 10 }) {
        Row({ space: 12 }) {
          // Brand tile with the vendor mark (official logos ship with Android;
          // HarmonyOS uses the same brand colour + mark until assets are ported).
          Text(presetByProvider(model.provider)?.mark ?? 'AI')
            .fontSize(17)
            .fontWeight(FontWeight.Bold)
            .fontColor('#FFFFFF')
            .textAlign(TextAlign.Center)
            .width(46)
            .height(46)
            .borderRadius(14)
            .backgroundColor(presetByProvider(model.provider)?.brandColor ?? '#6E6E73')
          Column({ space: 3 }) {
            Row({ space: 8 }) {
              Text(model.name)
                .fontSize(19)
                .fontWeight(FontWeight.Bold)
                .fontColor(Glass.TEXT)
                .maxLines(1)
                .textOverflow({ overflow: TextOverflow.Ellipsis })
              Text(this.tierLabel(model))
                .fontSize(11)
                .fontColor(this.tierColor(model))
                .padding({ left: 8, right: 8, top: 2, bottom: 2 })
                .borderRadius(Glass.PILL_RADIUS)
                .backgroundColor('rgba(255,255,255,0.10)')
            }
            Text(model.modelId.length > 0 ? model.modelId : '未填写模型 ID')
              .fontSize(13)
              .fontColor(Glass.TEXT_SECONDARY)
              .maxLines(1)
              .textOverflow({ overflow: TextOverflow.Ellipsis })
          }
          .alignItems(HorizontalAlign.Start)
          .layoutWeight(1)
          Toggle({ type: ToggleType.Switch, isOn: model.enabled })
            .selectedColor(Glass.GREEN)
            .onChange(async (isOn: boolean) => {
              model.enabled = isOn;
              await this.store().saveAll();
              this.onChanged();
            })
        }
        .width('100%')

        StatusDot({
          connected: model.lastTestOk === 1,
          configured: model.encryptedKey.length > 0 || model.provider === 'ollama',
          enabled: model.enabled
        })
        Text((model.encryptedKey.length > 0 ? 'API Key 已加密保存' : '未填写 API Key') +
          ' · 已调用 ' + model.callCount.toString() + ' 次' +
          ((presetByProvider(model.provider)?.note ?? '').length > 0
            ? ' · ' + (presetByProvider(model.provider)?.note ?? '') : ''))
          .fontSize(13)
          .fontColor(Glass.TEXT_SECONDARY)

        if (this.editingId === model.id) {
          Column({ space: 10 }) {
            TextInput({ placeholder: 'API Key（留空不修改）', text: this.editKey })
              .type(InputType.Password)
              .height(48)
              .borderRadius(Glass.INNER_RADIUS)
              .backgroundColor(Glass.CARD_FILL_STRONG)
              .fontColor(Glass.TEXT)
              .onChange((value: string) => { this.editKey = value; })
            TextInput({ placeholder: 'Base URL', text: this.editBaseUrl })
              .height(48)
              .borderRadius(Glass.INNER_RADIUS)
              .backgroundColor(Glass.CARD_FILL_STRONG)
              .fontColor(Glass.TEXT)
              .onChange((value: string) => { this.editBaseUrl = value; })
            TextInput({ placeholder: '模型 ID', text: this.editModelId })
              .height(48)
              .borderRadius(Glass.INNER_RADIUS)
              .backgroundColor(Glass.CARD_FILL_STRONG)
              .fontColor(Glass.TEXT)
              .onChange((value: string) => { this.editModelId = value; })
            Row({ space: 10 }) {
              Button('取消')
                .layoutWeight(1)
                .height(44)
                .borderRadius(Glass.PILL_RADIUS)
                .backgroundColor(Glass.CARD_FILL_STRONG)
                .fontColor(Glass.TEXT)
                .onClick(() => { this.editingId = 0; this.editKey = ''; })
              Button('保存')
                .layoutWeight(1)
                .height(44)
                .borderRadius(Glass.PILL_RADIUS)
                .backgroundColor('#FFFFFF')
                .fontColor('#0B0B0D')
                .onClick(() => { this.saveEdit(model); })
            }
            .width('100%')
          }
          .width('100%')
        } else {
          Row({ space: 10 }) {
            Button('申请 API Key')
              .layoutWeight(1)
              .height(44)
              .borderRadius(Glass.PILL_RADIUS)
              .backgroundColor(Glass.CARD_FILL_STRONG)
              .fontColor(Glass.TEXT)
              .onClick(() => { this.openKeyPage(model); })
            Button('编辑')
              .layoutWeight(1)
              .height(44)
              .borderRadius(Glass.PILL_RADIUS)
              .backgroundColor(Glass.CARD_FILL_STRONG)
              .fontColor(Glass.TEXT)
              .onClick(() => {
                this.editingId = model.id;
                this.editKey = '';
                this.editBaseUrl = model.baseUrl;
                this.editModelId = model.modelId;
              })
            Button(this.testingId === model.id ? '测试中…' : '测试连接')
              .layoutWeight(1)
              .height(44)
              .borderRadius(Glass.PILL_RADIUS)
              .backgroundColor('#FFFFFF')
              .fontColor('#0B0B0D')
              .enabled(this.testingId === 0)
              .onClick(() => { this.testModel(model); })
          }
          .width('100%')
        }
      }
      .alignItems(HorizontalAlign.Start)
      .width('100%')
    }
  }
}
