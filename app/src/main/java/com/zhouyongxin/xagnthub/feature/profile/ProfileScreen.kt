package com.zhouyongxin.xagnthub.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.zhouyongxin.xagnthub.core.ui.EmptyState
import com.zhouyongxin.xagnthub.core.ui.HubCard
import com.zhouyongxin.xagnthub.core.ui.PageHeader
import com.zhouyongxin.xagnthub.core.ui.ProviderLogo
import com.zhouyongxin.xagnthub.core.ui.SectionTitle
import com.zhouyongxin.xagnthub.core.ui.StatusText
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity
import com.zhouyongxin.xagnthub.domain.model.ProviderPresets

@Composable
fun ProfileScreen(
    models: List<ModelConfigEntity>,
    onSaveModel: (ModelConfigEntity, String?, () -> Unit) -> Unit,
    onDeleteModel: (ModelConfigEntity) -> Unit,
    onSetModelEnabled: (ModelConfigEntity, Boolean) -> Unit,
    onTestModel: (ModelConfigEntity, (String) -> Unit) -> Unit
) {
    var editing by remember { mutableStateOf<ModelConfigEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { PageHeader("个人中心", "API 管理 · 模型管理 · 安全设置") }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionTitle("AI 模型")
                }
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "添加自定义模型")
                }
            }
        }
        if (models.isEmpty()) {
            item { EmptyState("暂无模型", "点右上角加号添加自定义兼容 API。") }
        }
        val tierOrder = listOf(
            "free" to "免费",
            "freemium" to "有免费额度",
            "paid" to "付费"
        )
        tierOrder.forEach { (tier, tierLabel) ->
            val tierModels = models.filter {
                (ProviderPresets.byProvider(it.provider)?.tier ?: "paid") == tier
            }
            if (tierModels.isNotEmpty()) {
                item(key = "tier-$tier") { SectionTitle(tierLabel) }
            }
            items(tierModels, key = { it.id }) { model ->
            val preset = ProviderPresets.byProvider(model.provider)
            val presetNote = preset?.note.orEmpty()
            val uriHandler = LocalUriHandler.current
            HubCard {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProviderLogo(
                            provider = model.provider,
                            mark = preset?.mark ?: "AI",
                            brandColor = preset?.brandColor ?: 0xFF6E6E73,
                            size = 52
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                model.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = model.modelId.ifBlank { "未填写模型 ID" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = model.enabled,
                            onCheckedChange = { onSetModelEnabled(model, it) },
                            modifier = Modifier.scale(1.2f),
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedTrackColor = Color(0xFF30D158),
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF48484A),
                                uncheckedThumbColor = Color.White,
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val tierText = when (preset?.tier) {
                            "free" -> "免费"
                            "freemium" -> "免费额度"
                            else -> "付费"
                        }
                        val tierColor = when (preset?.tier) {
                            "free" -> Color(0xFF30D158)
                            "freemium" -> Color(0xFFFF9F0A)
                            else -> Color(0xFFAEAEB2)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tierColor.copy(alpha = 0.18f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                tierText,
                                color = tierColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        StatusText(
                            connected = model.isConnected,
                            configured = model.hasKey || model.provider == "ollama",
                            enabled = model.enabled
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { editing = model }) {
                            Icon(Icons.Filled.Edit, contentDescription = "编辑模型")
                        }
                        IconButton(onClick = { onDeleteModel(model) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除模型")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = buildString {
                            append(if (model.hasKey) "API Key 已加密保存" else "未填写 API Key")
                            append(" · 已调用 ${model.callCount} 次")
                            if (presetNote.isNotBlank()) append(" · $presetNote")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (!preset?.keyUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { uriHandler.openUri(preset!!.keyUrl) },
                                modifier = Modifier.weight(1f)
                            ) { Text("申请 API Key") }
                            Spacer(Modifier.width(10.dp))
                        }
                        Button(
                            onClick = {
                                onTestModel(model) { message ->
                                    testMessage = "${model.name}：$message"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("测试连接") }
                    }
                }
            }
            }
        }

        item { SectionTitle("安全与数据") }
        item {
            HubCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("本地优先", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "API Key 使用 Android Keystore 加密后保存在本机，不写入源码、不上传。" +
                            "对话、Agent 与自动化任务默认只存本地数据库。网络请求走 HTTPS" +
                            "（本地 Ollama 除外）。数据备份与恢复将在后续版本提供。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { SectionTitle("关于") }
        item {
            HubCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("X Agnt HUB", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "版本 V26.12.22 · Android 移动端 AI 智能中枢\n" +
                            "多 AI 模型集成 · 多智能体协作 · 自动化任务管理\n" +
                            "永鑫科技（YONGXIN TECHNOLOGY）\n" +
                            "作者：周永鑫（GitHub: zhouyongxin7）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    val updateUriHandler = LocalUriHandler.current
                    Button(
                        onClick = {
                            updateUriHandler.openUri(
                                "https://github.com/zhouyongxin7/X-Agnt-HUB/releases"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("检查版本更新") }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (creating) {
        ModelEditorDialog(
            initial = ModelConfigEntity(
                name = "", provider = "custom", baseUrl = "", modelId = ""
            ),
            onDismiss = { creating = false },
            onSave = { config, key -> onSaveModel(config, key) { creating = false } }
        )
    }
    editing?.let { model ->
        ModelEditorDialog(
            initial = model,
            onDismiss = { editing = null },
            onSave = { config, key -> onSaveModel(config, key) { editing = null } }
        )
    }
    testMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { testMessage = null },
            title = { Text("连接测试") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { testMessage = null }) { Text("好") }
            }
        )
    }
}

@Composable
private fun ModelEditorDialog(
    initial: ModelConfigEntity,
    onDismiss: () -> Unit,
    onSave: (ModelConfigEntity, String?) -> Unit
) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var baseUrl by remember(initial.id) { mutableStateOf(initial.baseUrl) }
    var modelId by remember(initial.id) { mutableStateOf(initial.modelId) }
    var apiKey by remember(initial.id) { mutableStateOf("") }
    var temperature by remember(initial.id) {
        mutableStateOf(initial.temperature.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "添加模型" else "编辑 ${initial.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("名称") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl, onValueChange = { baseUrl = it },
                    label = { Text("API Base URL") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = modelId, onValueChange = { modelId = it },
                    label = { Text("模型 ID") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it },
                    label = {
                        Text(
                            if (initial.hasKey) "API Key（留空表示不修改）"
                            else "API Key"
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = temperature, onValueChange = { temperature = it },
                    label = { Text("温度参数（0–2）") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Key 只保存在本机并经 Keystore 加密，请勿把 Key 发给任何人。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedTemp = temperature.toDoubleOrNull()
                        ?.coerceIn(0.0, 2.0) ?: 0.7
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            baseUrl = baseUrl.trim(),
                            modelId = modelId.trim(),
                            temperature = parsedTemp
                        ),
                        if (apiKey.isBlank() && initial.hasKey) null else apiKey
                    )
                },
                enabled = name.isNotBlank() && baseUrl.isNotBlank() && modelId.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
