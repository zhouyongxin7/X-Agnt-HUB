import { workScheduler } from '@kit.BackgroundTasksKit';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { AutomationTask } from '../model/Types';

const TAG: string = 'XAgntHUB';
const BUNDLE_NAME: string = 'com.zhouyongxin.xagnthub';
const ABILITY_NAME: string = 'AutomationWorkScheduler';

/**
 * Periodic automation scheduling via WorkScheduler (the HarmonyOS
 * counterpart of Android WorkManager): repeat cycle in hours with a
 * network constraint, executed by AutomationWorkScheduler extension.
 * The system may defer execution; it does not promise exact times.
 *
 * Alternative for exact-time reminders: reminderAgent
 * (@kit.BackgroundTasksKit) publishes a system reminder that can
 * wake the app — use it if a task needs a precise clock time rather
 * than a periodic cycle.
 */
export class Scheduler {
  private static workIdOf(task: AutomationTask): number {
    // WorkScheduler ids must be positive ints; task ids already are.
    return task.id;
  }

  static async syncTask(task: AutomationTask): Promise<void> {
    if (!task.enabled || task.intervalHours <= 0) {
      await Scheduler.cancelTask(task);
      return;
    }
    const workInfo: workScheduler.WorkInfo = {
      workId: Scheduler.workIdOf(task),
      bundleName: BUNDLE_NAME,
      abilityName: ABILITY_NAME,
      networkType: workScheduler.NetworkType.NETWORK_TYPE_ANY,
      isRepeat: true,
      repeatCycleTime: task.intervalHours * 60 * 60 * 1000,
      repeatCount: 0
    };
    try {
      workScheduler.startWork(workInfo);
      hilog.info(0x0000, TAG, 'scheduled task %{public}d every %{public}dh',
        task.id, task.intervalHours);
    } catch (err) {
      const message: string = err instanceof Error ? err.message : 'unknown';
      hilog.error(0x0000, TAG, 'startWork failed: %{public}s', message);
    }
  }

  static async cancelTask(task: AutomationTask): Promise<void> {
    try {
      const info: workScheduler.WorkInfo = {
        workId: Scheduler.workIdOf(task),
        bundleName: BUNDLE_NAME,
        abilityName: ABILITY_NAME
      };
      workScheduler.stopWork(info, false);
    } catch (err) {
      // Not scheduled (or already stopped): nothing to do.
      hilog.info(0x0000, TAG, 'stopWork noop for task %{public}d', task.id);
    }
  }
}
