package com.ahmedbadr.myai.swarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZunoStage7SwarmSettingsAndSquadsTest {

    @Test
    fun formatReadyKeysLabel_clampsNegativeAndFormatsSingularAndPluralCounts() {
        assertEquals("0 keys ready", formatReadyKeysLabel(-1))
        assertEquals("0 keys ready", formatReadyKeysLabel(0))
        assertEquals("1 key ready", formatReadyKeysLabel(1))
        assertEquals("2 keys ready", formatReadyKeysLabel(2))
        assertEquals("12 keys ready", formatReadyKeysLabel(12))
    }

    @Test
    fun formatSquadEditorCharCounter_clampsLengthAndMaximumSafely() {
        assertEquals("0/48", formatSquadEditorCharCounter(0, 48))
        assertEquals("14/48", formatSquadEditorCharCounter(14, 48))
        assertEquals("420/1000", formatSquadEditorCharCounter(420, 1000))
        assertEquals("0/48", formatSquadEditorCharCounter(-5, 48))
        assertEquals("3/1", formatSquadEditorCharCounter(3, 0))
    }

    @Test
    fun shouldUseWideSquadIdentityRow_respectsViewportThreshold() {
        assertEquals(false, shouldUseWideSquadIdentityRow(360))
        assertEquals(false, shouldUseWideSquadIdentityRow(412))
        assertEquals(false, shouldUseWideSquadIdentityRow(459))
        assertEquals(true, shouldUseWideSquadIdentityRow(460))
        assertEquals(true, shouldUseWideSquadIdentityRow(597))
    }

    @Test
    fun resolveSquadEditorValidationHint_returnsHintForInvalidSquadNameOrMembers() {
        val validMembers = listOf(
            member("one", "Researcher", "Research the topic"),
            member("two", "Reviewer", "Review the findings")
        )

        assertEquals("Add a squad name and fill every member's name & role to save", resolveSquadEditorValidationHint("", validMembers))
        assertNotNull(resolveSquadEditorValidationHint("   ", validMembers))
        assertNotNull(
            resolveSquadEditorValidationHint(
                "One member",
                listOf(member("one", "Researcher", "Research the topic"))
            )
        )
        assertNotNull(
            resolveSquadEditorValidationHint(
                "Blank member name",
                listOf(
                    member("one", "", "Research the topic"),
                    member("two", "Reviewer", "Review the findings")
                )
            )
        )
        assertNotNull(
            resolveSquadEditorValidationHint(
                "Blank member instruction",
                listOf(
                    member("one", "Researcher", ""),
                    member("two", "Reviewer", "Review the findings")
                )
            )
        )
    }

    @Test
    fun resolveSquadEditorValidationHint_returnsNullForCompleteValidSquad() {
        val members = listOf(
            member("one", "Researcher", "Research the topic"),
            member("two", "Reviewer", "Review the findings")
        )

        assertNull(resolveSquadEditorValidationHint("Valid squad", members))
    }

    private fun member(id: String, name: String, instruction: String) =
        CustomSquadMember(id = id, name = name, instruction = instruction)

    @Test
    fun resolveSwarmSettingsVisibilityStrictlyGatesThinkingSamplingSafetyAndJudgeStyle() {
        val geminiLevels = SwarmModelDescriptor(
            id = "gemini-levels", displayName = "Gemini Levels",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536,
            thinkingLevels = listOf("minimal", "low", "medium", "high"),
            supportsSafetySettings = true, supportsSystemInstruction = true, supportsSampling = false
        )
        val budgetModel = SwarmModelDescriptor(
            id = "budget-model", displayName = "Budget Model",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536, thinkingLevels = emptyList(),
            thinkingBudgetMin = 0, thinkingBudgetMax = 24_576,
            supportsSafetySettings = true, supportsSystemInstruction = true, supportsSampling = false
        )
        val gemmaLike = SwarmModelDescriptor(
            id = "gemma-like", displayName = "Gemma-like",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 32_768, thinkingLevels = emptyList(),
            thinkingBudgetMin = null, thinkingBudgetMax = null,
            supportsSafetySettings = false, supportsSystemInstruction = false, supportsSampling = true
        )

        val caseA = resolveSwarmSettingsVisibility(geminiLevels, geminiLevels)
        assertTrue(caseA.showWorkerThinkingLevels)
        assertEquals(false, caseA.showWorkerThinkingBudget)
        assertEquals(false, caseA.showWorkerSampling)
        assertTrue(caseA.showJudgeThinkingLevels)
        assertTrue(caseA.showJudgeOutputStyle)
        assertTrue(caseA.showSafetySettings)
        assertNull(caseA.safetyScopeHint)

        val caseB = resolveSwarmSettingsVisibility(budgetModel, geminiLevels)
        assertEquals(false, caseB.showWorkerThinkingLevels)
        assertTrue(caseB.showWorkerThinkingBudget)
        assertEquals(false, caseB.showWorkerSampling)

        val caseC = resolveSwarmSettingsVisibility(gemmaLike, gemmaLike)
        assertEquals(false, caseC.showWorkerThinkingLevels)
        assertEquals(false, caseC.showWorkerThinkingBudget)
        assertTrue(caseC.showWorkerSampling)
        assertEquals(false, caseC.showJudgeThinkingLevels)
        assertEquals(false, caseC.showJudgeThinkingBudget)
        assertTrue(caseC.showJudgeSampling)
        assertEquals(false, caseC.showJudgeOutputStyle)
        assertEquals(false, caseC.showSafetySettings)
        assertNull(caseC.safetyScopeHint)

        val caseD = resolveSwarmSettingsVisibility(geminiLevels, gemmaLike)
        assertTrue(caseD.showSafetySettings)
        assertTrue(caseD.workerSupportsSafety)
        assertEquals(false, caseD.judgeSupportsSafety)
        assertTrue(caseD.safetyScopeHint.orEmpty().contains("Worker"))

        val caseE = resolveSwarmSettingsVisibility(gemmaLike, geminiLevels)
        assertTrue(caseE.showSafetySettings)
        assertEquals(false, caseE.workerSupportsSafety)
        assertTrue(caseE.judgeSupportsSafety)
        assertTrue(caseE.safetyScopeHint.orEmpty().contains("Judge"))
    }

    @Test
    fun visibleThinkingTiersNormalizationAndBudgetPresetsRespectModelCapabilities() {
        val levelsWithMinimal = SwarmModelDescriptor(
            id = "levels-minimal", displayName = "Levels with minimal",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536,
            thinkingLevels = listOf("minimal", "low", "medium", "high")
        )
        assertEquals(
            listOf(
                SwarmThinkingTier.AUTO, SwarmThinkingTier.MINIMAL, SwarmThinkingTier.LOW,
                SwarmThinkingTier.MEDIUM, SwarmThinkingTier.HIGH
            ),
            resolveVisibleThinkingTiers(levelsWithMinimal)
        )
        assertEquals(
            SwarmThinkingTier.HIGH,
            normalizeThinkingTierForModel(SwarmThinkingTier.XHIGH, levelsWithMinimal)
        )
        assertEquals(
            SwarmThinkingTier.MINIMAL,
            normalizeThinkingTierForModel(SwarmThinkingTier.MINIMAL, levelsWithMinimal)
        )

        val levelsWithoutMinimalOrXHigh = SwarmModelDescriptor(
            id = "levels-low-high", displayName = "Levels low high",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536, thinkingLevels = listOf("low", "high")
        )
        assertEquals(
            SwarmThinkingTier.HIGH,
            normalizeThinkingTierForModel(SwarmThinkingTier.XHIGH, levelsWithoutMinimalOrXHigh)
        )
        assertEquals(
            SwarmThinkingTier.LOW,
            normalizeThinkingTierForModel(SwarmThinkingTier.MINIMAL, levelsWithoutMinimalOrXHigh)
        )

        val noThinkingModel = SwarmModelDescriptor(
            id = "no-thinking", displayName = "No thinking",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 32_768, thinkingLevels = emptyList()
        )
        assertTrue(resolveVisibleThinkingTiers(noThinkingModel).isEmpty())
        assertEquals(
            SwarmThinkingTier.AUTO,
            normalizeThinkingTierForModel(SwarmThinkingTier.HIGH, noThinkingModel)
        )

        val budgetModel = SwarmModelDescriptor(
            id = "budget", displayName = "Budget",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536, thinkingLevels = emptyList(),
            thinkingBudgetMin = 0, thinkingBudgetMax = 24_576
        )
        val presets = resolveThinkingBudgetPresets(budgetModel)
        assertEquals("Auto" to null, presets.first())
        assertTrue(presets.map { it.second }.containsAll(listOf(0, 1_024, 4_096, 8_192, 24_576)))
        assertTrue(resolveThinkingBudgetPresets(noThinkingModel).isEmpty())
    }

}
