package com.zhouyongxin.xagnthub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zhouyongxin.xagnthub.core.theme.XAgntHubTheme
import com.zhouyongxin.xagnthub.feature.HubViewModel
import com.zhouyongxin.xagnthub.feature.agents.AgentsScreen
import com.zhouyongxin.xagnthub.feature.automation.AutomationScreen
import com.zhouyongxin.xagnthub.feature.chat.ChatScreen
import com.zhouyongxin.xagnthub.feature.home.HomeScreen
import com.zhouyongxin.xagnthub.feature.profile.ProfileScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            XAgntHubTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HubApp()
                }
            }
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("首页", Icons.Filled.Home),
    Tab("AI 对话", Icons.Filled.ChatBubble),
    Tab("Agent", Icons.Filled.SmartToy),
    Tab("自动化", Icons.Filled.Bolt),
    Tab("个人中心", Icons.Filled.Person)
)

@Composable
private fun HubApp(viewModel: HubViewModel = viewModel()) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val models by viewModel.modelConfigs.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val agents by viewModel.agents.collectAsState()
    val automationTasks by viewModel.automationTasks.collectAsState()
    val messageCount by viewModel.messageCount.collectAsState()
    val selectedConversationId by viewModel.selectedConversationId.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val streamingText by viewModel.streamingText.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(notice) {
        val text = notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.clearNotice()
    }

    val darkBg = isSystemInDarkTheme()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (darkBg) listOf(Color(0xFF1A1A22), Color(0xFF0D0D12), Color(0xFF12141C))
                    else listOf(Color(0xFFF4F2EC), Color(0xFFFAFAF8), Color(0xFFEEF1F6))
                )
            )
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF7FB2FF).copy(alpha = if (darkBg) 0.20f else 0.28f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .size(320.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFFFC7A8).copy(alpha = if (darkBg) 0.14f else 0.30f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            LiquidGlassTabBar(selectedTab = selectedTab, onSelect = { selectedTab = it })
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    models = models,
                    agents = agents,
                    conversations = conversations,
                    automationTasks = automationTasks,
                    messageCount = messageCount,
                    onGoChat = { selectedTab = 1 },
                    onGoModels = { selectedTab = 4 },
                    onGoAgents = { selectedTab = 2 }
                )
                1 -> ChatScreen(
                    models = models,
                    agents = agents,
                    conversations = conversations,
                    selectedConversationId = selectedConversationId,
                    messages = messages,
                    streamingText = streamingText,
                    isSending = isSending,
                    onSelectConversation = viewModel::selectConversation,
                    onNewConversation = { modelId, agentId ->
                        viewModel.newConversation(modelId, agentId) {}
                    },
                    onDeleteConversation = viewModel::deleteConversation,
                    onSend = viewModel::sendMessage,
                    onSendNew = viewModel::sendInNewConversation,
                    onStop = viewModel::stopSending,
                    onGoModels = { selectedTab = 4 }
                )
                2 -> AgentsScreen(
                    agents = agents,
                    models = models,
                    onSave = viewModel::saveAgent,
                    onDelete = viewModel::deleteAgent
                )
                3 -> AutomationScreen(
                    tasks = automationTasks,
                    onSave = viewModel::saveAutomationTask,
                    onDelete = viewModel::deleteAutomationTask,
                    onSetEnabled = viewModel::setAutomationEnabled
                )
                else -> ProfileScreen(
                    models = models,
                    onSaveModel = viewModel::saveModelConfig,
                    onDeleteModel = viewModel::deleteModelConfig,
                    onSetModelEnabled = viewModel::setModelEnabled,
                    onTestModel = viewModel::testModel
                )
            }
        }
    }
    }
}

/**
 * Floating liquid-glass tab bar, Apple style: one glass capsule that flows
 * like water between tabs — springy slide with a liquid stretch while moving.
 */
@Composable
private fun LiquidGlassTabBar(selectedTab: Int, onSelect: (Int) -> Unit) {
    val dark = isSystemInDarkTheme()
    val glassBrush = if (dark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.45f))
        )
    }
    val rim = if (dark) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.9f)
    val capsuleBrush = if (dark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.16f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.55f))
        )
    }
    val shape = RoundedCornerShape(34.dp)
    // iOS 26 behaviour: press and slide along the bar — the glass lens grows,
    // follows the finger with a trailing spring, ticks haptically per tab,
    // and settles on the nearest tab when released. Tap still switches.
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val positionAnim = remember { Animatable(selectedTab.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var dragTarget by remember { mutableFloatStateOf(selectedTab.toFloat()) }
    var barWidthPx by remember { mutableIntStateOf(1) }
    var lastTickTab by remember { mutableIntStateOf(selectedTab) }
    LaunchedEffect(selectedTab) {
        if (!dragging) {
            positionAnim.animateTo(
                selectedTab.toFloat(),
                spring(dampingRatio = 0.72f, stiffness = 190f)
            )
        }
    }
    val position = positionAnim.value
    val stretch = 1f + minOf(
        kotlin.math.abs((if (dragging) dragTarget else selectedTab.toFloat()) - position) * 0.45f,
        0.65f
    )
    val lensScaleY by animateFloatAsState(
        if (dragging) 1.28f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 260f),
        label = "lensGrow"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { barWidthPx = it.width }
                .pointerInput(tabs.size) {
                    fun tabAt(x: Float): Float {
                        val itemPx = barWidthPx.toFloat() / tabs.size
                        return (x / itemPx - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragTarget = tabAt(offset.x)
                            lastTickTab = kotlin.math.round(dragTarget).toInt()
                            scope.launch {
                                positionAnim.animateTo(
                                    dragTarget,
                                    spring(dampingRatio = 0.8f, stiffness = 420f)
                                )
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragTarget = tabAt(change.position.x)
                            val nearest = kotlin.math.round(dragTarget).toInt()
                            if (nearest != lastTickTab) {
                                lastTickTab = nearest
                                haptics.performHapticFeedback(
                                    HapticFeedbackType.TextHandleMove
                                )
                            }
                            scope.launch {
                                positionAnim.animateTo(
                                    dragTarget,
                                    spring(dampingRatio = 0.85f, stiffness = 520f)
                                )
                            }
                        },
                        onDragEnd = {
                            dragging = false
                            onSelect(kotlin.math.round(dragTarget).toInt())
                        },
                        onDragCancel = {
                            dragging = false
                            scope.launch {
                                positionAnim.animateTo(
                                    selectedTab.toFloat(),
                                    spring(dampingRatio = 0.72f, stiffness = 220f)
                                )
                            }
                        }
                    )
                }
                .shadow(18.dp, shape, clip = false)
                .clip(shape)
                .background(glassBrush)
                .border(1.dp, rim, shape)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            val itemWidth = maxWidth / tabs.size
            // The liquid capsule, sliding under the icons.
            Box(
                modifier = Modifier
                    .offset(x = itemWidth * position)
                    .width(itemWidth)
                    .height(52.dp)
                    .graphicsLayer {
                        scaleX = stretch
                        scaleY = lensScaleY * (2f - stretch.coerceAtMost(1.25f))
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .background(capsuleBrush)
                    .border(
                        1.dp,
                        if (dark) Color.White.copy(alpha = 0.45f)
                        else Color.White.copy(alpha = 0.95f),
                        RoundedCornerShape(26.dp)
                    )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTab == index
                    val scale by animateFloatAsState(
                        if (selected) 1.1f else 1f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
                        label = "tabScale"
                    )
                    val tint = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(23.dp).scale(scale)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tab.label,
                            color = tint,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold
                            else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
