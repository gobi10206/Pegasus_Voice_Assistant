package com.pegasus.ai.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit

class ApiException(message: String) : Exception(message)

/**
 * HTTP client for the PEGASUS AI FastAPI backend.
 * Base URL and API key are supplied at runtime from SettingsStore / encrypted storage,
 * so no secret or host is hardcoded.
 */
class PegasusApiClient {
    @Volatile var baseUrl: String = "http://10.0.2.2:8000"
    @Volatile var apiKey: String? = null

    private val client = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC // never logs headers or bodies
        })
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val moshi = Moshi.Builder().build()

    suspend fun health(): HealthResponse = get("/api/v1/health", HealthResponse::class.java)

    suspend fun chat(request: ChatRequest): ChatResponse =
        post("/api/v1/chat", request, ChatResponse::class.java)

    suspend fun search(query: String): SearchResponse =
        post("/api/v1/search", QueryRequest(query), SearchResponse::class.java)

    suspend fun summarize(filename: String, text: String): SummarizeResponse =
        post("/api/v1/documents/summarize", SummarizeRequest(filename, text), SummarizeResponse::class.java)

    suspend fun summarizeFile(filename: String, content: ByteArray): SummarizeResponse =
        withContext(Dispatchers.IO) {
            val body = okhttp3.MultipartBody.Builder()
                .setType(okhttp3.MultipartBody.FORM)
                .addFormDataPart(
                    "file", filename,
                    content.toRequestBody(okhttp3.MediaType.get("application/octet-stream")),
                )
                .build()
            val builder = Request.Builder()
                .url(baseUrl.trimEnd('/') + "/api/v1/documents/summarize-file")
                .post(body)
            apiKey?.let { builder.header("X-API-Key", it) }
            client.newCall(builder.build()).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching {
                        moshi.adapter(ApiError::class.java).fromJson(responseBody)?.detail
                    }.getOrNull()
                    throw ApiException(detail ?: "HTTP ${response.code}")
                }
                moshi.adapter(SummarizeResponse::class.java).fromJson(responseBody)
                    ?: throw ApiException("Empty response")
            }
        }

    suspend fun planTask(goal: String): TaskDto =
        post("/api/v1/tasks/plan", TaskPlanRequest(goal), TaskDto::class.java)

    suspend fun listTasks(): List<TaskDto> {
        val type = Types.newParameterizedType(List::class.java, TaskDto::class.java)
        return get("/api/v1/tasks", type)
    }

    suspend fun updateTaskStatus(id: Long, status: String, steps: List<TaskStepDto>? = null): TaskDto =
        patch("/api/v1/tasks/$id", TaskStatusRequest(status, steps), TaskDto::class.java)

    suspend fun cancelTask(id: Long): TaskDto =
        post("/api/v1/tasks/$id/cancel", EmptyBody(), TaskDto::class.java)

    private suspend fun <T> get(path: String, responseType: Type): T =
        request("GET", path, null, responseType)

    private suspend fun <T> post(path: String, body: Any, responseType: Type): T =
        request("POST", path, body, responseType)

    private suspend fun <T> patch(path: String, body: Any, responseType: Type): T =
        request("PATCH", path, body, responseType)

    private suspend fun <T> request(
        method: String,
        path: String,
        body: Any?,
        responseType: Type,
    ): T = withContext(Dispatchers.IO) {
        val json = body?.let { moshi.adapter(it.javaClass).toJson(it) }
        val requestBody = json?.toRequestBody(okhttp3.MediaType.get("application/json; charset=utf-8"))
        val builder = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .method(method, if (method == "GET") null else requestBody ?: "".toRequestBody())
        apiKey?.let { builder.header("X-API-Key", it) }
        if (body != null) builder.header("Content-Type", "application/json")

        client.newCall(builder.build()).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching {
                    moshi.adapter(ApiError::class.java).fromJson(responseBody)?.detail
                }.getOrNull()
                throw ApiException(detail ?: "HTTP ${response.code}")
            }
            @Suppress("UNCHECKED_CAST")
            moshi.adapter<Any>(responseType).fromJson(responseBody) as T
        }
    }
}
