package com.zhouyongxin.xagnthub.core.network

import com.zhouyongxin.xagnthub.domain.model.ChatTurn
import kotlinx.coroutines.flow.Flow

/** Runtime credentials for one model call. Built in memory only. */
data class ModelEndpoint(
    val provider: String = "",
    val baseUrl: String,
    val modelId: String,
    val apiKey: String,
    val temperature: Double = 0.7
)

sealed class AdapterResult {
    data class Ok(val message: String) : AdapterResult()
    data class Error(val message: String) : AdapterResult()
}

/**
 * Unified model adapter. V1.0 ships the OpenAI-compatible implementation,
 * which covers OpenAI / Claude / Gemini (compatible endpoints) / DeepSeek /
 * Qwen / Zhipu / Ollama / custom APIs. Native adapters can be added later
 * without touching feature code.
 */
interface ModelAdapter {
    suspend fun testConnection(endpoint: ModelEndpoint): AdapterResult

    /** Emits incremental text deltas. Throws AdapterException on failure. */
    fun streamChat(endpoint: ModelEndpoint, turns: List<ChatTurn>): Flow<String>
}

class AdapterException(message: String) : Exception(message)
