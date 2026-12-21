import { HubStore } from '../data/HubStore';
import {
  AutomationLog, AutomationTask, ModelConfig, ModelEndpoint
} from '../model/Types';
import { ModelApi } from './ModelApi';

/**
 * V1.3 automation execution: run one task against its selected model
 * (or the first usable model), always writing a run log — including
 * honest failure reasons when no model is usable. Shared by the
 * manual "立即运行" button and the WorkScheduler extension.
 */
export class AutomationRunner {
  static async runTask(
    store: HubStore, task: AutomationTask, triggerSource: string
  ): Promise<AutomationLog> {
    const log: AutomationLog = {
      id: store.nextId(), taskId: task.id, startedAt: Date.now(),
      finishedAt: 0, status: '运行中', triggerSource: triggerSource, output: ''
    };
    store.logs.push(log);
    task.lastRunAt = log.startedAt;
    await store.saveAll();
    try {
      let model: ModelConfig | undefined = undefined;
      if (task.modelConfigId > 0) {
        const bound: ModelConfig | undefined = store.modelById(task.modelConfigId);
        if (bound !== undefined && store.isUsable(bound)) {
          model = bound;
        }
      }
      if (model === undefined) {
        model = store.firstUsableModel();
      }
      if (model === undefined) {
        throw new Error('没有可用的模型：请先在个人中心启用一个模型并填入 API Key');
      }
      const endpoint: ModelEndpoint = {
        provider: model.provider,
        baseUrl: model.baseUrl,
        modelId: model.modelId,
        apiKey: await store.plainKeyOf(model),
        temperature: model.temperature
      };
      const prompt: string = task.description.length > 0
        ? task.title + '\n\n' + task.description : task.title;
      const output: string = await ModelApi.completeChat(endpoint, [
        { role: 'user', content: prompt }
      ]);
      model.callCount += 1;
      log.status = '成功';
      log.output = output;
      task.lastStatus = '成功';
      task.lastResult = output.length > 200 ? output.substring(0, 200) + '…' : output;
    } catch (err) {
      const message: string = err instanceof Error ? err.message : '未知错误';
      log.status = '失败';
      log.output = message;
      task.lastStatus = '失败';
      task.lastResult = message;
    }
    log.finishedAt = Date.now();
    await store.saveAll();
    return log;
  }
}
