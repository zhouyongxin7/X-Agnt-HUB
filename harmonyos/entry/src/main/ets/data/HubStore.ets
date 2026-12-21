import { common } from '@kit.AbilityKit';
import { preferences } from '@kit.ArkData';
import { hilog } from '@kit.PerformanceAnalysisKit';
import {
  Agent, AutomationLog, AutomationTask, Conversation, Message, ModelConfig
} from '../model/Types';
import { DEPARTMENT_SEEDS, PROVIDER_PRESETS } from '../model/Presets';
import { SecureKey } from './SecureKey';

const TAG: string = 'XAgntHUB';
const PREF_NAME: string = 'xagnthub_store';

/**
 * Local data layer.
 *
 * Collections are persisted as JSON in app-private preferences
 * (model configs / agents / conversations / messages / automation
 * tasks / logs), mirroring the Android Room tables field-for-field.
 * API keys inside model configs are AES-GCM ciphertext only
 * (see SecureKey); plain keys exist only in memory during a call.
 */
export class HubStore {
  private static instance: HubStore | null = null;

  private pref: preferences.Preferences | null = null;
  private keyMaterial: string = '';
  private ready: boolean = false;

  models: ModelConfig[] = [];
  agents: Agent[] = [];
  conversations: Conversation[] = [];
  messages: Message[] = [];
  tasks: AutomationTask[] = [];
  logs: AutomationLog[] = [];

  static getInstance(): HubStore {
    if (HubStore.instance === null) {
      HubStore.instance = new HubStore();
    }
    return HubStore.instance;
  }

  isReady(): boolean {
    return this.ready;
  }

  async init(context: common.Context): Promise<void> {
    if (this.ready) {
      return;
    }
    this.pref = await preferences.getPreferences(context, PREF_NAME);
    this.keyMaterial = await this.readString('key_material', '');
    if (this.keyMaterial.length === 0) {
      this.keyMaterial = await SecureKey.generateKeyMaterial();
      await this.writeString('key_material', this.keyMaterial);
    }
    this.models = await this.readList<ModelConfig>('models');
    this.agents = await this.readList<Agent>('agents');
    this.conversations = await this.readList<Conversation>('conversations');
    this.messages = await this.readList<Message>('messages');
    this.tasks = await this.readList<AutomationTask>('tasks');
    this.logs = await this.readList<AutomationLog>('logs');
    if (this.models.length === 0 && this.agents.length === 0) {
      this.seed();
      await this.saveAll();
    } else {
      this.seedMissingPresets();
    }
    this.ready = true;
    hilog.info(0x0000, TAG, 'HubStore ready: %{public}d models', this.models.length);
  }

  private seed(): void {
    const now: number = Date.now();
    let id: number = 1;
    for (const preset of PROVIDER_PRESETS) {
      this.models.push({
        id: id++, name: preset.displayName, provider: preset.provider,
        baseUrl: preset.baseUrl, modelId: preset.modelId, encryptedKey: '',
        temperature: 0.7, enabled: false, lastTestOk: -1, lastTestAt: 0,
        callCount: 0, createdAt: now
      });
    }
    for (const seed of DEPARTMENT_SEEDS) {
      this.agents.push({
        id: id++, name: seed.name, role: seed.role, systemPrompt: seed.prompt,
        modelConfigId: 0, enabled: true, permissions: '敏感操作需确认', createdAt: now
      });
    }
  }

  /** Add presets introduced by newer versions without touching saved keys. */
  private seedMissingPresets(): void {
    const existing: Set<string> = new Set<string>();
    for (const model of this.models) {
      existing.add(model.provider);
    }
    const now: number = Date.now();
    for (const preset of PROVIDER_PRESETS) {
      if (!existing.has(preset.provider)) {
        this.models.push({
          id: this.nextId(), name: preset.displayName, provider: preset.provider,
          baseUrl: preset.baseUrl, modelId: preset.modelId, encryptedKey: '',
          temperature: 0.7, enabled: false, lastTestOk: -1, lastTestAt: 0,
          callCount: 0, createdAt: now
        });
      }
    }
  }

  nextId(): number {
    let max: number = 0;
    const all: number[] = [];
    for (const m of this.models) { all.push(m.id); }
    for (const a of this.agents) { all.push(a.id); }
    for (const c of this.conversations) { all.push(c.id); }
    for (const m of this.messages) { all.push(m.id); }
    for (const t of this.tasks) { all.push(t.id); }
    for (const l of this.logs) { all.push(l.id); }
    for (const id of all) {
      if (id > max) { max = id; }
    }
    return max + 1;
  }

  // ---- persistence helpers ----

  private async readString(key: string, fallback: string): Promise<string> {
    if (this.pref === null) {
      return fallback;
    }
    const value: preferences.ValueType = await this.pref.get(key, fallback);
    return typeof value === 'string' ? value : fallback;
  }

  private async writeString(key: string, value: string): Promise<void> {
    if (this.pref === null) {
      return;
    }
    await this.pref.put(key, value);
    await this.pref.flush();
  }

  private async readList<T>(key: string): Promise<T[]> {
    const raw: string = await this.readString(key, '');
    if (raw.length === 0) {
      return [];
    }
    try {
      const parsed: Object = JSON.parse(raw) as Object;
      return parsed as T[];
    } catch (err) {
      hilog.error(0x0000, TAG, 'parse %{public}s failed', key);
      return [];
    }
  }

  async saveAll(): Promise<void> {
    await this.writeString('models', JSON.stringify(this.models));
    await this.writeString('agents', JSON.stringify(this.agents));
    await this.writeString('conversations', JSON.stringify(this.conversations));
    await this.writeString('messages', JSON.stringify(this.messages));
    await this.writeString('tasks', JSON.stringify(this.tasks));
    await this.writeString('logs', JSON.stringify(this.logs));
  }

  // ---- model helpers ----

  modelById(id: number): ModelConfig | undefined {
    for (const model of this.models) {
      if (model.id === id) {
        return model;
      }
    }
    return undefined;
  }

  /** A model is usable when enabled and (has a key or needs none). */
  isUsable(model: ModelConfig): boolean {
    if (!model.enabled || model.baseUrl.length === 0 || model.modelId.length === 0) {
      return false;
    }
    return model.encryptedKey.length > 0 || model.provider === 'ollama';
  }

  usableModels(): ModelConfig[] {
    return this.models.filter((m: ModelConfig) => this.isUsable(m));
  }

  firstUsableModel(): ModelConfig | undefined {
    const usable: ModelConfig[] = this.usableModels();
    return usable.length > 0 ? usable[0] : undefined;
  }

  connectedCount(): number {
    return this.models.filter((m: ModelConfig) => m.lastTestOk === 1).length;
  }

  totalCalls(): number {
    let sum: number = 0;
    for (const model of this.models) {
      sum += model.callCount;
    }
    return sum;
  }

  async setModelKey(model: ModelConfig, plainKey: string): Promise<void> {
    const trimmed: string = plainKey.trim();
    model.encryptedKey = trimmed.length === 0
      ? '' : await SecureKey.encrypt(this.keyMaterial, trimmed);
    // Changing the key invalidates the previous test result.
    model.lastTestOk = -1;
    model.lastTestAt = 0;
    await this.saveAll();
  }

  async plainKeyOf(model: ModelConfig): Promise<string> {
    if (model.encryptedKey.length === 0) {
      return '';
    }
    return SecureKey.decrypt(this.keyMaterial, model.encryptedKey);
  }

  // ---- conversation helpers ----

  messagesOf(conversationId: number): Message[] {
    return this.messages
      .filter((m: Message) => m.conversationId === conversationId)
      .sort((a: Message, b: Message) => a.createdAt - b.createdAt);
  }

  addMessage(conversationId: number, role: string, content: string): Message {
    const message: Message = {
      id: this.nextId(), conversationId: conversationId, role: role,
      content: content, createdAt: Date.now()
    };
    this.messages.push(message);
    return message;
  }

  logsOf(taskId: number): AutomationLog[] {
    return this.logs
      .filter((l: AutomationLog) => l.taskId === taskId)
      .sort((a: AutomationLog, b: AutomationLog) => b.startedAt - a.startedAt);
  }
}
