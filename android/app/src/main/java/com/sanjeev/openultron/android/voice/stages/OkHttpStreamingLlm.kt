package com.sanjeev.openultron.android.voice.stages
import com.sanjeev.openultron.android.config.ProviderConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** OpenAI-compatible SSE client using one reusable OkHttp connection pool. */
class OkHttpStreamingLlm(
    private val config: ProviderConfig,
    private val client: OkHttpClient = sharedClient
) : Llm {
    override fun stream(messages: List<ChatMessage>): Flow<String> = channelFlow {
        require(config.endpoint.startsWith("https://")) { "LLM endpoint must use HTTPS." }
        require(config.apiKey.isNotBlank()) { "Provider API key has not been configured." }
        val messageArray = JSONArray()
        messages.forEach { message ->
            messageArray.put(JSONObject().put("role", message.role).put("content", message.content))
        }
        val payload = JSONObject().put("model", config.model)
            .put("stream", true).put("messages", messageArray)
        val request = Request.Builder().url(config.endpoint)
            .header("Authorization", "Bearer " + config.apiKey)
            .header("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE)).build()
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val detail = response.body?.string()?.take(500).orEmpty()
                    throw IllegalStateException("LLM HTTP " + response.code + ": " + detail)
                }
                val source = response.body?.source() ?: throw IllegalStateException("LLM response body was empty")
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    val delta = try {
                        JSONObject(data).optJSONArray("choices")?.optJSONObject(0)
                            ?.optJSONObject("delta")?.optString("content").orEmpty()
                    } catch (_: Exception) { "" }
                    if (delta.isNotEmpty()) send(delta)
                }
            }
        }
    }
    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val sharedClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true).build()
    }
}
