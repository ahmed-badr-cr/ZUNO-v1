package com.ahmedbadr.myai.swarm

import com.ahmedbadr.myai.data.local.entity.ApiAccountEntity
import com.ahmedbadr.myai.gemini.ChatFeatureFlags
import com.ahmedbadr.myai.gemini.GeminiGenerateDetailedResult
import com.ahmedbadr.myai.gemini.GeminiStreamEvent
import com.ahmedbadr.myai.gemini.GeminiTurn
import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import com.ahmedbadr.myai.gemini.ModelGenerationSettings
import com.ahmedbadr.myai.gemini.ModelUsageSnapshot
import com.ahmedbadr.myai.gemini.PoolKeyValueStore
import com.ahmedbadr.myai.gemini.SmartApiPool
import com.ahmedbadr.myai.formatSwarmTraceDetailsMarkdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SwarmMapReduceTest {
    @Test
    fun classifyAndDecodeTextWithBomHandlesCodeDocsAndUtf16() {
        assertEquals(AgentDocumentKind.PDF, classifyAgentDocumentKind("brief.pdf", null))
        assertEquals(AgentDocumentKind.DOCX, classifyAgentDocumentKind("brief.docx", null))
        assertEquals(AgentDocumentKind.PPTX, classifyAgentDocumentKind("deck.pptx", null))
        assertEquals(AgentDocumentKind.ODT, classifyAgentDocumentKind("notes.odt", null))
        assertEquals(AgentDocumentKind.ZIP, classifyAgentDocumentKind("source.zip", null))
        assertEquals(AgentDocumentKind.CODE, classifyAgentDocumentKind("Main.kt", null))
        assertEquals(AgentDocumentKind.CODE, classifyAgentDocumentKind("worker.py", null))
        assertEquals(AgentDocumentKind.TEXT, classifyAgentDocumentKind("readme.md", null))
        assertEquals(null, classifyAgentDocumentKind("payload.exe", null))
        assertEquals(null, classifyAgentDocumentKind("clip.mp4", null))
        assertEquals("hello", decodeTextWithBomDetection(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "hello".toByteArray()))
        assertEquals("hello", decodeTextWithBomDetection(byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + "hello".toByteArray(Charsets.UTF_16LE)))
    }

    @Test
    fun officeAndZipExtractorsParseOfficeFilesAndRejectUnsafeOrBinaryEntries() {
        val docx = extractDocxDocument("docx", "brief.docx", zipBytes(
            "word/document.xml" to "<w:document><w:p><w:r><w:t>A &amp; B</w:t></w:r><w:tab/><w:r><w:t>C &lt; D</w:t></w:r></w:p><w:p><w:r><w:t>Second</w:t></w:r></w:p></w:document>"
        ))
        assertTrue(docx.sections.joinToString("\n") { it.text }.contains("A & B\tC < D"))
        assertTrue(docx.sections.joinToString("\n") { it.text }.contains("Second"))

        val pptx = extractPptxDocument("pptx", "deck.pptx", zipBytes(
            "ppt/slides/slide2.xml" to "<a:p><a:r><a:t>Slide 2</a:t></a:r></a:p>",
            "ppt/slides/slide1.xml" to "<a:p><a:r><a:t>Slide 1</a:t></a:r></a:p>"
        ))
        assertEquals(listOf("Slide 1", "Slide 2"), pptx.sections.map { it.text.trim() })

        val odt = extractOdtDocument("odt", "notes.odt", zipBytes(
            "content.xml" to "<office:document><text:p>Open Document Text</text:p></office:document>"
        ))
        assertTrue(odt.sections.joinToString(" ") { it.text }.contains("Open Document Text"))

        val archive = extractZipCodeArchive("zip", "src.zip", zipBytes(
            "src/Main.kt" to "fun main() = Unit",
            "README.md" to "# Project",
            "../escape.kt" to "unsafe",
            ".git/config" to "unsafe",
            "build/temp.kt" to "unsafe",
            "assets/blob.kt" to "binary\u0000payload"
        ))
        val names = archive.sections.map { it.label }
        assertTrue(names.contains("src/Main.kt"))
        assertTrue(names.contains("README.md"))
        assertFalse(names.any { it.contains("escape") || it.contains(".git") || it.contains("build/") || it.contains("blob") })
    }

    @Test
    fun mapReducePolicyBalancesGroupsScalesAndHonorsBudget() {
        assertEquals(8, computeMapReduceConcurrency(12, 10))
        assertEquals(3, computeMapReduceConcurrency(12, 10, manualCap = 3))
        assertEquals(0, computeTreeReduceCallCount(4, 4))
        assertEquals(2, computeTreeReduceCallCount(5, 4))
        assertEquals(3, computeTreeReduceCallCount(9, 4))
        assertEquals(listOf(3, 2), groupForTreeReduce(listOf("a", "b", "c", "d", "e"), 4).map { it.size })

        val source = "paragraph ".repeat(12_000)
        val document = document("large.txt", source)
        val (chunks, truncated) = buildMapReduceChunks(listOf(document), targetChunkTokens = 100, maxChunks = 3, overlapChars = 40, hardMaxChunkTokens = 200)
        assertTrue(chunks.size > 1)
        assertTrue(chunks[1].content.contains("[Context overlap]"))
        assertTrue(truncated)

        val preflight = estimatePreFlightSwarm(
            recipe = SwarmRecipe.MAP_REDUCE, readyKeyCount = 8, preset = SwarmPreset.BALANCED,
            manualConcurrencyCap = null, maxCallsPerRun = 12, attachedDocuments = listOf(document("tiny.txt", "small source"))
        )
        assertTrue(preflight.estimatedCalls >= 2)
        assertTrue(preflight.maxParallelLanes >= 1)
    }

    @Test
    fun buildMapReduceChunksPacksSmallSectionsAndZipFilesWithoutEarlyTruncation() {
        val smallSections = (1..20).map { index ->
            val name = "File$index.kt"
            SwarmDocumentSection(name, ("// $name\nval packedValue$index = $index // small source section\n").repeat(12))
        }
        val smallDocument = SwarmExtractedDocument(
            id = "source.zip", displayName = "source.zip", kind = AgentDocumentKind.ZIP,
            sizeBytes = smallSections.sumOf { it.text.length }.toLong(),
            sections = smallSections, totalChars = smallSections.sumOf { it.text.length },
            estimatedTokens = (smallSections.sumOf { it.text.length } / 4).coerceAtLeast(1)
        )
        val (smallChunks, smallTruncated) = buildMapReduceChunks(
            listOf(smallDocument), targetChunkTokens = 14_000, maxChunks = 8
        )
        assertFalse(smallTruncated)
        assertEquals(1, smallChunks.size)
        assertTrue(smallChunks.single().content.contains("File1.kt"))
        assertTrue(smallChunks.single().content.contains("File20.kt"))
        assertTrue(smallChunks.single().sourceLabel.contains("20 parts"))

        val mediumSections = (1..24).map { index ->
            val name = "Medium$index.kt"
            SwarmDocumentSection(name, ("// $name: medium section content and supporting details. ").repeat(60))
        }
        val mediumDocument = SwarmExtractedDocument(
            id = "medium.zip", displayName = "medium.zip", kind = AgentDocumentKind.ZIP,
            sizeBytes = mediumSections.sumOf { it.text.length }.toLong(),
            sections = mediumSections, totalChars = mediumSections.sumOf { it.text.length },
            estimatedTokens = (mediumSections.sumOf { it.text.length } / 4).coerceAtLeast(1)
        )
        val (mediumChunks, mediumTruncated) = buildMapReduceChunks(
            listOf(mediumDocument), targetChunkTokens = 6_000, maxChunks = 8
        )
        assertFalse(mediumTruncated)
        assertTrue(mediumChunks.size in 2..8)
        val packedMediumContent = mediumChunks.joinToString("\n") { it.content }
        (1..24).forEach { index ->
            assertTrue(packedMediumContent.contains("Medium$index.kt"))
        }
    }

    @Test
    fun buildMapReduceChunksPacksSmallFilesBehindLargeFileTailsWithoutWastingChunks() {
        val sections = listOf(
            SwarmDocumentSection("A.kt", "// A.kt small source file\n".repeat(16)),
            SwarmDocumentSection("MainActivity.kt", "// MainActivity.kt large source line\n".repeat(340)),
            SwarmDocumentSection("PanicSensor.kt", "// PanicSensor.kt small source file\n".repeat(16)),
            SwarmDocumentSection("RichEditor.kt", "// RichEditor.kt large source line\n".repeat(370)),
            SwarmDocumentSection("SecurityCrypto.kt", "// SecurityCrypto.kt trailing source file\n".repeat(16)),
            SwarmDocumentSection("StorageRepository.kt", "// StorageRepository.kt trailing source file\n".repeat(16))
        )
        val document = SwarmExtractedDocument(
            id = "repo.zip", displayName = "repo.zip", kind = AgentDocumentKind.ZIP,
            sizeBytes = sections.sumOf { it.text.length }.toLong(),
            sections = sections, totalChars = sections.sumOf { it.text.length },
            estimatedTokens = (sections.sumOf { it.text.length } / 4).coerceAtLeast(1)
        )

        val (chunks, truncated) = buildMapReduceChunks(
            listOf(document), targetChunkTokens = 4_000, maxChunks = 5,
            overlapChars = 40, hardMaxChunkTokens = 4_000
        )

        assertFalse(truncated)
        assertTrue("Expected packed file tails to use at most four chunks, got ${chunks.size}", chunks.size <= 4)
        val packedContent = chunks.joinToString("\n") { it.content }
        assertTrue(packedContent.contains("SecurityCrypto.kt"))
        assertTrue(packedContent.contains("StorageRepository.kt"))

        val judgePrompt = buildMapReduceJudgePrompt(
            userQuery = "Review the repository", documentSummaryLabel = "repo.zip",
            reducedFindings = listOf("repo.zip" to "Source finding"),
            wasBudgetTruncated = false, totalChunks = chunks.size, completedChunks = chunks.size
        )
        assertTrue(judgePrompt.contains("NEVER output internal pipeline tags"))
        assertTrue(judgePrompt.contains("[CHILD 1]"))
        assertTrue(judgePrompt.contains("[REDUCED FINDINGS 2]"))
    }

    @Test
    fun swarmEngineRunsParallelMapTreeReduceAndFinalJudgeWithoutWebTools() = runBlocking {
        val gateway = MapReduceGateway()
        val storeDir = java.io.File(System.getProperty("java.io.tmpdir"), "swarm-map-reduce-${System.nanoTime()}")
        val store = SwarmBlackBoxStore(storeDir)
        try {
            val doc = document("research.txt", "Evidence and findings. ".repeat(15_000))
            val config = SwarmConfig(
                recipe = SwarmRecipe.MAP_REDUCE, preset = SwarmPreset.BALANCED,
                workerModelOverrideId = "gemini-3.5-flash-lite", judgeModelOverrideId = "gemini-3.8-flash",
                maxCallsPerRun = 12
            )
            val request = SwarmRunRequest(
                runId = "map-run", conversationId = "map-conv", query = "Summarize evidence",
                config = config, accounts = testAccounts(8), preferredAccountId = null,
                activeChatModelId = "gemini-3.8-flash",
                availableModels = listOf(
                    ModelCapabilityRegistry.require("gemini-3.5-flash-lite").toSwarmModelDescriptor(),
                    ModelCapabilityRegistry.require("gemini-3.8-flash").toSwarmModelDescriptor()
                ),
                attachedDocuments = listOf(doc)
            )
            val outcome = withTimeout(10_000L) {
                ZunoSwarmEngine(
                    pool = SmartApiPool(MapReduceTestPoolStore()), gateway = gateway, blackBoxStore = store,
                    clock = { 1_700_000_000_000L }, staggerDelayMillis = 0L,
                    networkRetryDelayMillis = 0L, leaseWaitRetryDelayMillis = 0L,
                    ioDispatcher = Dispatchers.Default
                ).execute(request)
            }
            assertTrue(outcome.finalText.isNotBlank())
            assertTrue(outcome.trace.lanes.count { it.role == SwarmAgentRole.MAPPER } >= 5)
            assertTrue(outcome.trace.lanes.any { it.role == SwarmAgentRole.MAPPER && it.waveIndex == 1 })
            assertTrue(outcome.trace.lanes.any { it.role == SwarmAgentRole.REDUCER && it.waveIndex >= 2 })
            assertTrue(outcome.trace.lanes.any { it.role == SwarmAgentRole.JUDGE })
            assertEquals(SwarmRecipe.MAP_REDUCE, outcome.trace.recipe)
            assertEquals("research.txt", outcome.trace.documentSummaryLabel)
            assertTrue(gateway.calls.all { !it.flags.googleSearchEnabled && !it.flags.urlContextEnabled })
            assertTrue(gateway.streamFlags.all { !it.googleSearchEnabled && !it.urlContextEnabled })
            assertEquals("research.txt", store.loadTracesForConversation("map-conv").single().documentSummaryLabel)
            val markdown = formatSwarmTraceDetailsMarkdown(outcome.trace)
            assertTrue(markdown.contains("Map-Reduce"))
            assertTrue(markdown.contains("MAPPER"))
            assertTrue(markdown.contains("REDUCER"))
        } finally {
            storeDir.deleteRecursively()
        }
    }

    @Test
    fun boundedCountingInputStreamEnforcesByteCapAndTracksBytesRead() {
        val accepted = BoundedCountingInputStream(ByteArrayInputStream(ByteArray(12)), maxBytes = 16L)
        while (accepted.read() >= 0) Unit
        assertEquals(12L, accepted.bytesRead)

        val rejected = BoundedCountingInputStream(ByteArrayInputStream(ByteArray(16)), maxBytes = 8L)
        assertThrows(IllegalArgumentException::class.java) {
            while (rejected.read() >= 0) Unit
        }
        assertTrue(rejected.bytesRead > 8L)
    }

    @Test
    fun zipSeparatesScannedFromExtractedOfficeAllowsOver120EntriesAndPlainTextRejectsBinary() {
        val archiveEntries = (1..135).map { ".git/obj_$it" to "meta" } + listOf(
            "src/A.kt" to "class A",
            "src/B.kt" to "class B",
            "src/C.kt" to "class C"
        )
        val archive = extractZipCodeArchive("z1", "repo.zip", zipBytes(*archiveEntries.toTypedArray()))
        assertEquals(3, archive.sections.size)
        assertFalse(archive.wasTruncated)

        val officeEntries = (1..135).map { "ppt/media/img_$it.png" to "img" } + listOf(
            "ppt/slides/slide1.xml" to "<p:sld><a:t>Executive Summary Slide</a:t></p:sld>"
        )
        val presentation = extractPptxDocument("p1", "deck.pptx", zipBytes(*officeEntries.toTypedArray()))
        assertTrue(presentation.sections.single().text.contains("Executive Summary Slide"))

        assertThrows(IllegalArgumentException::class.java) {
            extractPlainTextDocument("b1", "fake.txt", AgentDocumentKind.TEXT, byteArrayOf(0x41, 0x00, 0x42, 0x43))
        }
    }

    @Test
    fun mapReducePolicyTracksExactCoveredCharsClampsLowTpmWorkersAndReusesPrecomputedPlan() {
        val sections = (1..8).map { index ->
            SwarmDocumentSection("Section $index", ("Raw passage $index with details and overlap context. ").repeat(2_000))
        }
        val source = sections.sumOf { it.text.length }
        val large = SwarmExtractedDocument(
            id = "large", displayName = "large.txt", kind = AgentDocumentKind.TEXT,
            sizeBytes = source.toLong(), sections = sections, totalChars = source,
            estimatedTokens = source / 4, wasTruncated = true
        )
        val plan = planMapReduceExecution(
            documents = listOf(large), preset = SwarmPreset.BALANCED, readyKeyCount = 4, maxCallsPerRun = 12
        )
        assertTrue(plan.anyExtractionTruncated)
        assertTrue(plan.coveredChars > 0 && plan.coveredChars <= plan.totalInputChars)

        val low = computeEffectiveMapChunkTokenLimits(SwarmPreset.TURBO, workerTokensPerMinute = 16_000)
        assertTrue(low.targetTokens < computeTargetChunkTokens(SwarmPreset.TURBO))
        assertTrue(low.targetTokens <= 8_800)
        assertTrue(low.hardCapTokens <= 10_400)
        val high = computeEffectiveMapChunkTokenLimits(SwarmPreset.TURBO, workerTokensPerMinute = 250_000)
        assertEquals(computeTargetChunkTokens(SwarmPreset.TURBO), high.targetTokens)
        assertEquals(MAP_REDUCE_SAFE_CHUNK_TOKENS_HARD_CAP, high.hardCapTokens)

        val precomputed = plan.copy()
        val estimate = estimatePreFlightSwarm(
            recipe = SwarmRecipe.MAP_REDUCE, readyKeyCount = 4, preset = SwarmPreset.BALANCED,
            manualConcurrencyCap = null, maxCallsPerRun = 12, attachedDocuments = emptyList(),
            precomputedMapReducePlan = precomputed
        )
        assertEquals(precomputed.estimatedTotalCalls.coerceAtLeast(2), estimate.estimatedCalls)
        assertEquals(precomputed.plannedConcurrency.coerceAtLeast(1), estimate.maxParallelLanes)
        assertEquals(precomputed.chunks.size.coerceAtLeast(1), estimate.plannedAngles)
    }

    @Test
    fun capMapReduceJudgeFindingsProtectsMinimumSummaryAndJudgePromptAvoidsDuplicateStyle() {
        val findings = listOf(
            "L".repeat(150) to "A".repeat(40_000),
            "Second source" to "B".repeat(40_000)
        )
        val capped = capMapReduceJudgeFindings(findings, safeInputTokens = 30_000)
        assertTrue(capped.all { it.second.length >= 64 })
        assertTrue(capped.sumOf { it.first.length + it.second.length } <= 60_000)

        val prompt = buildMapReduceJudgePrompt(
            userQuery = "Summarize risks", documentSummaryLabel = "spec.pdf",
            reducedFindings = listOf("Chunk 1" to "Finding"), wasBudgetTruncated = false,
            totalChunks = 1, completedChunks = 1, customStyleInstruction = "SHOULD_NOT_BE_INLINED",
            anyExtractionTruncated = true, contextBrief = "Prior chat note"
        )
        assertFalse(prompt.contains("SHOULD_NOT_BE_INLINED"))
        assertTrue(prompt.contains("truncated during offline extraction"))
        assertTrue(prompt.contains("CONTEXT:"))
        assertTrue(prompt.contains("Prior chat note"))
    }

    @Test
    fun mapReducePreservesFailedReduceGroupChildrenDisclosesExtractionTruncationAndGatesChatContext() = runBlocking {
        val sections = (1..6).map { index ->
            SwarmDocumentSection("Section $index", ("Evidence section $index. ").repeat(700))
        }
        val rawChars = sections.sumOf { it.text.length }
        val large = SwarmExtractedDocument(
            id = "large", displayName = "large.txt", kind = AgentDocumentKind.TEXT,
            sizeBytes = rawChars.toLong(), sections = sections, totalChars = rawChars,
            estimatedTokens = rawChars / 4, wasTruncated = true
        )
        val gateway = MapReduceGateway()
        gateway.generateBehavior = { call ->
            when {
                call.prompt.contains("Passage 1 of") -> GeminiGenerateDetailedResult("MAP_FINDING_CHUNK_1", finishReason = "STOP", totalTokens = 10)
                call.prompt.contains("Passage 2 of") -> GeminiGenerateDetailedResult("MAP_FINDING_CHUNK_2", finishReason = "STOP", totalTokens = 10)
                call.prompt.contains("Passage 3 of") -> GeminiGenerateDetailedResult("MAP_FINDING_CHUNK_3", finishReason = "STOP", totalTokens = 10)
                call.prompt.contains("Passage 4 of") -> GeminiGenerateDetailedResult("MAP_FINDING_CHUNK_4", finishReason = "STOP", totalTokens = 10)
                call.prompt.contains("Passage 5 of") -> GeminiGenerateDetailedResult("MAP_FINDING_CHUNK_5", finishReason = "STOP", totalTokens = 10)
                call.prompt.contains("Passage 6 of") -> GeminiGenerateDetailedResult("MAP_FINDING_CHUNK_6", finishReason = "STOP", totalTokens = 10)
                call.prompt.startsWith("You are an intermediate TREE REDUCE worker at level 1 (group 1 of") ->
                    throw IllegalStateException("Simulated group 1 reduce failure")
                call.prompt.startsWith("You are an intermediate TREE REDUCE worker") ->
                    GeminiGenerateDetailedResult("REDUCED_OTHER_GROUP_OK", finishReason = "STOP", totalTokens = 10)
                else -> GeminiGenerateDetailedResult("MAP_FINDING_OTHER", finishReason = "STOP", totalTokens = 10)
            }
        }
        val storeDir = java.io.File(System.getProperty("java.io.tmpdir"), "swarm-map-reduce-failure-${System.nanoTime()}")
        try {
            val request = SwarmRunRequest(
                runId = "map-failure", conversationId = "map-failure-conv", query = "Review compliance",
                config = SwarmConfig(
                    recipe = SwarmRecipe.MAP_REDUCE, preset = SwarmPreset.GOD_MODE,
                    workerModelOverrideId = "gemini-3.5-flash-lite", judgeModelOverrideId = "gemini-3.8-flash",
                    maxCallsPerRun = 9, judgeStyleMode = SwarmJudgeStyleMode.CUSTOM_AGENT,
                    customJudgeInstruction = "STRICT_BULLETS_STYLE", includeRecentChatContext = true
                ),
                accounts = testAccounts(8), preferredAccountId = null, activeChatModelId = "gemini-3.8-flash",
                availableModels = listOf(
                    ModelCapabilityRegistry.require("gemini-3.5-flash-lite").toSwarmModelDescriptor(),
                    ModelCapabilityRegistry.require("gemini-3.8-flash").toSwarmModelDescriptor()
                ),
                attachedDocuments = listOf(large),
                recentChatTurns = listOf("user" to "Focus on compliance deadlines")
            )
            val outcome = ZunoSwarmEngine(
                pool = SmartApiPool(MapReduceTestPoolStore()), gateway = gateway,
                blackBoxStore = SwarmBlackBoxStore(storeDir), clock = { 1_700_000_000_000L },
                staggerDelayMillis = 0L, networkRetryDelayMillis = 0L, leaseWaitRetryDelayMillis = 0L,
                ioDispatcher = Dispatchers.Default
            ).execute(request)
            assertTrue("Expected partial synthesis after one reduce group fails", outcome.partialSynthesis)
            val judgePrompt = gateway.streamPrompts.single()
            assertTrue("Judge prompt should preserve failed-group child MAP_FINDING_CHUNK_1", judgePrompt.contains("MAP_FINDING_CHUNK_1"))
            assertTrue("Judge prompt should include the successfully reduced sibling group", judgePrompt.contains("REDUCED_OTHER_GROUP_OK"))
            assertTrue("Judge prompt should disclose offline extraction truncation", judgePrompt.contains("truncated during offline extraction"))
            assertTrue("Judge prompt should include the recent-chat context section", judgePrompt.contains("CONTEXT:"))
            assertTrue("Judge prompt should include the supplied recent-chat turn", judgePrompt.contains("Focus on compliance deadlines"))
            assertFalse("Custom judge instruction should not leak into the judge prompt body", judgePrompt.contains("STRICT_BULLETS_STYLE"))
            assertTrue("Custom judge instruction should be wired through the judge system instruction", gateway.streamSettings.single().systemInstruction.contains("STRICT_BULLETS_STYLE"))
        } finally {
            storeDir.deleteRecursively()
        }

        val gateway2 = MapReduceGateway()
        val small = document("small.txt", "One compact source passage.")
        val request2 = SwarmRunRequest(
            runId = "map-no-context", conversationId = "map-no-context-conv", query = "Summarize",
            config = SwarmConfig(
                recipe = SwarmRecipe.MAP_REDUCE, preset = SwarmPreset.BALANCED,
                workerModelOverrideId = "gemini-3.5-flash-lite", judgeModelOverrideId = "gemini-3.8-flash",
                maxCallsPerRun = 12, includeRecentChatContext = false
            ),
            accounts = testAccounts(4), preferredAccountId = null, activeChatModelId = "gemini-3.8-flash",
            availableModels = listOf(
                ModelCapabilityRegistry.require("gemini-3.5-flash-lite").toSwarmModelDescriptor(),
                ModelCapabilityRegistry.require("gemini-3.8-flash").toSwarmModelDescriptor()
            ),
            attachedDocuments = listOf(small),
            recentChatTurns = listOf("user" to "SECRET_EXCLUDED_CONTEXT")
        )
        val storeDir2 = java.io.File(System.getProperty("java.io.tmpdir"), "swarm-map-reduce-no-context-${System.nanoTime()}")
        try {
            ZunoSwarmEngine(
                pool = SmartApiPool(MapReduceTestPoolStore()), gateway = gateway2,
                blackBoxStore = SwarmBlackBoxStore(storeDir2), clock = { 1_700_000_000_000L },
                staggerDelayMillis = 0L, networkRetryDelayMillis = 0L, leaseWaitRetryDelayMillis = 0L,
                ioDispatcher = Dispatchers.Default
            ).execute(request2)
            assertFalse(gateway2.streamPrompts.single().contains("SECRET_EXCLUDED_CONTEXT"))
        } finally {
            storeDir2.deleteRecursively()
        }
    }

    private fun document(name: String, text: String) = SwarmExtractedDocument(
        id = name, displayName = name, kind = AgentDocumentKind.TEXT, sizeBytes = text.length.toLong(),
        sections = listOf(SwarmDocumentSection("Text", text)), totalChars = text.length,
        estimatedTokens = (text.length / 4).coerceAtLeast(1)
    )

    private fun zipBytes(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, value) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(value.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private fun testAccounts(count: Int) = (1..count).map { index ->
        ApiAccountEntity("account-$index", "Account $index", "Project $index", "alias-$index",
            index == 1, 1_700_000_000_000L, 1_700_000_000_000L)
    }
}

private class MapReduceTestPoolStore : PoolKeyValueStore {
    private val booleans = mutableMapOf<String, Boolean>()
    private val strings = mutableMapOf<String, String>()
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = booleans[key] ?: defaultValue
    override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
    override fun getString(key: String): String? = strings[key]
    override fun putString(key: String, value: String) { strings[key] = value }
    override fun putStringSync(key: String, value: String): Boolean { strings[key] = value; return true }
    override fun allKeys(): Set<String> = strings.keys.toSet()
    override fun removeKeys(keys: Set<String>) { keys.forEach(strings::remove) }
}

private class MapReduceGateway : SwarmRuntimeGateway {
    val calls = CopyOnWriteArrayList<MapReduceCall>()
    val streamFlags = CopyOnWriteArrayList<ChatFeatureFlags>()
    val streamPrompts = CopyOnWriteArrayList<String>()
    val streamSettings = CopyOnWriteArrayList<ModelGenerationSettings>()
    @Volatile var generateBehavior: ((MapReduceCall) -> GeminiGenerateDetailedResult?) = { null }
    override suspend fun readApiKey(accountId: String): ByteArray {
        val n = accountId.substringAfterLast("-").toInt()
        return ByteArray(32) { if (it == 0) n.toByte() else (it + 1).toByte() }
    }
    override fun usageSnapshots(accountIds: List<String>, modelId: String): Map<String, ModelUsageSnapshot> =
        accountIds.associateWith { ModelUsageSnapshot(0, 0, 0L, 0L, false) }
    override fun recordRequest(accountId: String, modelId: String) = Unit
    override fun recordTokenUsage(accountId: String, modelId: String, totalTokens: Int) = Unit
    override suspend fun generateDetailed(
        modelId: String, apiKey: ByteArray, turns: List<GeminiTurn>, settings: ModelGenerationSettings,
        onRequestAccepted: (() -> Unit)?, onTokenUsage: ((Int) -> Unit)?,
        featureFlags: ChatFeatureFlags, responseMimeType: String?
    ): GeminiGenerateDetailedResult {
        val call = MapReduceCall(featureFlags, turns.single().text)
        calls += call
        val custom = generateBehavior(call)
        if (custom != null) {
            onRequestAccepted?.invoke()
            onTokenUsage?.invoke(custom.totalTokens ?: 10)
            return custom
        }
        onRequestAccepted?.invoke()
        onTokenUsage?.invoke(10)
        return GeminiGenerateDetailedResult("Structured finding from passage", finishReason = "STOP", totalTokens = 10)
    }
    override fun stream(
        modelId: String, apiKey: ByteArray, turns: List<GeminiTurn>, settings: ModelGenerationSettings,
        onRequestAccepted: (() -> Unit)?, featureFlags: ChatFeatureFlags
    ): Flow<GeminiStreamEvent> {
        streamFlags += featureFlags
        streamPrompts += turns.single().text
        streamSettings += settings
        return flow {
            onRequestAccepted?.invoke()
            emit(GeminiStreamEvent(text = "Final Map-Reduce answer"))
        }
    }
}
private data class MapReduceCall(val flags: ChatFeatureFlags, val prompt: String)
