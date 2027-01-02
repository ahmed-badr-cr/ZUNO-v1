package com.ahmedbadr.myai.data.repository

import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemorySuggestionGeneratorTest {
    @Test
    fun resolvesPreferredMemoryModelOnlyWhenItIsSupported() {
        val activeModel = "gemini-3.8-flash"

        assertEquals(activeModel, resolveMemorySuggestionModelId(null, activeModel))
        assertEquals(activeModel, resolveMemorySuggestionModelId("   ", activeModel))
        assertEquals(activeModel, resolveMemorySuggestionModelId("unknown-model", activeModel))
        assertEquals(
            "gemini-3.5-flash-lite",
            resolveMemorySuggestionModelId("gemini-3.5-flash-lite", activeModel)
        )
    }

    @Test
    fun thinkingModelsUseLightestSupportedLevelAndSafeOutputLimit() {
        ModelCapabilityRegistry.chatModels
            .filter { it.supportsThinking }
            .forEach { model ->
                val settings = buildMemorySuggestionSettings(model.id)
                val expectedLevel = when {
                    "minimal" in model.thinkingLevels -> "minimal"
                    "low" in model.thinkingLevels -> "low"
                    else -> model.thinkingLevels.first()
                }

                assertEquals("thinking level for ${model.id}", expectedLevel, settings.thinkingLevel)
                assertEquals(
                    "output tokens for ${model.id}",
                    1024.coerceAtMost(model.maxOutputTokens),
                    settings.maxOutputTokens
                )
                if (model.defaultThinkingLevel == "high" &&
                    ("minimal" in model.thinkingLevels || "low" in model.thinkingLevels)
                ) {
                    assertFalse(settings.thinkingLevel == "high")
                }
            }
    }

    @Test
    fun thinkingBudgetModelsUseMinimumBudgetAndSafeOutputLimit() {
        ModelCapabilityRegistry.chatModels
            .filter { it.supportsThinkingBudget && !it.supportsThinking }
            .forEach { model ->
                val settings = buildMemorySuggestionSettings(model.id)
                val expectedBudget = model.thinkingBudgetMin?.takeIf { it > 0 } ?: 0

                assertEquals("thinking budget for ${model.id}", expectedBudget, settings.thinkingBudget)
                assertEquals(
                    "output tokens for ${model.id}",
                    1024.coerceAtMost(model.maxOutputTokens),
                    settings.maxOutputTokens
                )
            }
    }

    @Test
    fun remainingModelsBuildSettingsWithoutThinkingConfigurationErrors() {
        ModelCapabilityRegistry.chatModels
            .filterNot { it.supportsThinking || (it.supportsThinkingBudget && !it.supportsThinking) }
            .forEach { model ->
                val settings = buildMemorySuggestionSettings(model.id)
                assertEquals(
                    "output tokens for ${model.id}",
                    1024.coerceAtMost(model.maxOutputTokens),
                    settings.maxOutputTokens
                )
                assertTrue(settings.thinkingLevel.isBlank())
            }
    }
}
