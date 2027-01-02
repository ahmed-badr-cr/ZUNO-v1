package com.ahmedbadr.myai.data.repository

import com.ahmedbadr.myai.gemini.GeminiGenerateContentClient
import com.ahmedbadr.myai.gemini.GeminiTurn
import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import com.ahmedbadr.myai.gemini.ModelGenerationSettings
import org.json.JSONArray

internal fun resolveMemorySuggestionModelId(preferredModelId: String?, activeChatModelId: String): String =
    preferredModelId?.takeIf { it.isNotBlank() && ModelCapabilityRegistry.find(it) != null }
        ?: activeChatModelId

internal fun buildMemorySuggestionSettings(modelId: String): ModelGenerationSettings {
    val capability = ModelCapabilityRegistry.require(modelId)
    val base = ModelCapabilityRegistry.defaultSettings(modelId)
    val thinkingLevel = if (capability.supportsThinking) {
        when {
            "minimal" in capability.thinkingLevels -> "minimal"
            "low" in capability.thinkingLevels -> "low"
            else -> capability.thinkingLevels.first()
        }
    } else {
        base.thinkingLevel
    }
    val thinkingBudget = if (capability.supportsThinkingBudget && !capability.supportsThinking) {
        capability.thinkingBudgetMin?.takeIf { it > 0 } ?: 0
    } else {
        base.thinkingBudget
    }
    return base.copy(
        thinkingLevel = thinkingLevel,
        thinkingBudget = thinkingBudget,
        maxOutputTokens = 1024.coerceAtMost(capability.maxOutputTokens)
    )
}

class MemorySuggestionGenerator(
    private val client: GeminiGenerateContentClient = GeminiGenerateContentClient()
) {
    suspend fun suggest(
        modelId: String,
        apiKey: ByteArray,
        userMessage: String,
        assistantReply: String,
        onRequestAccepted: (() -> Unit)? = null,
        onTokenUsage: ((Int) -> Unit)? = null
    ): List<Pair<String, String>> {
        if (userMessage.isBlank() || assistantReply.isBlank()) return emptyList()
        val prompt = """
            Review this single exchange and identify at most 3 stable, useful facts or
            preferences about the user for future chats. Only suggest information explicitly
            stated by the user. Do not infer sensitive personal attributes, temporary details,
            secrets, API keys, passwords, or guesses. Do not suggest facts stated only by
            the assistant. Return ONLY a JSON array with objects containing string fields
            "title" and "content". Return [] if nothing qualifies.
            USER MESSAGE:
            ${userMessage.take(4000)}
            ASSISTANT REPLY:
            ${assistantReply.take(4000)}
        """.trimIndent()
        val result = client.generate(
            modelId = modelId,
            apiKey = apiKey,
            turns = listOf(GeminiTurn("user", prompt)),
            settings = buildMemorySuggestionSettings(modelId),
            onRequestAccepted = onRequestAccepted,
            onTokenUsage = onTokenUsage
        )
        val start = result.indexOf('[')
        val end = result.lastIndexOf(']')
        if (start < 0 || end < start) return emptyList()
        val array = JSONArray(result.substring(start, end + 1))
        return (0 until minOf(array.length(), 3)).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val title = item.optString("title").trim().take(80)
            val content = item.optString("content").trim().take(1000)
            if (title.isBlank() || content.isBlank()) null else title to content
        }
    }
}
