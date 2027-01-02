package com.ahmedbadr.myai.gemini

import org.json.JSONObject

data class GeminiUsageMetadata(
    val promptTokenCount: Int,
    val candidatesTokenCount: Int,
    val totalTokenCount: Int,
    val thoughtsTokenCount: Int
)

internal data class GeminiStreamChunk(
    val text: String,
    val finished: Boolean,
    val errorMessage: String? = null,
    val usage: GeminiUsageMetadata? = null,
    val grounding: GeminiGroundingMetadata? = null,
    val finishReason: String? = null,
    val blockReason: String? = null,
    val errorStatusCode: Int? = null,
    val rawErrorPayload: String? = null
)

/** Parses one JSON data payload from Gemini's streamGenerateContent SSE response. */
internal object GeminiStreamParser {
    fun parse(payload: String): GeminiStreamChunk {
        val root = JSONObject(payload)
        val usage = root.optJSONObject("usageMetadata")?.let {
            val prompt = it.optInt("promptTokenCount", 0)
            val candidates = it.optInt("candidatesTokenCount", 0)
            val thoughts = it.optInt("thoughtsTokenCount", 0)
            GeminiUsageMetadata(
                promptTokenCount = prompt,
                candidatesTokenCount = candidates,
                totalTokenCount = it.optInt("totalTokenCount", prompt + candidates + thoughts),
                thoughtsTokenCount = thoughts
            )
        }

        val apiError = root.optJSONObject("error")
        if (apiError != null) {
            val statusCode = apiError.optInt("code", 0).takeIf { it in 400..599 }
            return GeminiStreamChunk(
                text = "",
                finished = false,
                errorMessage = apiError.optString("message").ifBlank { "Gemini streaming request failed" },
                usage = usage,
                errorStatusCode = statusCode,
                rawErrorPayload = payload
            )
        }

        val candidates = root.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val reason = root.optJSONObject("promptFeedback")?.optString("blockReason")
                ?.takeIf { it.isNotBlank() && it != "BLOCK_REASON_UNSPECIFIED" }
            return GeminiStreamChunk(
                text = "",
                finished = usage != null && reason == null,
                blockReason = reason,
                usage = usage
            )
        }

        val candidate = candidates.optJSONObject(0)
        val parts = candidate?.optJSONObject("content")?.optJSONArray("parts")
        val text = buildString {
            if (parts != null) {
                for (index in 0 until parts.length()) {
                    val part = parts.optJSONObject(index) ?: continue
                    if (!part.optBoolean("thought", false)) append(part.optString("text"))
                }
            }
        }
        val grounding = GeminiGroundingMetadata.extractFromCandidate(candidate)
        val finishReason = candidate?.optString("finishReason").orEmpty()
        return GeminiStreamChunk(
            text = text,
            finished = finishReason.isNotBlank() && finishReason != "FINISH_REASON_UNSPECIFIED",
            usage = usage,
            grounding = grounding,
            finishReason = finishReason.takeIf { it.isNotBlank() && it != "FINISH_REASON_UNSPECIFIED" }
        )
    }
}
