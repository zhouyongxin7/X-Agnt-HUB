package com.zhouyongxin.xagnthub.feature.automation

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.zhouyongxin.xagnthub.core.network.OpenAiCompatibleAdapter
import com.zhouyongxin.xagnthub.data.db.AppDatabase
import com.zhouyongxin.xagnthub.data.db.AutomationTaskEntity
import com.zhouyongxin.xagnthub.data.repository.HubRepository
import java.util.concurrent.TimeUnit

/**
 * V1.3 scheduled execution: WorkManager runs the task in the background,
 * makes a real model call and writes a run log. The outcome (success or
 * failure) is recorded in the log either way, so the worker itself reports
 * success to avoid WorkManager retry storms burning API quota.
 */
class AutomationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, 0L)
        if (taskId == 0L) return Result.failure()
        val repository = HubRepository(
            AppDatabase.get(applicationContext),
            OpenAiCompatibleAdapter()
        )
        val task = repository.automationTaskById(taskId) ?: return Result.failure()
        if (!task.enabled || task.intervalHours <= 0) return Result.success()
        repository.runAutomationTask(task, triggerSource = "定时")
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
    }
}

object AutomationScheduler {

    private fun workName(taskId: Long) = "automation-task-$taskId"

    /** (Re)schedule or cancel the periodic work to match the task state. */
    fun sync(context: Context, task: AutomationTaskEntity) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (!task.enabled || task.intervalHours <= 0 || task.id == 0L) {
            if (task.id != 0L) manager.cancelUniqueWork(workName(task.id))
            return
        }
        // WorkManager periodic minimum is 15 minutes; our choices are >= 1h.
        val request = PeriodicWorkRequestBuilder<AutomationWorker>(
            task.intervalHours.toLong(), TimeUnit.HOURS
        )
            .setInputData(workDataOf(AutomationWorker.KEY_TASK_ID to task.id))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        manager.enqueueUniquePeriodicWork(
            workName(task.id),
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context, taskId: Long) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(workName(taskId))
    }
}
