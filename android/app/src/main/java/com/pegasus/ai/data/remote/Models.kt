package com.pegasus.ai.data.remote

import com.squareup.moshi.Json

data class ChatMessageDto(val role: String, val content: String)

data class MemoryFactDto(val key: String, val value: String)

data class ChatRequest(
    val message: String,
    val history: List<ChatMessageDto> = emptyList(),
    val memory: List<MemoryFactDto> = emptyList(),
    val language: String = "en",
)

data class ChatResponse(
    val reply: String,
    val provider: String,
)

data class SearchResultDto(
    val title: String,
    val url: String,
    val snippet: String,
)

data class SearchResponse(
    val query: String,
    val results: List<SearchResultDto> = emptyList(),
)

data class SummarizeRequest(
    val filename: String,
    val text: String,
)

data class SummarizeResponse(
    val summary: String,
)

data class TaskStepDto(
    val title: String,
    val tool: String,
    val requiresConfirmation: Boolean,
    @Json(name = "status") val status: String = "pending",
)

data class TaskDto(
    @Json(name = "id") val id: Long = 0,
    val goal: String,
    val steps: List<TaskStepDto> = emptyList(),
    val status: String = "pending",
)

data class TaskPlanRequest(val goal: String)

data class TaskStatusRequest(
    val status: String,
    val steps: List<TaskStepDto>? = null,
)

data class HealthResponse(val status: String, val providers: List<String> = emptyList())

data class ApiError(val detail: String)

data class QueryRequest(val query: String)

/** Serialized by Moshi as `{}` — used for endpoints that take no payload. */
class EmptyBody
