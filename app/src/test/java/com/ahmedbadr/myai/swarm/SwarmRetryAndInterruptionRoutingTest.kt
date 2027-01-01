package com.ahmedbadr.myai.swarm

import com.ahmedbadr.myai.data.local.entity.MessageEntity
import com.ahmedbadr.myai.findInterruptedUserMessage
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class SwarmRetryAndInterruptionRoutingTest {

    @Test
    fun pendingRetryStoreRoundTripsAcrossRestartAndDeletesOnlyMatchingRecords() {
        val dir = Files.createTempDirectory("zuno-pending-retry-test").toFile()
        try {
            val record = retryRecord()
            SwarmPendingRetryStore(dir).save(record)

            val jsonFile = dir.resolve("retry_conv-1.json")
            assertTrue(jsonFile.isFile)
            val json = JSONObject(jsonFile.readText())
            assertEquals(
                setOf(
                    "conversationId", "userMessageId", "query", "recipe", "preset",
                    "customSquadId", "customSquadName", "backgroundRunServiceEnabled",
                    "requirePlanApproval", "requiresDocumentReattach", "documentSummaryLabel",
                    "stopReason", "savedAtMillis"
                ),
                json.keys().asSequence().toSet()
            )
            assertFalse(Regex("(?i)(api.?key|secret|credential|token)").containsMatchIn(jsonFile.readText()))

            val restored = SwarmPendingRetryStore(dir).load(record.conversationId)
            assertEquals(record, restored)

            val restartedStore = SwarmPendingRetryStore(dir)
            restartedStore.deleteIfMatchesMessage(record.conversationId, "wrong-message")
            assertEquals(record, restartedStore.load(record.conversationId))
            restartedStore.deleteIfMatchesMessage(record.conversationId, record.userMessageId)
            assertNull(restartedStore.load(record.conversationId))

            restartedStore.save(record)
            restartedStore.delete(record.conversationId)
            assertFalse(jsonFile.exists())

            restartedStore.save(record)
            restartedStore.save(record.copy(conversationId = "conv-2", userMessageId = "message-2"))
            restartedStore.clearAll()
            assertTrue(dir.listFiles().orEmpty().none { it.name.startsWith("retry_") })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun pendingRetryStoreReturnsNullForCorruptJsonAndUnknownEnums() {
        val dir = Files.createTempDirectory("zuno-pending-retry-corrupt").toFile()
        try {
            val store = SwarmPendingRetryStore(dir)
            dir.mkdirs()
            val file = dir.resolve("retry_conv-1.json")
            file.writeText("{broken")
            assertNull(store.load("conv-1"))

            file.writeText(
                """{"conversationId":"conv-1","userMessageId":"message-1","query":"q","recipe":"UNKNOWN_RECIPE","preset":"BALANCED","savedAtMillis":1}"""
            )
            assertNull(store.load("conv-1"))

            file.writeText(
                """{"conversationId":"conv-1","userMessageId":"message-1","query":"q","recipe":"DEEP_RESEARCH","preset":"BALANCED","stopReason":"UNKNOWN_STOP","savedAtMillis":1}"""
            )
            assertNull(store.load("conv-1"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun interruptedRetryRoutingPrefersMemoryThenMatchingPersistedSwarmOrReattach() {
        val normalRecord = retryRecord()
        val mapReduceRecord = normalRecord.copy(
            recipe = SwarmRecipe.MAP_REDUCE,
            requiresDocumentReattach = true
        )

        assertEquals(
            SwarmRetryRoutingPolicy.InterruptedRetryTarget.IN_MEMORY_SWARM,
            SwarmRetryRoutingPolicy.resolveInterruptedRetryTarget("conv-1", "message-1", true, null)
        )
        assertEquals(
            SwarmRetryRoutingPolicy.InterruptedRetryTarget.IN_MEMORY_SWARM,
            SwarmRetryRoutingPolicy.resolveInterruptedRetryTarget("conv-1", "message-1", true, mapReduceRecord)
        )
        assertEquals(
            SwarmRetryRoutingPolicy.InterruptedRetryTarget.PERSISTED_SWARM,
            SwarmRetryRoutingPolicy.resolveInterruptedRetryTarget("conv-1", "message-1", false, normalRecord)
        )
        assertEquals(
            SwarmRetryRoutingPolicy.InterruptedRetryTarget.PERSISTED_MAP_REDUCE_REATTACH,
            SwarmRetryRoutingPolicy.resolveInterruptedRetryTarget("conv-1", "message-1", false, mapReduceRecord)
        )
        assertEquals(
            SwarmRetryRoutingPolicy.InterruptedRetryTarget.NORMAL_CHAT,
            SwarmRetryRoutingPolicy.resolveInterruptedRetryTarget("conv-1", "message-1", false, null)
        )
        assertEquals(
            SwarmRetryRoutingPolicy.InterruptedRetryTarget.NORMAL_CHAT,
            SwarmRetryRoutingPolicy.resolveInterruptedRetryTarget("conv-1", "message-1", false, normalRecord.copy(conversationId = "other"))
        )
        assertEquals(
            SwarmRetryRoutingPolicy.InterruptedRetryTarget.NORMAL_CHAT,
            SwarmRetryRoutingPolicy.resolveInterruptedRetryTarget("conv-1", "message-1", false, normalRecord.copy(userMessageId = "other"))
        )
    }

    @Test
    fun backgroundBridgePropagatesUserStopAndTimeoutExactlyOnce() {
        val cases = listOf(
            { callback: (SwarmStopReason) -> Unit -> SwarmBackgroundRunBridge.requestStop() } to SwarmStopReason.USER_STOP,
            { callback: (SwarmStopReason) -> Unit -> SwarmBackgroundRunBridge.requestStop(SwarmStopReason.USER_STOP) } to SwarmStopReason.USER_STOP,
            { callback: (SwarmStopReason) -> Unit -> SwarmBackgroundRunBridge.requestStop(SwarmStopReason.BACKGROUND_TIMEOUT) } to SwarmStopReason.BACKGROUND_TIMEOUT
        )
        try {
            cases.forEachIndexed { index, (request, expected) ->
                SwarmBackgroundRunBridge.resetForTests()
                val received = mutableListOf<SwarmStopReason>()
                SwarmBackgroundRunBridge.onRunStarted(
                    "stop-run-$index",
                    SwarmExecutionState(runId = "stop-run-$index", phase = SwarmExecutionPhase.RESEARCHING)
                ) { reason -> received += reason }

                assertTrue(request { })
                assertFalse(request { })
                assertEquals(listOf(expected), received)
            }
        } finally {
            SwarmBackgroundRunBridge.resetForTests()
        }
    }

    @Test
    fun partialFindingsCopyAndMarkdownPreserveStopTimeoutAndJudgeFailureContext() {
        val userStopSubtitle = SwarmRetryRoutingPolicy.partialBannerSubtitle(SwarmStopReason.USER_STOP, false)
        val timeoutSubtitle = SwarmRetryRoutingPolicy.partialBannerSubtitle(SwarmStopReason.BACKGROUND_TIMEOUT, false)
        val judgeFailureSubtitle = SwarmRetryRoutingPolicy.partialBannerSubtitle(null, true)
        assertTrue(userStopSubtitle.contains("stopped early"))
        assertTrue(timeoutSubtitle.contains("time limit"))
        assertTrue(judgeFailureSubtitle.contains("synthesis failed"))
        assertEquals(3, setOf(userStopSubtitle, timeoutSubtitle, judgeFailureSubtitle).size)

        val userStopFooter = SwarmRetryRoutingPolicy.partialFooterNote(SwarmStopReason.USER_STOP, false)
        val timeoutFooter = SwarmRetryRoutingPolicy.partialFooterNote(SwarmStopReason.BACKGROUND_TIMEOUT, false)
        val judgeFailureFooter = SwarmRetryRoutingPolicy.partialFooterNote(null, true)
        assertTrue(userStopFooter.contains("Stopped early"))
        assertTrue(timeoutFooter.contains("time limit"))
        assertTrue(judgeFailureFooter.contains("synthesis failed"))
        assertEquals(3, setOf(userStopFooter, timeoutFooter, judgeFailureFooter).size)

        val judgeTextMarkdown = buildPartialFindingsMarkdown(
            query = "question",
            lanes = emptyList(),
            verifiedSources = emptyList(),
            streamingJudgeText = "Judge draft",
            footerNote = "_Custom judge footer_"
        )
        assertTrue(judgeTextMarkdown.contains("Judge draft"))
        assertTrue(judgeTextMarkdown.contains("_Custom judge footer_"))

        val worker = SwarmLaneTrace(
            laneId = "worker-1", waveIndex = 1, role = SwarmAgentRole.WEB_SEARCHER,
            title = "Completed research", modelId = "model", accountLabel = "Account",
            status = SwarmLaneStatus.COMPLETED, outputText = "Worker finding"
        )
        val planner = worker.copy(laneId = "planner", role = SwarmAgentRole.PLANNER, title = "Planner")
        val failed = worker.copy(laneId = "failed", status = SwarmLaneStatus.FAILED, outputText = "ignored")
        val source = SwarmNumberedSource(1, "Verified source", "https://example.com", "example.com")
        val workerMarkdown = buildPartialFindingsMarkdown(
            query = "question",
            lanes = listOf(planner, failed, worker),
            verifiedSources = listOf(source),
            footerNote = "_Custom worker footer_"
        )
        assertTrue(workerMarkdown.contains("Worker finding"))
        assertTrue(workerMarkdown.contains("Verified source"))
        assertTrue(workerMarkdown.contains("_Custom worker footer_"))
        assertFalse(workerMarkdown.contains("ignored"))

        val noFindings = buildPartialFindingsMarkdown(
            query = "question",
            lanes = listOf(planner, failed),
            verifiedSources = emptyList(),
            footerNote = "_Should not appear_"
        )
        assertTrue(noFindings.isBlank())
    }

    @Test
    fun interruptedMessageDetectionHandlesTrailingUserAndSavedPartialAssistant() {
        val user = MessageEntity(
            id = "user-1", conversationId = "conv-1", role = "user",
            content = "Question", createdAt = 1L
        )
        val trailingUser = findInterruptedUserMessage(listOf(user))
        assertEquals(user, trailingUser)

        val partialModel = MessageEntity(
            id = "partial-1", conversationId = "conv-1", role = "model",
            content = "Partial answer", createdAt = 2L, status = "partial"
        )
        assertEquals(user, findInterruptedUserMessage(listOf(user, partialModel)))
    }

    private fun retryRecord() = SwarmPendingRetryRecord(
        conversationId = "conv-1",
        userMessageId = "message-1",
        query = "Research the topic",
        recipe = SwarmRecipe.DEEP_RESEARCH,
        preset = SwarmPreset.GOD_MODE,
        customSquadId = "squad-1",
        customSquadName = "Research Squad",
        backgroundRunServiceEnabled = true,
        requirePlanApproval = true,
        requiresDocumentReattach = false,
        documentSummaryLabel = "2 attached documents",
        stopReason = SwarmStopReason.USER_STOP,
        savedAtMillis = 1_700_000_000_000L
    )
}
