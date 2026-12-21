package com.zhouyongxin.xagnthub.core.network

import com.zhouyongxin.xagnthub.domain.model.ChatTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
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
            // Some providers (e.g. Zhipu) have no GET /models endpoint, so test
            // with a minimal real chat completion instead: validates key + model.
            val payload = JSONObject()
                .put("model", endpoint.modelId)
                .put(
                    "messages",
                    JSONArray().put(
                        JSONObject().put("role", "user").put("content", "hi")
                    )
                )
                .put("max_tokens", 1)
                .put("stream", false)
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
                .put("temperature", endpoint.temperature)
                .put("stream", true)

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
            val choices = JSONObject(data).optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: return ""
            delta.optString("content", "")
        } catch (e: Exception) {
            ""
        }
    }
}
