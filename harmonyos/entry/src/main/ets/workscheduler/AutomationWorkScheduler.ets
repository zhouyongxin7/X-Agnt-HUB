import { WorkSchedulerExtensionAbility, workScheduler } from '@kit.BackgroundTasksKit';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { HubStore } from '../data/HubStore';
import { AutomationTask } from '../model/Types';
import { AutomationRunner } from '../service/AutomationRunner';

const TAG: string = 'XAgntHUB';

/**
 * WorkScheduler extension: the system wakes this ability on the
 * repeat cycle registered in Scheduler.syncTask. It loads the local
 * store, runs every due enabled periodic task, and writes run logs
 * (failures included, no retry that would burn API quota).
 */
export default class AutomationWorkScheduler extends WorkSchedulerExtensionAbility {
  onWorkStart(workInfo: workScheduler.WorkInfo): void {
    hilog.info(0x0000, TAG, 'onWorkStart workId=%{public}d', workInfo.workId);
    this.runDueTasks(workInfo.workId).catch((err: Error) => {
      hilog.error(0x0000, TAG, 'scheduled run failed: %{public}s', err.message);
    });
  }

  onWorkStop(workInfo: workScheduler.WorkInfo): void {
    hilog.info(0x0000, TAG, 'onWorkStop workId=%{public}d', workInfo.workId);
  }

  private async runDueTasks(workId: number): Promise<void> {
    const store: HubStore = HubStore.getInstance();
    await store.init(this.context);
    for (const task of store.tasks) {
      const due: boolean = task.enabled && task.intervalHours > 0 &&
        (workId === 0 || task.id === workId);
      if (due) {
        const automationTask: AutomationTask = task;
        await AutomationRunner.runTask(store, automationTask, '定时');
      }
    }
  }
}
