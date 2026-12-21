package com.zhouyongxin.xagnthub.feature.automation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zhouyongxin.xagnthub.core.ui.EmptyState
import com.zhouyongxin.xagnthub.core.ui.HubCard
import com.zhouyongxin.xagnthub.core.ui.PageHeader
import com.zhouyongxin.xagnthub.data.db.AutomationLogEntity
import com.zhouyongxin.xagnthub.data.db.AutomationTaskEntity
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTime(millis: Long): String =
    if (millis == 0L) "尚未执行"
    else SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

@Composable
fun AutomationScreen(
    tasks: List<AutomationTaskEntity>,
    logs: List<AutomationLogEntity>,
    models: List<ModelConfigEntity>,
    runningTaskIds: Set<Long>,
    onSave: (AutomationTaskEntity, () -> Unit) -> Unit,
    onDelete: (AutomationTaskEntity) -> Unit,
    onSetEnabled: (AutomationTaskEntity, Boolean) -> Unit,
    onRunNow: (AutomationTaskEntity) -> Unit
) {
    var editing by remember { mutableStateOf<AutomationTaskEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var confirmRun by remember { mutableStateOf<AutomationTaskEntity?>(null) }
    var confirmDelete by remember { mutableStateOf<AutomationTaskEntity?>(null) }
    var viewingLogsOf by remember { mutableStateOf<AutomationTaskEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    PageHeader("自动化", "立即运行 · 定时调度 · 运行日志")
                }
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "新建自动化任务")
                }
            }
        }
        item {
            Text(
                "任务会真实调用所选模型执行并把结果写入日志；开启定时后由系统在后台周期执行" +
                    "（需联网）。删除文件、发送信息、支付等敏感操作不会被自动执行，必须二次确认。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (tasks.isEmpty()) {
            item {
                EmptyState(
                    "暂无自动化任务",
                    "点右上角加号创建任务，写清要做什么，可立即运行或设定时周期。"
                )
            }
        }
        items(tasks, key = { it.id }) { task ->
            HubCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = when {
                                    task.intervalHours > 0 ->
                                        "每 ${task.intervalHours} 小时定时执行" +
                                            if (task.enabled) "" else "（未开启）"
                                    task.schedule.isNotBlank() -> task.schedule
                                    else -> "仅手动运行"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = task.enabled,
                            onCheckedChange = { onSetEnabled(task, it) }
                        )
                        IconButton(onClick = { editing = task }) {
                            Icon(Icons.Filled.Edit, contentDescription = "编辑任务")
                        }
                        IconButton(onClick = { confirmDelete = task }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除任务")
                        }
                    }
                    if (task.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(task.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    val modelName = models.firstOrNull { it.id == task.modelConfigId }?.name
                    Text(
                        text = "执行模型：${modelName ?: "第一个可用模型"} · " +
                            "上次执行：${formatTime(task.lastRunAt)}" +
                            if (task.lastStatus.isNotBlank()) "（${task.lastStatus}）" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (task.lastResult.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = task.lastResult,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 4
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { confirmRun = task },
                            enabled = task.id !in runningTaskIds,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Text(if (task.id in runningTaskIds) "执行中…" else "立即运行")
                        }
                        OutlinedButton(
                            onClick = { viewingLogsOf = task },
                            modifier = Modifier.weight(1f)
                        ) { Text("运行日志") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (creating) {
        TaskEditorDialog(
            initial = AutomationTaskEntity(title = ""),
            models = models,
            onDismiss = { creating = false },
            onSave = { task -> onSave(task) { creating = false } }
        )
    }
    editing?.let { task ->
        TaskEditorDialog(
            initial = task,
            models = models,
            onDismiss = { editing = null },
            onSave = { updated -> onSave(updated) { editing = null } }
        )
    }
    confirmRun?.let { task ->
        AlertDialog(
            onDismissRequest = { confirmRun = null },
            title = { Text("立即运行「${task.title}」？") },
            text = { Text("将真实调用模型执行该任务并产生 API 用量，结果写入运行日志。") },
            confirmButton = {
                Button(onClick = {
                    confirmRun = null
                    onRunNow(task)
                }) { Text("运行") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRun = null }) { Text("取消") }
            }
        )
    }
    confirmDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("删除「${task.title}」？") },
            text = { Text("任务与它的运行日志会被删除，定时调度同时取消。此操作不可恢复。") },
            confirmButton = {
                Button(onClick = {
                    confirmDelete = null
                    onDelete(task)
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("取消") }
            }
        )
    }
    viewingLogsOf?.let { task ->
        val taskLogs = logs.filter { it.taskId == task.id }
        AlertDialog(
            onDismissRequest = { viewingLogsOf = null },
            title = { Text("「${task.title}」运行日志") },
            text = {
                if (taskLogs.isEmpty()) {
                    Text("还没有运行记录。点「立即运行」或开启定时后，这里会显示每次结果。")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(taskLogs, key = { it.id }) { log ->
                            Column {
                                Text(
                                    "${formatTime(log.startedAt)} · ${log.triggerSource} · ${log.status}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (log.output.isNotBlank()) {
                                    Text(log.output, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingLogsOf = null }) { Text("关闭") }
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initial: AutomationTaskEntity,
    models: List<ModelConfigEntity>,
    onDismiss: () -> Unit,
    onSave: (AutomationTaskEntity) -> Unit
) {
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var description by remember(initial.id) { mutableStateOf(initial.description) }
    var modelId by remember(initial.id) { mutableLongStateOf(initial.modelConfigId) }
    var intervalHours by remember(initial.id) { mutableIntStateOf(initial.intervalHours) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "新建自动化任务" else "编辑自动化任务") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("任务名称") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    label = { Text("要做什么（执行时发给模型）") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2
                )
                Text("执行模型", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = modelId == 0L,
                        onClick = { modelId = 0L },
                        label = { Text("第一个可用") }
                    )
                    models.forEach { model ->
                        FilterChip(
                            selected = modelId == model.id,
                            onClick = { modelId = model.id },
                            label = { Text(model.name) }
                        )
                    }
                }
                Text("定时周期（开启任务开关后生效）", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "仅手动", 1 to "每小时", 6 to "每 6 小时", 12 to "每 12 小时", 24 to "每天")
                        .forEach { (hours, label) ->
                            FilterChip(
                                selected = intervalHours == hours,
                                onClick = { intervalHours = hours },
                                label = { Text(label) }
                            )
                        }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            description = description.trim(),
                            schedule = if (intervalHours > 0) "每 $intervalHours 小时" else "",
                            modelConfigId = modelId,
                            intervalHours = intervalHours
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
