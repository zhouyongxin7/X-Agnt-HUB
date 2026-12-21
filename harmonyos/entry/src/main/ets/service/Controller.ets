import { HubStore } from '../data/HubStore';
import { Agent, ChatTurn, ModelConfig, ModelEndpoint } from '../model/Types';
import { ModelApi } from './ModelApi';

/**
 * V1.2 controller AI orchestration.
 *
 * Flow: the controller model decomposes the task and assigns subtasks
 * to enabled Agents (strict line format) -> each Agent executes with
 * its bound model (falling back to the controller model when the
 * bound one is unusable), results are passed forward -> the
 * controller integrates the final answer. Every step is reported
 * through onProgress so the chat page can show it live.
 *
 * If decomposition parsing fails, it honestly falls back to the
 * first two enabled Agents working by role; it never fakes a plan.
 */

export interface SubTask {
  agentName: string;
  instruction: string;
}

export type ProgressCallback = (text: string) => void;

export class Controller {
  private cancelled: boolean = false;

  cancel(): void {
    this.cancelled = true;
  }

  private async endpointOf(
    store: HubStore, model: ModelConfig
  ): Promise<ModelEndpoint> {
    return {
      provider: model.provider,
      baseUrl: model.baseUrl,
      modelId: model.modelId,
      apiKey: await store.plainKeyOf(model),
      temperature: model.temperature
    };
  }

  private modelForAgent(
    store: HubStore, agent: Agent, fallback: ModelConfig
  ): ModelConfig {
    if (agent.modelConfigId > 0) {
      const bound: ModelConfig | undefined = store.modelById(agent.modelConfigId);
      if (bound !== undefined && store.isUsable(bound)) {
        return bound;
      }
    }
    return fallback;
  }

  private parsePlan(text: string, agents: Agent[]): SubTask[] {
    const plan: SubTask[] = [];
    const lines: string[] = text.split('\n');
    for (const rawLine of lines) {
      const line: string = rawLine.trim();
      const sep: number = line.indexOf('：') >= 0 ? line.indexOf('：') : line.indexOf(':');
      if (sep <= 0) {
        continue;
      }
      const namePart: string = line.substring(0, sep).replace(/^[-*\d.、\s]+/, '').trim();
      const instruction: string = line.substring(sep + 1).trim();
      if (instruction.length === 0) {
        continue;
      }
      for (const agent of agents) {
        if (namePart.indexOf(agent.name) >= 0 || agent.name.indexOf(namePart) >= 0) {
          plan.push({ agentName: agent.name, instruction: instruction });
          break;
        }
      }
      if (plan.length >= 4) {
        break;
      }
    }
    return plan;
  }

  /**
   * Run one controller task. Returns the integrated final answer.
   * Throws with a user-readable message when nothing can run.
   */
  async run(
    store: HubStore,
    controllerModel: ModelConfig,
    task: string,
    onProgress: ProgressCallback
  ): Promise<string> {
    this.cancelled = false;
    const agents: Agent[] = store.agents.filter((a: Agent) => a.enabled);
    if (agents.length === 0) {
      throw new Error('还没有启用的 Agent，请先到 Agent 管理启用至少一个');
    }
    const controllerEndpoint: ModelEndpoint =
      await this.endpointOf(store, controllerModel);

    // 1) Decompose and assign.
    const roster: string = agents
      .map((a: Agent) => '- ' + a.name + '（' + a.role + '）')
      .join('\n');
    const planPrompt: string =
      '你是总控，负责拆解任务并分配给 Agent。可用 Agent：\n' + roster +
      '\n\n用户任务：' + task +
      '\n\n请拆成最多 4 个子任务，每行严格按格式输出，不要输出其他内容：\n' +
      'Agent名称：子任务说明';
    onProgress('总控正在拆解任务并分配 Agent…');
    let plan: SubTask[] = [];
    try {
      const planText: string = await ModelApi.completeChat(controllerEndpoint, [
        { role: 'user', content: planPrompt }
      ]);
      plan = this.parsePlan(planText, agents);
    } catch (err) {
      plan = [];
    }
    if (plan.length === 0) {
      onProgress('总控拆解未形成可用计划，改由前两个 Agent 按职责执行。');
      const fallbackAgents: Agent[] = agents.slice(0, 2);
      plan = fallbackAgents.map((a: Agent) => {
        const sub: SubTask = {
          agentName: a.name,
          instruction: '以你的职责（' + a.role + '）处理这个任务：' + task
        };
        return sub;
      });
    } else {
      const planLines: string = plan
        .map((s: SubTask, i: number) =>
          (i + 1).toString() + '. ' + s.agentName + '：' + s.instruction)
        .join('\n');
      onProgress('总控计划：\n' + planLines);
    }

    // 2) Agents execute in order, results passed forward.
    const results: string[] = [];
    for (const sub of plan) {
      if (this.cancelled) {
        throw new Error('已停止总控协作');
      }
      let agent: Agent = agents[0];
      for (const candidate of agents) {
        if (candidate.name === sub.agentName) {
          agent = candidate;
          break;
        }
      }
      const model: ModelConfig = this.modelForAgent(store, agent, controllerModel);
      onProgress('▶ ' + agent.name + ' 开始：' + sub.instruction);
      const turns: ChatTurn[] = [];
      if (agent.systemPrompt.length > 0) {
        turns.push({ role: 'system', content: agent.systemPrompt });
      }
      let userText: string = '总任务：' + task + '\n你的子任务：' + sub.instruction;
      if (results.length > 0) {
        userText += '\n\n前面 Agent 的成果：\n' + results.join('\n\n');
      }
      turns.push({ role: 'user', content: userText });
      const endpoint: ModelEndpoint = await this.endpointOf(store, model);
      const output: string = await ModelApi.completeChat(endpoint, turns);
      model.callCount += 1;
      results.push(agent.name + ' 的成果：\n' + output);
      const summary: string = output.length > 120
        ? output.substring(0, 120) + '…' : output;
      onProgress('✓ ' + agent.name + ' 完成：' + summary);
    }

    if (this.cancelled) {
      throw new Error('已停止总控协作');
    }

    // 3) Controller integrates.
    onProgress('总控正在整合各 Agent 成果…');
    const integratePrompt: string =
      '用户任务：' + task + '\n\n各 Agent 成果：\n' + results.join('\n\n') +
      '\n\n请整合为一份完整、条理清晰的最终答复，不要提及拆解过程。';
    const finalAnswer: string = await ModelApi.completeChat(controllerEndpoint, [
      { role: 'user', content: integratePrompt }
    ]);
    controllerModel.callCount += 1;
    await store.saveAll();
    return finalAnswer;
  }
}
