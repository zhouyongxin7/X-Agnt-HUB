package com.zhouyongxin.xagnthub.core.network

import com.zhouyongxin.xagnthub.domain.model.ChatTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class OpenAiCompatibleAdapter(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) : ModelAdapter {

    private fun normalizeBase(baseUrl: String): String = baseUrl.trim().trimEnd('/')

    /** Plain http would expose the key, so allow it only on this device or the LAN. */
    private fun leaksKey(endpoint: ModelEndpoint): Boolean {
        val url = normalizeBase(endpoint.baseUrl).toHttpUrlOrNull() ?: return false
        if (url.isHttps || endpoint.apiKey.isBlank()) return false
        val local = Regex(
            """localhost|::1|.*\.local|(127|10)(\.\d{1,3}){3}|192\.168(\.\d{1,3}){2}|172\.(1[6-9]|2\d|3[01])(\.\d{1,3}){2}"""
        )
        return !local.matches(url.host)
    }

    private fun Request.Builder.authorize(endpoint: ModelEndpoint): Request.Builder {
        if (endpoint.apiKey.isNotBlank()) {
            header("Authorization", "Bearer ${endpoint.apiKey.trim()}")
        }
        return this
    }

    override suspend fun testConnection(endpoint: ModelEndpoint): AdapterResult =
        withContext(Dispatchers.IO) {
            if (endpoint.baseUrl.isBlank()) {
                return@withContext AdapterResult.Error("Base URL 为空，请先填写接口地址")
            }
            if (leaksKey(endpoint)) {
                return@withContext AdapterResult.Error("公网地址请使用 https://，http 会让 API Key 明文传输")
            }
            // Some providers (e.g. Zhipu) have no GET /models endpoint, so test
            // with a minimal real chat completion instead: validates key + model.
            // Current defaults are reasoning models: a 1-token cap is eaten by
            // thinking (empty content / 400 on OpenAI), and several providers
            // reject a non-default temperature outright. So: no temperature,
            // and a 1024-token budget under the field name each provider uses.
            val payload = JSONObject()
                .put("model", endpoint.modelId)
                .put(
                    "messages",
                    JSONArray().put(
                        JSONObject().put("role", "user").put("content", "hi")
                    )
                )
                .put("stream", false)
            when (endpoint.provider) {
                // max_tokens is deprecated/rejected here; budget includes thinking.
                "openai", "kimi", "qwen", "grok", "groq", "minimax" ->
                    payload.put("max_completion_tokens", 1024)
                // Unknown/custom endpoints: send no cap rather than guess a field.
                "custom", "" -> Unit
                else -> payload.put("max_tokens", 1024)
            }
            val request = Request.Builder()
                .url(normalizeBase(endpoint.baseUrl) + "/chat/completions")
                .authorize(endpoint)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    when {
                        response.isSuccessful ->
                            AdapterResult.Ok("连接成功（HTTP ${response.code}）")
                        response.code == 401 || response.code == 403 ->
                            AdapterResult.Error("API Key 无效或无权限（HTTP ${response.code}）")
                        response.code == 404 ->
                            AdapterResult.Error(
                                "接口或模型不存在（HTTP 404），请检查 Base URL 与模型 ID " +
                                    response.body?.string().orEmpty().take(200)
                            )
                        else ->
                            AdapterResult.Error("连接失败（HTTP ${response.code}）")
                    }
                }
            } catch (e: UnknownHostException) {
                AdapterResult.Error("无法解析服务器地址，请检查网络或 Base URL")
            } catch (e: SocketTimeoutException) {
                AdapterResult.Error("连接超时，请检查网络后重试")
            } catch (e: IOException) {
                AdapterResult.Error("网络错误：${e.message ?: "未知错误"}")
            } catch (e: IllegalArgumentException) {
                AdapterResult.Error("Base URL 格式不正确")
            }
        }

    override fun streamChat(endpoint: ModelEndpoint, turns: List<ChatTurn>): Flow<String> =
        callbackFlow {
            if (leaksKey(endpoint)) throw AdapterException("公网地址请使用 https://，http 会让 API Key 明文传输")
            val messages = JSONArray()
            turns.forEach { turn ->
                messages.put(
                    JSONObject()
                        .put("role", turn.role)
                        .put("content", turn.content)
                )
            }
            val payload = JSONObject()
                .put("model", endpoint.modelId)
                .put("messages", messages)
                .put("stream", true)
            // 0.7 is the untouched default: omit it, because Claude/OpenAI/Kimi/
            // MiniMax reject or fix temperature and would 400 on every message.
            // Only an explicitly changed value is sent, as the user set it.
            if (endpoint.temperature != 0.7) {
                payload.put("temperature", endpoint.temperature)
            }

            val request = Request.Builder()
                .url(normalizeBase(endpoint.baseUrl) + "/chat/completions")
                .authorize(endpoint)
                .header("Accept", "text/event-stream")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val call = client.newCall(request)
            val thread = Thread {
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            val body = response.body?.string().orEmpty().take(300)
                            val hint = when (response.code) {
                                401, 403 -> "API Key 无效或无权限"
                                404 -> "接口或模型不存在，请检查 Base URL 与模型 ID"
                                429 -> "请求过于频繁或额度不足"
                                in 500..599 -> "服务端错误，请稍后重试"
                                else -> "请求失败"
                            }
                            close(AdapterException("$hint（HTTP ${response.code}）$body"))
                            return@use
                        }
                        val source = response.body?.source()
                            ?: run {
                                close(AdapterException("服务端未返回内容"))
                                return@use
                            }
                        while (!source.exhausted()) {
                            val line = source.readUtf8Line() ?: break
                            if (!line.startsWith("data:")) continue
                            val data = line.removePrefix("data:").trim()
                            if (data == "[DONE]") break
                            val delta = parseDelta(data)
                            if (delta.isNotEmpty()) trySend(delta)
                        }
                        close()
                    }
                } catch (e: UnknownHostException) {
                    close(AdapterException("无法解析服务器地址，请检查网络或 Base URL"))
                } catch (e: SocketTimeoutException) {
                    close(AdapterException("响应超时，请稍后重试"))
                } catch (e: IOException) {
                    if (!call.isCanceled()) {
                        close(AdapterException("网络错误：${e.message ?: "未知错误"}"))
                    }
                } catch (e: IllegalArgumentException) {
                    close(AdapterException("Base URL 格式不正确"))
                }
            }
            thread.isDaemon = true
            thread.start()
            awaitClose { call.cancel() }
        }.flowOn(Dispatchers.IO)

    private fun parseDelta(data: String): String {
        return try {
            val root = JSONObject(data)
            // Some aggregators (e.g. OpenRouter) can send an error chunk after
            // HTTP 200, mid-stream; surface it instead of ending silently.
            root.optJSONObject("error")?.let { err ->
                throw AdapterException(
                    "请求失败：" + err.optString("message", err.toString()).take(200)
                )
            }
            val choices = root.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: return ""
            // content is normally a string; Mistral can send a list of chunks.
            when (val content = delta.opt("content")) {
                is String -> content
                is JSONArray -> buildString {
                    for (i in 0 until content.length()) {
                        val part = content.optJSONObject(i)
                        if (part != null) append(part.optString("text", ""))
                        else append(content.optString(i, ""))
                    }
                }
                else -> ""
            }
        } catch (e: AdapterException) {
            throw e
        } catch (e: Exception) {
            ""
        }
    }
}
