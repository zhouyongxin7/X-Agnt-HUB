import { promptAction } from '@kit.ArkUI';
import { Glass, GlassCard, GlassChip, PageHeader, SectionTitle } from '../components/Glass';
import { HubStore } from '../data/HubStore';
import {
  Agent, ChatTurn, Conversation, Message, ModelConfig, ModelEndpoint
} from '../model/Types';
import { Controller } from '../service/Controller';
import { ModelApi } from '../service/ModelApi';

@Component
export struct ChatPage {
  @Prop refreshTick: number = 0;
  onChanged: () => void = () => {};
  onGoProfile: () => void = () => {};

  @State private selectedModelId: number = 0;
  @State private selectedAgentId: number = 0; // 0 = 直接对话
  @State private controllerMode: boolean = false;
  @State private conversationId: number = 0;
  @State private input: string = '';
  @State private sending: boolean = false;
  @State private localTick: number = 0;
  private controller: Controller = new Controller();

  private store(): HubStore {
    return HubStore.getInstance();
  }

  private visibleMessages(): Message[] {
    if (this.conversationId === 0) {
      return [];
    }
    return this.store().messagesOf(this.conversationId);
  }

  private currentModel(): ModelConfig | undefined {
    const usable: ModelConfig[] = this.store().usableModels();
    for (const model of usable) {
      if (model.id === this.selectedModelId) {
        return model;
      }
    }
    return usable.length > 0 ? usable[0] : undefined;
  }

  private currentAgent(): Agent | undefined {
    for (const agent of this.store().agents) {
      if (agent.id === this.selectedAgentId && agent.enabled) {
        return agent;
      }
    }
    return undefined;
  }

  private ensureConversation(model: ModelConfig): Conversation {
    for (const conversation of this.store().conversations) {
      if (conversation.id === this.conversationId) {
        return conversation;
      }
    }
    const conversation: Conversation = {
      id: this.store().nextId(), title: '新对话',
      modelConfigId: model.id, agentId: this.selectedAgentId,
      createdAt: Date.now(), updatedAt: Date.now()
    };
    this.store().conversations.push(conversation);
    this.conversationId = conversation.id;
    return conversation;
  }

  private async send(): Promise<void> {
    const text: string = this.input.trim();
    const model: ModelConfig | undefined = this.currentModel();
    if (text.length === 0 || model === undefined || this.sending) {
      return;
    }
    this.input = '';
    this.sending = true;
    const conversation: Conversation = this.ensureConversation(model);
    if (conversation.title === '新对话') {
      conversation.title = text.length > 24 ? text.substring(0, 24) + '…' : text;
    }
    conversation.updatedAt = Date.now();
    this.store().addMessage(conversation.id, 'user', text);
    this.localTick++;
    await this.store().saveAll();
    try {
      if (this.controllerMode) {
        const answer: string = await this.controller.run(
          this.store(), model, text,
          (progress: string) => {
            this.store().addMessage(conversation.id, 'process', progress);
            this.localTick++;
            this.store().saveAll();
          }
        );
        this.store().addMessage(conversation.id, 'assistant', answer);
      } else {
        const agent: Agent | undefined = this.currentAgent();
        const turns: ChatTurn[] = [];
        if (agent !== undefined && agent.systemPrompt.length > 0) {
          turns.push({ role: 'system', content: agent.systemPrompt });
        }
        const history: Message[] = this.store().messagesOf(conversation.id)
          .filter((m: Message) => m.role === 'user' || m.role === 'assistant')
          .slice(-20);
        for (const message of history) {
          turns.push({ role: message.role, content: message.content });
        }
        const endpoint: ModelEndpoint = {
          provider: model.provider,
          baseUrl: model.baseUrl,
          modelId: model.modelId,
          apiKey: await this.store().plainKeyOf(model),
          temperature: model.temperature
        };
        const answer: string = await ModelApi.completeChat(endpoint, turns);
        model.callCount += 1;
        this.store().addMessage(conversation.id, 'assistant', answer);
      }
    } catch (err) {
      const message: string = err instanceof Error ? err.message : '未知错误';
      this.store().addMessage(conversation.id, 'process', '⚠ ' + message);
      promptAction.showToast({ message: message, duration: 4000 });
    }
    this.sending = false;
    this.localTick++;
    await this.store().saveAll();
    this.onChanged();
  }

  build() {
    Column() {
      PageHeader({
        title: 'AI 对话',
        subtitle: '多模型切换 · 总控协作 · 历史保存在本机'
      })

      if (this.store().usableModels().length === 0) {
        GlassCard() {
          Column({ space: 10 }) {
            Text('还没有可用的模型')
              .fontSize(16)
              .fontWeight(FontWeight.Bold)
              .fontColor(Glass.TEXT)
            Text('先到个人中心启用一个模型并填入 API Key（Ollama 无需 Key），再回来对话。')
              .fontSize(14)
              .fontColor(Glass.TEXT_SECONDARY)
            Button('去配置模型')
              .width('100%')
              .height(46)
              .borderRadius(Glass.PILL_RADIUS)
              .backgroundColor('#FFFFFF')
              .fontColor('#0B0B0D')
              .onClick(() => { this.onGoProfile(); })
          }
          .alignItems(HorizontalAlign.Start)
          .width('100%')
        }
      } else {
        // Model picker
        Scroll() {
          Row({ space: 8 }) {
            ForEach(this.store().usableModels(), (model: ModelConfig) => {
              GlassChip({
                label: model.name,
                selected: this.currentModel()?.id === model.id,
                onTap: () => { this.selectedModelId = model.id; }
              })
            }, (model: ModelConfig) => model.id.toString())
          }
        }
        .scrollable(ScrollDirection.Horizontal)
        .scrollBar(BarState.Off)
        .width('100%')

        // Mode / agent picker
        Scroll() {
          Row({ space: 8 }) {
            GlassChip({
              label: '总控协作',
              selected: this.controllerMode,
              onTap: () => { this.controllerMode = true; }
            })
            GlassChip({
              label: '直接对话',
              selected: !this.controllerMode && this.selectedAgentId === 0,
              onTap: () => { this.controllerMode = false; this.selectedAgentId = 0; }
            })
            ForEach(
              this.store().agents.filter((a: Agent) => a.enabled),
              (agent: Agent) => {
                GlassChip({
                  label: agent.name,
                  selected: !this.controllerMode && this.selectedAgentId === agent.id,
                  onTap: () => {
                    this.controllerMode = false;
                    this.selectedAgentId = agent.id;
                  }
                })
              },
              (agent: Agent) => agent.id.toString()
            )
          }
        }
        .scrollable(ScrollDirection.Horizontal)
        .scrollBar(BarState.Off)
        .width('100%')
        .margin({ top: 10 })

        Row() {
          SectionTitle({ text: '对话历史' })
          Blank()
          Button('+ 新对话')
            .height(36)
            .borderRadius(Glass.PILL_RADIUS)
            .backgroundColor(Glass.CARD_FILL_STRONG)
            .fontColor(Glass.TEXT)
            .onClick(() => { this.conversationId = 0; this.localTick++; })
        }
        .width('100%')
        .alignItems(VerticalAlign.Center)

        Scroll() {
          Row({ space: 8 }) {
            ForEach(this.store().conversations, (conversation: Conversation) => {
              GlassChip({
                label: conversation.title,
                selected: this.conversationId === conversation.id,
                onTap: () => {
                  this.conversationId = conversation.id;
                  this.localTick++;
                }
              })
            }, (conversation: Conversation) => conversation.id.toString())
          }
        }
        .scrollable(ScrollDirection.Horizontal)
        .scrollBar(BarState.Off)
        .width('100%')

        // Messages
        List({ space: 12 }) {
          if (this.conversationId === 0 ||
            this.store().messagesOf(this.conversationId).length === 0) {
            ListItem() {
              Text('开始一次新对话：选择模型和模式，在下方输入你的问题。' +
                '总控协作会拆任务给各 Agent 依次执行再整合，一次任务产生多次 API 调用。')
                .fontSize(14)
                .fontColor(Glass.TEXT_SECONDARY)
                .padding({ top: 16, bottom: 16 })
            }
          }
          ForEach(
            this.visibleMessages(),
            (message: Message) => {
              ListItem() {
                this.MessageRow(message)
              }
            },
            (message: Message) => message.id.toString() + '-' + this.localTick.toString()
          )
          if (this.sending) {
            ListItem() {
              Text('正在思考…')
                .fontSize(14)
                .fontColor(Glass.TEXT_SECONDARY)
            }
          }
        }
        .layoutWeight(1)
        .width('100%')
        .scrollBar(BarState.Off)
        .margin({ top: 8 })

        // Input row: pill field + circular send, keyboard-safe via page layout.
        Row({ space: 8 }) {
          TextInput({
            placeholder: this.controllerMode ? '给总控派一个任务…' : '问任何 AI…',
            text: this.input
          })
            .layoutWeight(1)
            .height(52)
            .borderRadius(26)
            .backgroundColor(Glass.CARD_FILL_STRONG)
            .fontColor(Glass.TEXT)
            .onChange((value: string) => { this.input = value; })
            .onSubmit(() => { this.send(); })
          Button(this.sending ? '■' : '↑')
            .width(52)
            .height(52)
            .borderRadius(26)
            .backgroundColor(
              this.sending || this.input.trim().length > 0
                ? '#FFFFFF' : Glass.CARD_FILL_STRONG)
            .fontColor(
              this.sending || this.input.trim().length > 0
                ? '#0B0B0D' : Glass.TEXT_SECONDARY)
            .onClick(() => {
              if (this.sending) {
                this.controller.cancel();
              } else {
                this.send();
              }
            })
        }
        .width('100%')
        .padding({ top: 10, bottom: 10 })
        .alignItems(VerticalAlign.Center)
      }
    }
    .padding({ left: 20, right: 20 })
    .width('100%')
    .height('100%')
  }

  @Builder
  MessageRow(message: Message) {
    if (message.role === 'user') {
      Row() {
        Blank()
        Text(message.content)
          .fontSize(16)
          .fontColor(Glass.TEXT)
          .padding({ left: 16, right: 16, top: 11, bottom: 11 })
          .borderRadius(24)
          .backgroundColor('rgba(255,255,255,0.16)')
          .constraintSize({ maxWidth: '82%' })
      }
      .width('100%')
    } else if (message.role === 'process') {
      Text(message.content)
        .fontSize(13)
        .fontColor(Glass.TEXT_SECONDARY)
        .width('100%')
        .padding({ left: 4, right: 4, top: 2, bottom: 2 })
    } else {
      Text(message.content)
        .fontSize(16)
        .lineHeight(24)
        .fontColor(Glass.TEXT)
        .width('100%')
        .padding({ top: 2, bottom: 2 })
    }
  }
}
