package com.ahmedbadr.myai.swarm

import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import com.ahmedbadr.myai.gemini.PoolAccountCandidateMetrics
import com.ahmedbadr.myai.gemini.PoolReservePolicy
import com.ahmedbadr.myai.gemini.selectFairShareAccount
import com.ahmedbadr.myai.gemini.isAccountLocallyDailyExhausted
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

internal class SwarmPolicyAndFairShareTest {

    private fun candidate(
        id: String,
        blocked: Boolean = false,
        leased: Boolean = false,
        rpd: Int = 0,
        rpm: Int = 0,
        tpm: Long = 0,
        dailyLimit: Int? = 100,
        rpmLimit: Int? = 10,
        tpmLimit: Int? = 100_000,
        lastLeased: Long = 0
    ) = PoolAccountCandidateMetrics(
        accountId = id,
        isBlocked = blocked,
        isLeasedInFlight = leased,
        requestsToday = rpd,
        requestsLastMinute = rpm,
        tokensLastMinute = tpm,
        dailyLimit = dailyLimit,
        rpmLimit = rpmLimit,
        tpmLimit = tpmLimit,
        lastLeasedAt = lastLeased
    )

    @Test
    fun fairShareRanksByMinuteSaturationThenRpdThenMinuteHeatThenLruAndExcludesBlockedOrInFlight() {
        val result = selectFairShareAccount(
            listOf(
                candidate("blocked", blocked = true, rpd = 0),
                candidate("leased", leased = true, rpd = 0),
                candidate("rpm-hot", rpd = 0, rpm = 10),
                candidate("tpm-hot", rpd = 1, tpm = 100_000),
                candidate("cool-higher-rpd", rpd = 3, rpm = 1, tpm = 1_000),
                candidate("daily-best", rpd = 2, rpm = 2, tpm = 2_000)
            )
        )
        assertEquals("daily-best", result.selectedAccountId)
        assertEquals(4, result.eligiblePrimaryCount)

        val minuteTie = selectFairShareAccount(
            listOf(
                candidate("more-minute-requests", rpd = 4, rpm = 4, tpm = 10),
                candidate("less-minute-requests", rpd = 4, rpm = 2, tpm = 90)
            )
        )
        assertEquals("less-minute-requests", minuteTie.selectedAccountId)

        val tokenTie = selectFairShareAccount(
            listOf(
                candidate("more-tokens", rpd = 4, rpm = 2, tpm = 90),
                candidate("less-tokens", rpd = 4, rpm = 2, tpm = 10)
            )
        )
        assertEquals("less-tokens", tokenTie.selectedAccountId)

        val lruTie = selectFairShareAccount(
            listOf(
                candidate("recent", rpd = 4, rpm = 2, tpm = 10, lastLeased = 200),
                candidate("rested", rpd = 4, rpm = 2, tpm = 10, lastLeased = 100)
            )
        )
        assertEquals("rested", lruTie.selectedAccountId)
    }

    @Test
    fun fairShareSoftReservePrefersPrimaryThenFallsBackWhileStrictBlocksReserve() {
        val primary = candidate("primary", rpd = 5, dailyLimit = 20)
        val reserve = candidate("reserve", rpd = 18, dailyLimit = 20)
        val preferred = selectFairShareAccount(listOf(reserve, primary), reserveFraction = 0.15)
        assertEquals("primary", preferred.selectedAccountId)
        assertFalse(preferred.usedReserveTier)
        assertEquals(1, preferred.eligiblePrimaryCount)
        assertEquals(1, preferred.eligibleReserveCount)

        val soft = selectFairShareAccount(listOf(reserve), PoolReservePolicy.SOFT, 0.15)
        assertEquals("reserve", soft.selectedAccountId)
        assertTrue(soft.usedReserveTier)
        val strict = selectFairShareAccount(listOf(reserve), PoolReservePolicy.STRICT, 0.15)
        assertNull(strict.selectedAccountId)
        assertFalse(strict.usedReserveTier)
    }

    @Test
    fun adaptiveConcurrencyAndAutoAngleCountScaleGracefullyFromOneKeyToThirtyKeys() {
        assertEquals(1, computeAdaptiveConcurrency(1, 5))
        assertTrue(computeAutoAngleCount(1, SwarmPreset.TURBO, 12) in 2..3)
        assertEquals(3, computeAdaptiveConcurrency(3, 8))
        assertEquals(6, computeAdaptiveConcurrency(30, 10))
        assertEquals(5, computeAutoAngleCount(30, SwarmPreset.BALANCED, 12))
        assertEquals(6, computeAutoAngleCount(30, SwarmPreset.GOD_MODE, 12))
        assertEquals(2, computeAutoAngleCount(30, SwarmPreset.GOD_MODE, 4))
        assertEquals(0, computeAdaptiveConcurrency(5, 0))
    }

    private val models = listOf(
        SwarmModelDescriptor(
            id = "gemini-2.5-flash-lite", displayName = "2.5 Flash-Lite",
            tokensPerMinute = 250_000, requestsPerDay = 20, requestsPerMinute = 10,
            maxOutputTokens = 8_192, thinkingLevels = emptyList<String>(),
            thinkingBudgetMin = 0, thinkingBudgetMax = 24_576, supportsGoogleSearch = true
        ),
        SwarmModelDescriptor(
            id = "gemini-3.5-flash-lite", displayName = "3.5 Flash-Lite",
            tokensPerMinute = 250_000, requestsPerDay = 500, requestsPerMinute = 15,
            maxOutputTokens = 65_536, thinkingLevels = listOf("minimal", "low", "medium", "high")
        ),
        SwarmModelDescriptor(
            id = "gemini-3.8-flash", displayName = "3.8 Flash",
            tokensPerMinute = 250_000, requestsPerDay = 20, requestsPerMinute = 5,
            maxOutputTokens = 65_536, thinkingLevels = listOf("low", "medium", "high")
        ),
        SwarmModelDescriptor(
            id = "gemini-helium", displayName = "Helium",
            tokensPerMinute = 250_000, requestsPerDay = 20, requestsPerMinute = 5,
            maxOutputTokens = 65_536, thinkingLevels = listOf("minimal", "low", "medium", "high", "xhigh")
        ),
        SwarmModelDescriptor(
            id = "gemma-4-31b-it", displayName = "Gemma 4",
            tokensPerMinute = 16_000, requestsPerDay = 14_400, requestsPerMinute = 30,
            maxOutputTokens = 32_768, thinkingLevels = emptyList<String>(), supportsSafetySettings = false
        )
    )

    @Test
    fun resolveSwarmModelsRoutesBothWorkersToWorkhorseAndHandlesThinkingModes() {
        val auto = resolveSwarmModels(SwarmConfig(), models, "fallback")
        assertEquals("gemini-3.5-flash-lite", auto.searchWorkerModelId)
        assertEquals("gemini-3.5-flash-lite", auto.nonSearchWorkerModelId)
        assertEquals(null, auto.searchCapabilityWarning)
        assertEquals("gemini-3.8-flash", auto.judgeModelId)

        assertEquals(
            "gemini-3.5-flash-lite",
            resolveSwarmModels(SwarmConfig(preset = SwarmPreset.TURBO), models, "fallback").judgeModelId
        )
        assertEquals(
            "gemini-helium",
            resolveSwarmModels(SwarmConfig(preset = SwarmPreset.GOD_MODE), models, "fallback").judgeModelId
        )
        val gemmaOverride = resolveSwarmModels(
            SwarmConfig(workerModelOverrideId = "gemma-4-31b-it"), models, "fallback"
        )
        assertEquals("gemma-4-31b-it", gemmaOverride.searchWorkerModelId)
        assertEquals("gemma-4-31b-it", gemmaOverride.nonSearchWorkerModelId)
        assertEquals(null, gemmaOverride.searchCapabilityWarning)

        val gen3 = resolveSwarmThinking(models[2], SwarmThinkingTier.HIGH, SwarmPreset.BALANCED, false)
        assertEquals("high", gen3.thinkingLevel)
        val gen4 = resolveSwarmThinking(models[3], SwarmThinkingTier.XHIGH, SwarmPreset.GOD_MODE, true)
        assertEquals("xhigh", gen4.thinkingLevel)
        val legacy = resolveSwarmThinking(models[0], SwarmThinkingTier.MEDIUM, SwarmPreset.BALANCED, false)
        assertEquals(2_048, legacy.thinkingBudget)
        val gemma = resolveSwarmThinking(models[4], SwarmThinkingTier.HIGH, SwarmPreset.GOD_MODE, false)
        assertNull(gemma.thinkingLevel)
        assertNull(gemma.thinkingBudget)
    }

    @Test
    fun jsonMimeTypeGateBlocksGemmaAndWebTools() {
        assertFalse(shouldUseJsonResponseMimeType("gemma-4-31b-it", false, false))
        assertFalse(shouldUseJsonResponseMimeType("gemini-3.5-flash-lite", true, false))
        assertFalse(shouldUseJsonResponseMimeType("gemini-3.5-flash-lite", false, true))
        assertTrue(shouldUseJsonResponseMimeType("gemini-3.5-flash-lite", false, false))
    }

    @Test
    fun plannerParserHandlesCleanFencedProseWithBracesAndMalformedJsonFallback() {
        val clean = parsePlannerSubTasks(
            """{"angles":[{"title":"Facts","prompt":"Find core facts"},{"title":"Risks","prompt":"Assess risks"}]}""",
            "ZUNO swarm", 4
        )
        assertEquals(2, clean.size)
        assertEquals("angle_1", clean.first().id)

        val fenced = parsePlannerSubTasks(
            "مقدمة فيها {not json} ثم التفاصيل\n```json\n{\"angles\":[{\"title\":\"Sources\",\"prompt\":\"Collect evidence\"}]}\n```",
            "ZUNO swarm", 3
        )
        assertEquals(1, fenced.size)
        assertEquals("Sources", fenced.first().title)

        val malformed = parsePlannerSubTasks("not json { broken", "A deterministic query", 3)
        assertEquals(3, malformed.size)
        assertTrue(malformed.all { it.prompt.contains("A deterministic query") })
    }

    @Test
    fun gapAnalysisParserTriggersSmartFastExitWhenNoGapsOrEmptyQuestions() {
        val noGaps = parseGapAnalysis("""{"needsFollowUp":false,"summaryOfGaps":"Complete"}""")
        assertTrue(noGaps.shouldSkipFollowUpWave)
        val empty = parseGapAnalysis("""{"needsFollowUp":true,"summaryOfGaps":"None","followUpQuestions":[]}""")
        assertTrue(empty.shouldSkipFollowUpWave)
        val valid = parseGapAnalysis(
            """{"needsFollowUp":true,"summaryOfGaps":"Need evidence","followUpQuestions":[{"title":"Verify","prompt":"Verify claim"}]}"""
        )
        assertFalse(valid.shouldSkipFollowUpWave)
        assertEquals(1, valid.followUpQuestions.size)
    }

    @Test
    fun sourceDeduplicatorCollapsesNormalizedUrlsVertexRedirectsAndHandlesArabicUrls() {
        val sources = deduplicateAndNumberSources(
            listOf(
                SwarmGroundingSource("Article", "https://example.com/path/?utm_source=search"),
                SwarmGroundingSource("Article duplicate", "https://EXAMPLE.com/path"),
                SwarmGroundingSource("Same story", "https://vertexaisearch.cloud.google.com/grounding-api-redirect/one", "example.com"),
                SwarmGroundingSource("Same story", "https://vertexaisearch.cloud.google.com/grounding-api-redirect/two", "example.com"),
                SwarmGroundingSource("مصدر عربي", "https://مثال.إختبار/مسار فيه فراغ")
            )
        )
        assertEquals(3, sources.size)
        assertEquals(listOf(1, 2, 3), sources.map { it.index })
        assertTrue(sources[2].url.startsWith("https://"))
        assertEquals("[1] Article — https://example.com/path", formatVerifiedSourcesForJudge(sources.take(1)))
        assertEquals("example.com", extractDomain("https://www.example.com/path"))
    }

    @Test
    fun blackBoxTraceCapTrimsVerboseOutputsWithinBudgetWhilePreservingMetadataAndSources() {
        val source = SwarmNumberedSource(1, "Verified", "https://example.com", "example.com")
        val lanes = listOf(
            SwarmLaneTrace("a", 1, SwarmAgentRole.WEB_SEARCHER, "A", "m1", "Account A",
                SwarmLaneStatus.COMPLETED, "A".repeat(1_000), durationMillis = 12, totalTokens = 34, sourcesCount = 1),
            SwarmLaneTrace("b", 1, SwarmAgentRole.CRITIC, "B", "m2", "Account B",
                SwarmLaneStatus.FAILED, "B".repeat(1_000), errorNote = "failure", durationMillis = 56, totalTokens = 78)
        )
        val trace = SwarmRunTrace(
            "run", "conversation", recipe = SwarmRecipe.DEEP_RESEARCH, preset = SwarmPreset.BALANCED,
            query = "query", startedAtMillis = 10, completedAtMillis = 20,
            totalCalls = 3, totalTokens = 112, lanes = lanes, verifiedSources = listOf(source)
        )
        val capped = capSwarmRunTraceForStorage(trace, 500)
        assertTrue(capped.lanes.sumOf { it.outputText.length } <= 500)
        assertEquals(lanes.map { it.laneId }, capped.lanes.map { it.laneId })
        assertEquals(lanes.map { it.status }, capped.lanes.map { it.status })
        assertEquals(lanes.map { it.durationMillis }, capped.lanes.map { it.durationMillis })
        assertEquals(lanes.map { it.totalTokens }, capped.lanes.map { it.totalTokens })
        assertEquals(listOf(source), capped.verifiedSources)
        val tiny = capSwarmRunTraceForStorage(trace, 17)
        assertTrue(tiny.lanes.sumOf { it.outputText.length } <= 17)
    }
    @Test
    fun bestOfNTournamentSizingPreservesJudgeBudgetAcrossKeysPresetsAndSmallBudgets() {
        assertEquals(2, computeTournamentContestantCount(1, SwarmPreset.TURBO, 12))
        assertEquals(3, computeTournamentContestantCount(1, SwarmPreset.BALANCED, 12))
        assertEquals(3, computeTournamentContestantCount(1, SwarmPreset.GOD_MODE, 12))
        assertEquals(3, computeTournamentContestantCount(8, SwarmPreset.TURBO, 12))
        assertEquals(3, computeTournamentContestantCount(8, SwarmPreset.BALANCED, 12))
        assertEquals(4, computeTournamentContestantCount(8, SwarmPreset.GOD_MODE, 12))

        listOf(SwarmPreset.TURBO, SwarmPreset.BALANCED, SwarmPreset.GOD_MODE).forEach { preset ->
            val contestants = computeTournamentContestantCount(8, preset, 3)
            assertEquals(2, contestants)
            assertTrue(contestants + 1 <= 3)
        }
        assertEquals(3, computeTournamentContestantCount(8, SwarmPreset.GOD_MODE, 4))
    }

    @Test
    fun bestOfNPreflightEstimatesContestantsCallsAndParallelismForEightKeys() {
        val turbo = estimatePreFlightSwarm(SwarmRecipe.BEST_OF_N, 8, SwarmPreset.TURBO, null, 12)
        val balanced = estimatePreFlightSwarm(SwarmRecipe.BEST_OF_N, 8, SwarmPreset.BALANCED, null, 12)
        val godMode = estimatePreFlightSwarm(SwarmRecipe.BEST_OF_N, 8, SwarmPreset.GOD_MODE, null, 12)

        assertEquals(3, turbo.plannedAngles)
        assertEquals(4, turbo.estimatedCalls)
        assertEquals(3, turbo.maxParallelLanes)
        assertEquals(3, balanced.plannedAngles)
        assertEquals(4, balanced.estimatedCalls)
        assertEquals(3, balanced.maxParallelLanes)
        assertEquals(4, godMode.plannedAngles)
        assertEquals(5, godMode.estimatedCalls)
        assertEquals(4, godMode.maxParallelLanes)
    }

    @Test
    fun tournamentContestantProfilesUseDistinctGraduatedTemperaturesAndRespectCount() {
        val profiles = tournamentContestantProfiles(4)
        assertEquals(listOf(0.20, 0.45, 0.65, 0.80), profiles.map { it.temperature })
        assertEquals(4, profiles.map { it.label }.distinct().size)
        assertEquals(2, tournamentContestantProfiles(2).size)
        assertEquals(4, tournamentContestantProfiles(9).size)
    }


    @Test
    fun customSquadPreflightEstimatesParallelAndLeadCriticWavesAndHonorsCaps() {
        val parallel = CustomSquad(
            id = "parallel", name = "Parallel", pattern = CustomSquadPattern.PARALLEL_SPECIALISTS,
            members = (1..3).map { CustomSquadMember("p-$it", "Specialist $it", "Review") }
        )
        val parallelEstimate = estimatePreFlightSwarm(
            SwarmRecipe.CUSTOM_SQUAD, 12, SwarmPreset.BALANCED, null, 12, parallel
        )
        assertEquals(3, parallelEstimate.plannedAngles)
        assertEquals(3, parallelEstimate.maxParallelLanes)
        assertEquals(4, parallelEstimate.estimatedCalls)

        val leadAndCritics = parallel.copy(
            id = "lead-critics", pattern = CustomSquadPattern.LEAD_AND_CRITICS,
            members = (1..4).map { CustomSquadMember("l-$it", "Member $it", "Review") }
        )
        val leadEstimate = estimatePreFlightSwarm(
            SwarmRecipe.CUSTOM_SQUAD, 12, SwarmPreset.BALANCED, null, 12, leadAndCritics
        )
        assertEquals(4, leadEstimate.plannedAngles)
        assertEquals(3, leadEstimate.maxParallelLanes)
        assertEquals(5, leadEstimate.estimatedCalls)

        val capped = estimatePreFlightSwarm(
            SwarmRecipe.CUSTOM_SQUAD, 12, SwarmPreset.BALANCED, 2, 3, leadAndCritics
        )
        assertEquals(2, capped.maxParallelLanes)
        assertEquals(3, capped.estimatedCalls)
        assertEquals(
            estimatePreFlightSwarm(SwarmRecipe.CUSTOM_SQUAD, 12, SwarmPreset.BALANCED, null, 12, null),
            estimatePreFlightSwarm(
                SwarmRecipe.CUSTOM_SQUAD, 12, SwarmPreset.BALANCED, null, 12, builtInCustomSquads().first()
            )
        )
    }

    @Test
    fun specialistRoleUsesBalancedSquadTemperatureAndOutputBudget() {
        assertEquals(SQUAD_TEMP_BALANCED, workerTemperatureForRole(SwarmAgentRole.SPECIALIST), 0.0)
        assertEquals(1_800, workerMaxOutputTokensForRole(SwarmAgentRole.SPECIALIST, 8_192))
    }


    @Test
    fun autoThinkingKeepsPlannerAndGapDetectorLowWhileHonoringExplicitOverrides() {
        val levelModel = SwarmModelDescriptor(
            id = "level-model", displayName = "Level model", tokensPerMinute = 1,
            requestsPerDay = 1, requestsPerMinute = 1, maxOutputTokens = 65_536,
            thinkingLevels = listOf("low", "medium", "high")
        )
        val budgetModel = SwarmModelDescriptor(
            id = "budget-model", displayName = "Budget model", tokensPerMinute = 1,
            requestsPerDay = 1, requestsPerMinute = 1, maxOutputTokens = 8_192,
            thinkingLevels = emptyList<String>(), thinkingBudgetMin = 0, thinkingBudgetMax = 24_576
        )
        listOf(SwarmAgentRole.PLANNER, SwarmAgentRole.GAP_DETECTOR).forEach { role ->
            assertEquals("low", resolveSwarmThinking(levelModel, SwarmThinkingTier.AUTO, SwarmPreset.GOD_MODE, false, role).thinkingLevel)
            assertEquals(0, resolveSwarmThinking(budgetModel, SwarmThinkingTier.AUTO, SwarmPreset.GOD_MODE, false, role).thinkingBudget)
        }
        assertEquals("medium", resolveSwarmThinking(levelModel, SwarmThinkingTier.AUTO, SwarmPreset.GOD_MODE, false, SwarmAgentRole.WEB_SEARCHER).thinkingLevel)
        assertEquals(2_048, resolveSwarmThinking(budgetModel, SwarmThinkingTier.AUTO, SwarmPreset.GOD_MODE, false, SwarmAgentRole.WEB_SEARCHER).thinkingBudget)
        assertEquals("high", resolveSwarmThinking(levelModel, SwarmThinkingTier.HIGH, SwarmPreset.GOD_MODE, false, SwarmAgentRole.PLANNER).thinkingLevel)
    }

    @Test
    fun outputBudgetReservesThinkingHeadroomAndKeepsThinkingStrictlyBelowOutputCap() {
        val budgetModel = SwarmModelDescriptor(
            id = "budget", displayName = "Budget", tokensPerMinute = 1, requestsPerDay = 1,
            requestsPerMinute = 1, maxOutputTokens = 8_192, thinkingLevels = emptyList<String>(),
            thinkingBudgetMin = 0, thinkingBudgetMax = 24_576
        )
        val webBudget = resolveSwarmOutputBudget(
            SwarmAgentRole.WEB_SEARCHER, 8_192, ResolvedSwarmThinking(thinkingBudget = 6_144)
        )
        assertTrue(webBudget.maxOutputTokens > requireNotNull(webBudget.thinkingBudget))
        assertTrue(webBudget.maxOutputTokens <= 8_192)
        val tightBudget = resolveSwarmOutputBudget(
            SwarmAgentRole.PLANNER, 2_048, ResolvedSwarmThinking(thinkingBudget = 6_144)
        )
        assertTrue(requireNotNull(tightBudget.thinkingBudget) < tightBudget.maxOutputTokens)
        assertTrue(tightBudget.maxOutputTokens <= 2_048)
        val levelBudget = resolveSwarmOutputBudget(
            SwarmAgentRole.JUDGE, 65_536, ResolvedSwarmThinking(thinkingLevel = "xhigh")
        )
        assertTrue(levelBudget.maxOutputTokens > 4_096)
        assertNull(levelBudget.thinkingBudget)
        assertEquals(8_192, budgetModel.maxOutputTokens)
    }

    @Test
    fun outputLengthTiersDepthOverridesAndRemainingPlanBudgetAreClamped() {
        assertEquals(listOf(2_048, 4_096, 8_192, 16_384), listOf(
            SwarmOutputLengthTier.COMPACT, SwarmOutputLengthTier.STANDARD,
            SwarmOutputLengthTier.LONG, SwarmOutputLengthTier.MAX
        ).map { workerMaxOutputTokensForRole(SwarmAgentRole.JUDGE, 16_384, it) })
        assertEquals(listOf(900, 1_600, 3_200, 16_384), listOf(
            SwarmOutputLengthTier.COMPACT, SwarmOutputLengthTier.STANDARD,
            SwarmOutputLengthTier.LONG, SwarmOutputLengthTier.MAX
        ).map { workerMaxOutputTokensForRole(SwarmAgentRole.WEB_SEARCHER, 16_384, it) })
        assertEquals(1_000, workerMaxOutputTokensForRole(SwarmAgentRole.JUDGE, 1_000, SwarmOutputLengthTier.MAX))
        assertEquals(4, computeAutoAngleCount(8, SwarmPreset.GOD_MODE, 6, overrideCount = 5))
        assertEquals(4, computeTournamentContestantCount(8, SwarmPreset.GOD_MODE, 6, overrideCount = 4))
        assertEquals(4, computeRemainingPlanAngleBudget(maxCallsPerRun = 6, reservedCallsSoFar = 1))
        assertTrue(computeRemainingPlanAngleBudget(3, 99) in 1..3)
        assertTrue(computeRemainingPlanAngleBudget(30, 0) in 1..6)
    }

    @Test
    fun jsonExtractionSkipsBracketedProseAndPlannerUsesReachableFallbackPrompt() {
        val block = requireNotNull(extractJsonBlock("Note [1]: {\"angles\":[{\"title\":\"Scope\",\"prompt\":\"Analyze scope\"}]}"))
        assertTrue(block.startsWith("{\"angles\":"))
        val tasks = parsePlannerSubTasks("{\"angles\":[{\"title\":\"Architecture\"}]}", "distributed locks", 3)
        assertEquals(1, tasks.size)
        assertEquals("Architecture", tasks.single().title)
        assertTrue(tasks.single().prompt.contains("Architecture"))
        assertTrue(tasks.single().prompt.contains("distributed locks"))
        assertTrue(tasks.single().prompt.isNotBlank())
    }

    @Test
    fun preferencesStoreRoundTripsNewConfigFieldsAndLoadsLegacyDefaults() {
        val backing = mutableMapOf<String, String>()
        val store = object : SwarmKeyValueStore {
            override fun getString(key: String): String? = backing[key]
            override fun putString(key: String, value: String) { backing[key] = value }
        }
        val preferences = SwarmPreferencesStore(store)
        val config = SwarmConfig(
            workerOutputLengthTier = SwarmOutputLengthTier.LONG,
            judgeOutputLengthTier = SwarmOutputLengthTier.MAX,
            deepResearchAngleCountOverride = 5,
            deepResearchVerificationEnabled = false,
            bestOfNContestantCountOverride = 4,
            includeRecentChatContext = false
        )
        preferences.saveConfig(config)
        val restored = preferences.loadConfig()
        assertEquals(config.workerOutputLengthTier, restored.workerOutputLengthTier)
        assertEquals(config.judgeOutputLengthTier, restored.judgeOutputLengthTier)
        assertEquals(config.deepResearchAngleCountOverride, restored.deepResearchAngleCountOverride)
        assertEquals(config.deepResearchVerificationEnabled, restored.deepResearchVerificationEnabled)
        assertEquals(config.bestOfNContestantCountOverride, restored.bestOfNContestantCountOverride)
        assertEquals(config.includeRecentChatContext, restored.includeRecentChatContext)

        backing["swarm_config"] = "{}"
        val legacy = preferences.loadConfig()
        assertEquals(SwarmOutputLengthTier.AUTO, legacy.workerOutputLengthTier)
        assertEquals(SwarmOutputLengthTier.AUTO, legacy.judgeOutputLengthTier)
        assertNull(legacy.deepResearchAngleCountOverride)
        assertTrue(legacy.deepResearchVerificationEnabled)
        assertNull(legacy.bestOfNContestantCountOverride)
        assertTrue(legacy.includeRecentChatContext)
    }


    @Test
    fun fairShareSeparatesLocallyDailyExhaustedTierBelowChatReserveAndSupportsZeroReserve() {
        assertTrue(isAccountLocallyDailyExhausted(20, 20))
        assertFalse(isAccountLocallyDailyExhausted(19, 20))
        assertFalse(isAccountLocallyDailyExhausted(0, null))

        val reserveAcc = candidate("reserveAcc", rpd = 18, dailyLimit = 20)
        val exhaustedAcc = candidate("exhaustedAcc", rpd = 20, dailyLimit = 20)
        val soft = selectFairShareAccount(
            listOf(exhaustedAcc, reserveAcc), PoolReservePolicy.SOFT, reserveFraction = 0.15
        )
        assertEquals("reserveAcc", soft.selectedAccountId)
        assertTrue(soft.usedReserveTier)
        assertFalse(soft.usedLocallyExhaustedTier)
        assertEquals(0, soft.eligiblePrimaryCount)
        assertEquals(1, soft.eligibleReserveCount)
        assertEquals(1, soft.eligibleLocallyExhaustedCount)

        val exhaustedOnly = selectFairShareAccount(
            listOf(exhaustedAcc), PoolReservePolicy.SOFT, reserveFraction = 0.15
        )
        assertEquals("exhaustedAcc", exhaustedOnly.selectedAccountId)
        assertTrue(exhaustedOnly.usedReserveTier)
        assertTrue(exhaustedOnly.usedLocallyExhaustedTier)
        assertEquals(1, exhaustedOnly.eligibleLocallyExhaustedCount)

        val strict = selectFairShareAccount(
            listOf(exhaustedAcc, reserveAcc), PoolReservePolicy.STRICT, reserveFraction = 0.15
        )
        assertNull(strict.selectedAccountId)

        val zeroReserve = selectFairShareAccount(
            listOf(exhaustedAcc, reserveAcc), PoolReservePolicy.STRICT, reserveFraction = 0.0
        )
        assertEquals("reserveAcc", zeroReserve.selectedAccountId)
        assertFalse(zeroReserve.usedReserveTier)
        assertEquals(1, zeroReserve.eligiblePrimaryCount)
        assertEquals(1, zeroReserve.eligibleLocallyExhaustedCount)
    }

    @Test
    fun preflightReadinessSurfacesExplicitJudgeBlockingReasonWithoutSilentFallback() {
        val blockedJudge = SwarmPreflightReadiness(
            workerReadyKeysCount = 3, judgeReadyKeysCount = 0,
            judgeModelId = "gemini-3.8-flash", judgeDisplayName = "Gemini 3.8 Flash"
        )
        assertFalse(blockedJudge.isLaunchable)
        assertTrue(blockedJudge.blockingReason.orEmpty().contains("Gemini 3.8 Flash"))
        assertTrue(blockedJudge.blockingReason.orEmpty().contains("Judge"))

        val blockedWorker = SwarmPreflightReadiness(
            workerReadyKeysCount = 0, judgeReadyKeysCount = 2,
            judgeModelId = "gemini-3.8-flash", judgeDisplayName = "Gemini 3.8 Flash"
        )
        assertFalse(blockedWorker.isLaunchable)
        assertNotNull(blockedWorker.blockingReason)

        val ready = SwarmPreflightReadiness(
            workerReadyKeysCount = 2, judgeReadyKeysCount = 1,
            judgeModelId = "gemini-3.8-flash", judgeDisplayName = "Gemini 3.8 Flash"
        )
        assertTrue(ready.isLaunchable)
        assertNull(ready.blockingReason)
    }

    @Test
    fun progressiveLeaseWaitBackoffAndHedgeBudgetGuardProtectPendingPrimaryWorkers() {
        assertEquals(0L, computeLeaseWaitDelayMillis(0L, 1))
        assertEquals(200L, computeLeaseWaitDelayMillis(200L, 1))
        assertEquals(400L, computeLeaseWaitDelayMillis(200L, 2))
        assertEquals(600L, computeLeaseWaitDelayMillis(200L, 5))
        assertEquals(800L, computeLeaseWaitDelayMillis(200L, 10))
        assertEquals(1_000L, computeLeaseWaitDelayMillis(500L, 10))

        val reservedCalls = AtomicInteger(3)
        assertFalse(tryReserveHedgeCallSlot(reservedCalls, 6, 3))
        assertEquals(3, reservedCalls.get())
        assertTrue(tryReserveHedgeCallSlot(reservedCalls, 6, 2))
        assertEquals(4, reservedCalls.get())
        assertFalse(tryReserveHedgeCallSlot(reservedCalls, 6, 2))
        assertEquals(4, reservedCalls.get())
    }


    @Test
    fun resolveSwarmThinkingSupportsMinimalBudgetOverrideSamplingMappingAndManualCap8() {
        val registeredModels = ModelCapabilityRegistry.chatModels
        val mappedModels = registeredModels.map { it.toSwarmModelDescriptor() }
        assertEquals(registeredModels.map { it.supportsSampling }, mappedModels.map { it.supportsSampling })
        assertTrue(mappedModels.any { it.supportsSampling })
        assertTrue(mappedModels.any { !it.supportsSampling })

        val minimalModel = SwarmModelDescriptor(
            id = "minimal-model", displayName = "Minimal model",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536,
            thinkingLevels = listOf("minimal", "low", "medium", "high")
        )
        assertEquals(
            "minimal",
            resolveSwarmThinking(minimalModel, SwarmThinkingTier.MINIMAL, SwarmPreset.BALANCED, false).thinkingLevel
        )

        val noMinimalModel = SwarmModelDescriptor(
            id = "no-minimal-model", displayName = "No minimal model",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536, thinkingLevels = listOf("low", "medium", "high")
        )
        assertEquals(
            "low",
            resolveSwarmThinking(noMinimalModel, SwarmThinkingTier.MINIMAL, SwarmPreset.BALANCED, false).thinkingLevel
        )

        val budgetModel = SwarmModelDescriptor(
            id = "budget-override-model", displayName = "Budget override model",
            tokensPerMinute = 1, requestsPerDay = 1, requestsPerMinute = 1,
            maxOutputTokens = 65_536, thinkingLevels = emptyList(),
            thinkingBudgetMin = 0, thinkingBudgetMax = 24_576
        )
        assertEquals(
            4_096,
            resolveSwarmThinking(
                budgetModel, SwarmThinkingTier.AUTO, SwarmPreset.BALANCED, false,
                thinkingBudgetOverride = 4_096
            ).thinkingBudget
        )
        assertEquals(
            24_576,
            resolveSwarmThinking(
                budgetModel, SwarmThinkingTier.AUTO, SwarmPreset.BALANCED, false,
                thinkingBudgetOverride = 99_999
            ).thinkingBudget
        )

        assertEquals(8, computeAdaptiveConcurrency(readyKeyCount = 8, taskCount = 8, manualCap = 8))
        assertEquals(
            DEFAULT_MOBILE_MAX_CONCURRENCY,
            computeAdaptiveConcurrency(readyKeyCount = 10, taskCount = 10, manualCap = null)
        )
    }

    @Test
    fun preferencesStoreRoundTripsStage7OverridesConcurrency8AndJudgeInstructionCap() {
        val backing = mutableMapOf<String, String>()
        val keyValueStore = object : SwarmKeyValueStore {
            override fun getString(key: String): String? = backing[key]
            override fun putString(key: String, value: String) {
                backing[key] = value
            }
        }
        val preferences = SwarmPreferencesStore(keyValueStore)
        val config = SwarmConfig(
            workerThinkingTier = SwarmThinkingTier.MINIMAL,
            workerThinkingBudgetOverride = 4_096,
            judgeThinkingBudgetOverride = 8_192,
            workerTemperatureOverride = 0.75,
            judgeTemperatureOverride = 0.2,
            manualConcurrencyCap = 8,
            maxCallsPerRun = 30,
            customJudgeInstruction = "a".repeat(SWARM_MAX_CUSTOM_JUDGE_INSTRUCTION_CHARS + 250)
        )

        preferences.saveConfig(config)
        val restored = preferences.loadConfig()
        assertEquals(8, restored.manualConcurrencyCap)
        assertEquals(30, restored.maxCallsPerRun)
        assertEquals(SwarmThinkingTier.MINIMAL, restored.workerThinkingTier)
        assertEquals(4_096, restored.workerThinkingBudgetOverride)
        assertEquals(8_192, restored.judgeThinkingBudgetOverride)
        assertEquals(0.75, restored.workerTemperatureOverride!!, 0.0)
        assertEquals(0.2, restored.judgeTemperatureOverride!!, 0.0)
        assertEquals(SWARM_MAX_CUSTOM_JUDGE_INSTRUCTION_CHARS, restored.customJudgeInstruction.length)

        backing["swarm_config"] = "{}"
        val legacy = preferences.loadConfig()
        assertNull(legacy.workerThinkingBudgetOverride)
        assertNull(legacy.judgeThinkingBudgetOverride)
        assertNull(legacy.workerTemperatureOverride)
        assertNull(legacy.judgeTemperatureOverride)
    }

}
