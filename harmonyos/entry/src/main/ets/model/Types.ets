/**
 * Domain types for X Agnt HUB (HarmonyOS).
 * Field-for-field mirror of the Android Room entities (v2) so the two
 * versions share one product spec and one data format.
 */

export interface ChatTurn {
  role: string; // system / user / assistant
  content: string;
}

/** Preset provider template. Ships unconnected; user adds their own key. */
export interface ProviderPreset {
  provider: string;
  displayName: string;
  baseUrl: string;
  modelId: string;
  needsKey: boolean;
  note: string;
  /** Official page where the user applies for an API key. */
  keyUrl: string;
  /** Brand colour as #RRGGBB for the provider logo tile. */
  brandColor: string;
  /** Short logo mark letter shown in the brand tile. */
  mark: string;
  /** Pricing tier: free / freemium (free quota) / paid. */
  tier: string;
}

export interface ModelConfig {
  id: number;
  name: string;
  provider: string;
  baseUrl: string;
  modelId: string;
  /** AES-GCM encrypted API key (Base64), never plain text. Empty = unset. */
  encryptedKey: string;
  temperature: number;
  enabled: boolean;
  /** -1 = never tested, 1 = last test passed, 0 = last test failed. */
  lastTestOk: number;
  lastTestAt: number;
  callCount: number;
  createdAt: number;
}

export interface Conversation {
  id: number;
  title: string;
  modelConfigId: number;
  agentId: number;
  createdAt: number;
  updatedAt: number;
}

export interface Message {
  id: number;
  conversationId: number;
  role: string; // user / assistant / system / process
  content: string;
  createdAt: number;
}

export interface Agent {
  id: number;
  name: string;
  role: string;
  systemPrompt: string;
  /** Bound model config id; 0 = use the controller/current model. */
  modelConfigId: number;
  enabled: boolean;
  /** Permission scope: 仅对话 / 可执行自动化 / 敏感操作需确认. */
  permissions: string;
  createdAt: number;
}

export interface AutomationTask {
  id: number;
  title: string;
  description: string;
  schedule: string;
  enabled: boolean;
  lastRunAt: number;
  /** Model used to execute; 0 = first usable model. */
  modelConfigId: number;
  /** Periodic interval in hours; 0 = manual only. */
  intervalHours: number;
  /** Last run outcome: '' never run / 成功 / 失败. */
  lastStatus: string;
  lastResult: string;
  createdAt: number;
}

export interface AutomationLog {
  id: number;
  taskId: number;
  startedAt: number;
  finishedAt: number;
  status: string; // 运行中 / 成功 / 失败
  triggerSource: string; // 手动 / 定时
  output: string;
}

export interface DepartmentSeed {
  name: string;
  role: string;
  prompt: string;
}

/** Endpoint handed to the network adapter; key already decrypted in memory. */
export interface ModelEndpoint {
  provider: string;
  baseUrl: string;
  modelId: string;
  apiKey: string;
  temperature: number;
}
