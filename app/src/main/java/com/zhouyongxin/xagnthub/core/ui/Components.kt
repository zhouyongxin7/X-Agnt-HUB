package com.zhouyongxin.xagnthub.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.zhouyongxin.xagnthub.core.theme.Silver
import com.zhouyongxin.xagnthub.core.theme.StatusGreen
import com.zhouyongxin.xagnthub.core.theme.StatusOrange

/**
 * Liquid-glass card used on every page: translucent gradient, bright rim,
 * soft shadow — the same material as the tab bar lens.
 */
@Composable
fun HubCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(28.dp)
    val glass = if (dark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.35f))
        )
    }
    val rim = if (dark) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 1f)
    var m = modifier
        .fillMaxWidth()
        .shadow(8.dp, shape, clip = false)
        .clip(shape)
        .background(glass)
        .border(1.dp, rim, shape)
    if (onClick != null) {
        m = m.clickable { onClick() }
    }
    Box(modifier = m) {
        content()
        // Caustic specular band along the top edge, like light through glass.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (dark) 0.20f else 0.55f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 24.dp, bottom = 10.dp)
    )
}

@Composable
fun PageHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Honest connection state: only a passed test shows green. */
@Composable
fun StatusDot(connected: Boolean, configured: Boolean) {
    val color = when {
        connected -> StatusGreen
        configured -> StatusOrange
        else -> Silver
    }
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun StatusText(connected: Boolean, configured: Boolean, enabled: Boolean) {
    val text = when {
        connected -> "已连接"
        !enabled -> "未启用"
        configured -> "已配置 · 未验证"
        else -> "未连接"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        StatusDot(connected, configured)
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyState(title: String, hint: String) {
    HubCard {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatBlock(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Real vendor logo bundled in the app (official site icon), falling back
 * to the brand-coloured initial tile for custom providers.
 */
@Composable
fun ProviderLogo(provider: String, mark: String, brandColor: Long, size: Int = 44) {
    val resId = when (provider) {
        "openai" -> com.zhouyongxin.xagnthub.R.drawable.logo_openai
        "claude" -> com.zhouyongxin.xagnthub.R.drawable.logo_claude
        "gemini" -> com.zhouyongxin.xagnthub.R.drawable.logo_gemini
        "deepseek" -> com.zhouyongxin.xagnthub.R.drawable.logo_deepseek
        "qwen" -> com.zhouyongxin.xagnthub.R.drawable.logo_qwen
        "zhipu" -> com.zhouyongxin.xagnthub.R.drawable.logo_zhipu
        "kimi" -> com.zhouyongxin.xagnthub.R.drawable.logo_kimi
        "doubao" -> com.zhouyongxin.xagnthub.R.drawable.logo_doubao
        "ernie" -> com.zhouyongxin.xagnthub.R.drawable.logo_ernie
        "hunyuan" -> com.zhouyongxin.xagnthub.R.drawable.logo_hunyuan
        "minimax" -> com.zhouyongxin.xagnthub.R.drawable.logo_minimax
        "stepfun" -> com.zhouyongxin.xagnthub.R.drawable.logo_stepfun
        "yi" -> com.zhouyongxin.xagnthub.R.drawable.logo_yi
        "spark" -> com.zhouyongxin.xagnthub.R.drawable.logo_spark
        "grok" -> com.zhouyongxin.xagnthub.R.drawable.logo_grok
        "mistral" -> com.zhouyongxin.xagnthub.R.drawable.logo_mistral
        "cohere" -> com.zhouyongxin.xagnthub.R.drawable.logo_cohere
        "perplexity" -> com.zhouyongxin.xagnthub.R.drawable.logo_perplexity
        "openrouter" -> com.zhouyongxin.xagnthub.R.drawable.logo_openrouter
        "siliconflow" -> com.zhouyongxin.xagnthub.R.drawable.logo_siliconflow
        "groq" -> com.zhouyongxin.xagnthub.R.drawable.logo_groq
        "together" -> com.zhouyongxin.xagnthub.R.drawable.logo_together
        "ollama" -> com.zhouyongxin.xagnthub.R.drawable.logo_ollama
        else -> 0
    }
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (resId != 0) Color.White else Color(brandColor)),
        contentAlignment = Alignment.Center
    ) {
        if (resId != 0) {
            Image(
                painter = androidx.compose.ui.res.painterResource(resId),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((size - 12).dp)
            )
        } else {
            Text(
                text = mark,
                color = Color.White,
                fontSize = if (mark.length > 1) 14.sp else 19.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
