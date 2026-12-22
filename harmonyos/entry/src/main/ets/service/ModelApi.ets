import { http } from '@kit.NetworkKit';
import { ChatTurn, ModelEndpoint } from '../model/Types';

/**
 * OpenAI-compatible chat adapter (all 22 presets share this path,
 * Claude/Gemini via their compatible endpoints).
 *
 * Rules carried over from the verified Android implementation:
 * - Connection test sends a minimal real chat completion (some
 *   providers, e.g. Zhipu, have no GET /models), with a 1024-token
 *   budget because current defaults are reasoning models and a
 *   1-token cap is eaten by thinking.
 * - openai/kimi/qwen/grok/groq/minimax take max_completion_tokens,
 *   custom endpoints get no cap, the rest take max_tokens.
 * - The untouched default temperature (0.7) is never sent: several
 *   providers reject a non-default temperature outright.
 *
 * HarmonyOS note: this version is non-streaming (one request, full
 * reply). Streaming SSE can be added later via http requestInStream
 * without changing callers.
 */

interface ChatMessageJson {
  role: string;
  content: string;
}

interface ChatRequestJson {
  model: string;
  messages: ChatMessageJson[];
  stream: boolean;
  temperature?: number;
  max_tokens?: number;
  max_completion_tokens?: number;
}

interface ChatChoiceJson {
  message?: ChatMessageJson;
  delta?: ChatMessageJson;
}

interface ChatErrorJson {
  message?: string;
  code?: string;
}

interface ChatResponseJson {
  choices?: ChatChoiceJson[];
  error?: ChatErrorJson;
}

export class ModelApi {
  private static chatUrl(baseUrl: string): string {
    const base: string = baseUrl.trim().replace(/\/+$/, '');
    if (base.endsWith('/chat/completions')) {
      return base;
    }
    return base + '/chat/completions';
  }

  /** Plain http would expose the key, so allow it only on this device or the LAN. */
  private static leaksKey(endpoint: ModelEndpoint): boolean {
    const url: string = endpoint.baseUrl.trim().toLowerCase();
    if (!url.startsWith('http://') || endpoint.apiKey.trim().length === 0) {
      return false;
    }
    const local: RegExp = /^http:\/\/(localhost|\[::1\]|[a-z0-9-]+\.local|(127|10)(\.\d{1,3}){3}|192\.168(\.\d{1,3}){2}|172\.(1[6-9]|2\d|3[01])(\.\d{1,3}){2})(:\d+)?(\/|$)/;
    return !local.test(url);
  }

  private static applyTokenBudget(
    endpoint: ModelEndpoint, payload: ChatRequestJson, budget: number
  ): void {
    switch (endpoint.provider) {
      case 'openai':
      case 'kimi':
      case 'qwen':
      case 'grok':
      case 'groq':
      case 'minimax':
        payload.max_completion_tokens = budget;
        break;
      case 'custom':
      case '':
        break; // Unknown endpoint: send no cap rather than guess a field.
      default:
        payload.max_tokens = budget;
        break;
    }
  }

  private static async postChat(
    endpoint: ModelEndpoint, payload: ChatRequestJson
  ): Promise<string> {
    if (ModelApi.leaksKey(endpoint)) {
      throw new Error('公网地址请使用 https://，http 会让 API Key 明文传输');
    }
    const request: http.HttpRequest = http.createHttp();
    try {
      const header: Record<string, string> = {
        'Content-Type': 'application/json'
      };
      if (endpoint.apiKey.trim().length > 0) {
        header['Authorization'] = 'Bearer ' + endpoint.apiKey.trim();
      }
      const response: http.HttpResponse = await request.request(
        ModelApi.chatUrl(endpoint.baseUrl),
        {
          method: http.RequestMethod.POST,
          header: header,
          extraData: JSON.stringify(payload),
          connectTimeout: 30000,
          readTimeout: 120000
        }
      );
      const body: string = typeof response.result === 'string'
        ? response.result : JSON.stringify(response.result);
      if (response.responseCode < 200 || response.responseCode >= 300) {
        throw new Error(ModelApi.describeHttpError(response.responseCode, body));
      }
      const parsed: ChatResponseJson = JSON.parse(body) as ChatResponseJson;
      if (parsed.error !== undefined && parsed.error.message !== undefined) {
        throw new Error('请求失败：' + parsed.error.message.substring(0, 200));
      }
      const choices: ChatChoiceJson[] = parsed.choices ?? [];
      if (choices.length === 0) {
        throw new Error('模型没有返回内容，请稍后重试');
      }
      const message: ChatMessageJson | undefined = choices[0].message;
      const content: string = message?.content ?? '';
      if (content.length === 0) {
        throw new Error('模型返回为空（思考模型可能需要更大输出预算）');
      }
      return content;
    } finally {
      request.destroy();
    }
  }

  private static describeHttpError(code: number, body: string): string {
    let detail: string = '';
    try {
      const parsed: ChatResponseJson = JSON.parse(body) as ChatResponseJson;
      detail = parsed.error?.message ?? '';
    } catch (err) {
      detail = body.substring(0, 160);
    }
    const suffix: string = detail.length > 0 ? '（' + detail.substring(0, 160) + '）' : '';
    if (code === 401 || code === 403) {
      return 'API Key 无效或无权限，请检查 Key' + suffix;
    }
    if (code === 404) {
      return '接口或模型不存在，请检查 Base URL 与模型 ID' + suffix;
    }
    if (code === 429) {
      return '请求被限流或余额/额度不足（429），请查厂商控制台余额' + suffix;
    }
    if (code >= 500) {
      return '厂商服务异常（' + code.toString() + '），请稍后重试' + suffix;
    }
    return '请求失败（HTTP ' + code.toString() + '）' + suffix;
  }

  /** Real connection test: validates key + model in one minimal call. */
  static async testConnection(endpoint: ModelEndpoint): Promise<void> {
    const payload: ChatRequestJson = {
      model: endpoint.modelId,
      messages: [{ role: 'user', content: 'hi' }],
      stream: false
    };
    ModelApi.applyTokenBudget(endpoint, payload, 1024);
    await ModelApi.postChat(endpoint, payload);
  }

  /** One full (non-streaming) chat completion. */
  static async completeChat(
    endpoint: ModelEndpoint, turns: ChatTurn[]
  ): Promise<string> {
    const messages: ChatMessageJson[] = turns.map((turn: ChatTurn) => {
      const item: ChatMessageJson = { role: turn.role, content: turn.content };
      return item;
    });
    const payload: ChatRequestJson = {
      model: endpoint.modelId,
      messages: messages,
      stream: false
    };
    if (endpoint.temperature !== 0.7) {
      payload.temperature = endpoint.temperature;
    }
    return ModelApi.postChat(endpoint, payload);
  }
}
