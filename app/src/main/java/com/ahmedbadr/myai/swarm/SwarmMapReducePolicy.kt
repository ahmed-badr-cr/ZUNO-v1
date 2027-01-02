package com.ahmedbadr.myai.swarm

import com.ahmedbadr.myai.gemini.estimateGeminiTextTokens

internal const val MAP_REDUCE_MAX_MOBILE_CONCURRENCY = 8
internal const val MAP_REDUCE_MAX_CHUNKS_HARD_CAP = 24
internal const val MAP_REDUCE_DEFAULT_OVERLAP_CHARS = 500
internal const val MAP_REDUCE_SAFE_CHUNK_TOKENS_HARD_CAP = 32_000
internal const val MAP_REDUCE_JUDGE_SAFE_INPUT_TOKENS = 28_000
internal const val MAP_REDUCE_DEFAULT_QUERY = "Analyze and summarize the attached documents thoroughly, highlighting key takeaways, critical details, and structure."

internal data class SwarmMapReduceChunk(
    val index: Int, val totalChunks: Int, val sourceLabel: String, val content: String, val estimatedTokens: Int
)
internal data class SwarmMapReducePlan(
    val chunks: List<SwarmMapReduceChunk>, val reduceFanIn: Int, val estimatedMapCalls: Int,
    val estimatedReduceCalls: Int, val estimatedTotalCalls: Int, val plannedConcurrency: Int,
    val wasBudgetTruncated: Boolean, val coveredChars: Int, val totalInputChars: Int,
    val anyExtractionTruncated: Boolean = false
)

internal fun computeMapReduceConcurrency(readyKeyCount: Int, taskCount: Int, manualCap: Int? = null): Int {
    if (taskCount <= 0) return 0
    val cap = (manualCap ?: MAP_REDUCE_MAX_MOBILE_CONCURRENCY).coerceIn(1, MAP_REDUCE_MAX_MOBILE_CONCURRENCY)
    return minOf(readyKeyCount.coerceAtLeast(1), taskCount, cap).coerceAtLeast(1)
}

internal fun computeMapReduceFanIn(preset: SwarmPreset): Int = if (preset == SwarmPreset.GOD_MODE) 3 else 4
internal fun computeTargetChunkTokens(preset: SwarmPreset): Int = when (preset) {
    SwarmPreset.GOD_MODE -> 10_000
    SwarmPreset.BALANCED -> 14_000
    SwarmPreset.TURBO -> 18_000
}

internal data class MapChunkTokenLimits(val targetTokens: Int, val hardCapTokens: Int)
internal fun computeEffectiveMapChunkTokenLimits(preset: SwarmPreset, workerTokensPerMinute: Int? = null): MapChunkTokenLimits {
    val baseTarget = computeTargetChunkTokens(preset)
    val baseHardCap = MAP_REDUCE_SAFE_CHUNK_TOKENS_HARD_CAP
    if (workerTokensPerMinute == null || workerTokensPerMinute <= 0) return MapChunkTokenLimits(baseTarget, baseHardCap)
    val tpmTargetCap = ((workerTokensPerMinute.toLong() * 55L) / 100L).toInt().coerceAtLeast(1_024)
    val tpmHardCap = ((workerTokensPerMinute.toLong() * 65L) / 100L).toInt().coerceAtLeast(1_536)
    val effectiveTarget = baseTarget.coerceAtMost(tpmTargetCap)
    val effectiveHardCap = baseHardCap.coerceAtMost(tpmHardCap).coerceAtLeast(effectiveTarget)
    return MapChunkTokenLimits(effectiveTarget, effectiveHardCap)
}

internal fun computeTreeReduceCallCount(mapChunkCount: Int, fanIn: Int): Int {
    val safeFanIn = fanIn.coerceAtLeast(2)
    var current = mapChunkCount.coerceAtLeast(0)
    if (current <= safeFanIn) return 0
    var total = 0
    while (current > safeFanIn) {
        val groups = (current + safeFanIn - 1) / safeFanIn
        total += groups
        current = groups
    }
    return total
}

internal fun computeMaxMapChunksForBudget(maxCallsPerRun: Int, fanIn: Int): Int {
    val budget = maxCallsPerRun.coerceAtLeast(3)
    var best = 1
    for (candidate in 1..MAP_REDUCE_MAX_CHUNKS_HARD_CAP) {
        if (candidate + computeTreeReduceCallCount(candidate, fanIn) + 1 <= budget) best = candidate
    }
    return best
}

internal fun groupForTreeReduce(items: List<String>, fanIn: Int): List<List<String>> {
    val safeFanIn = fanIn.coerceAtLeast(2)
    if (items.size <= safeFanIn) return if (items.isEmpty()) emptyList<List<String>>() else listOf(items)
    val groupCount = (items.size + safeFanIn - 1) / safeFanIn
    val baseSize = items.size / groupCount
    val extra = items.size % groupCount
    var offset = 0
    return List(groupCount) { index ->
        val size = baseSize + if (index < extra) 1 else 0
        items.subList(offset, offset + size).also { offset += size }
    }
}

internal data class MapReduceChunkingResult(val chunks: List<SwarmMapReduceChunk>, val wasBudgetTruncated: Boolean, val coveredRawChars: Int, val totalRawChars: Int)

private data class LabeledDocumentBlock(val label: String, val text: String, val headerLength: Int, val rawLength: Int)

private fun formatPackedChunkLabel(labels: List<String>): String {
    if (labels.isEmpty()) return "Document"
    val uniqueLabels = labels.distinct()
    if (uniqueLabels.size == 1) return uniqueLabels.first()
    val prefix = uniqueLabels.first().substringBefore(" · ", "")
    if (prefix.isNotEmpty() && uniqueLabels.all { it.startsWith("$prefix · ") }) {
        val firstSuffix = uniqueLabels.first().substringAfter("$prefix · ")
        val lastSuffix = uniqueLabels.last().substringAfter("$prefix · ")
        return if (uniqueLabels.size == 2) {
            "$prefix · $firstSuffix, $lastSuffix"
        } else {
            "$prefix · $firstSuffix … $lastSuffix (${uniqueLabels.size} parts)"
        }
    }
    return "${uniqueLabels.first()} +${uniqueLabels.size - 1} more"
}

private fun chooseChunkBoundary(text: String, start: Int, proposedEnd: Int): Int {
    if (proposedEnd >= text.length) return text.length
    val floor = start + ((proposedEnd - start) * 2 / 3)
    val paragraph = text.lastIndexOf("\n\n", proposedEnd)
    if (paragraph >= floor) return paragraph + 2
    val line = text.lastIndexOf('\n', proposedEnd)
    if (line >= floor) return line + 1
    val space = text.lastIndexOf(' ', proposedEnd)
    if (space >= floor) return space + 1
    return proposedEnd.coerceAtLeast(start + 1)
}

internal fun buildMapReduceChunksWithMetrics(
    documents: List<SwarmExtractedDocument>,
    targetChunkTokens: Int,
    maxChunks: Int,
    overlapChars: Int = MAP_REDUCE_DEFAULT_OVERLAP_CHARS,
    hardMaxChunkTokens: Int = MAP_REDUCE_SAFE_CHUNK_TOKENS_HARD_CAP
): MapReduceChunkingResult {
    val blocks = documents.flatMap { doc ->
        doc.sections.filter { it.text.isNotBlank() }.map { section ->
            val header = "=== ${doc.displayName} ·${section.label} ===\n"
            LabeledDocumentBlock("${doc.displayName} · ${section.label}", header + section.text, header.length, section.text.length)
        }
    }
    val totalRawChars = blocks.sumOf { it.rawLength }
    if (blocks.isEmpty() || maxChunks <= 0) return MapReduceChunkingResult(emptyList(), blocks.isNotEmpty(), 0, totalRawChars)
    val totalText = blocks.sumOf { it.text.length }
    val totalTokens = estimateGeminiTextTokens(blocks.joinToString("\n") { it.text })
    val safeTarget = targetChunkTokens.coerceAtLeast(1)
    val safeMax = maxChunks.coerceIn(1, MAP_REDUCE_MAX_CHUNKS_HARD_CAP)
    val scaled = if (totalTokens > safeTarget.toLong() * safeMax) {
        (((totalTokens.toLong() * 115L + 99L) / 100L + safeMax - 1) / safeMax)
            .coerceAtMost(hardMaxChunkTokens.toLong()).toInt()
    } else safeTarget
    val effectiveTokens = scaled.coerceIn(1, hardMaxChunkTokens.coerceAtLeast(1))
    val chunkCharLimit = (effectiveTokens.toLong() * 2L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt().coerceAtLeast(1)
    val chunks = mutableListOf<SwarmMapReduceChunk>()
    val currentChunkText = StringBuilder()
    val currentChunkLabels = mutableListOf<String>()
    var previousTail = ""
    var truncated = false
    var covered = 0
    var coveredRawChars = 0

    fun flushCurrentChunk() {
        if (currentChunkText.isEmpty()) return
        val text = currentChunkText.toString()
        chunks += SwarmMapReduceChunk(
            chunks.size + 1, 0, formatPackedChunkLabel(currentChunkLabels), text,
            estimateGeminiTextTokens(text)
        )
        currentChunkText.clear()
        currentChunkLabels.clear()
    }

    for (block in blocks) {
        if (block.text.length <= chunkCharLimit) {
            val separatorLen = if (currentChunkText.isEmpty()) 0 else 2
            if (currentChunkText.isNotEmpty() &&
                currentChunkText.length + separatorLen + block.text.length > chunkCharLimit
            ) {
                flushCurrentChunk()
            }
            if (chunks.size >= safeMax) {
                truncated = true
                break
            }
            if (currentChunkText.isNotEmpty()) currentChunkText.append("\n\n")
            currentChunkText.append(block.text)
            currentChunkLabels += block.label
            covered += block.text.length
            coveredRawChars += block.rawLength
        } else {
            if (currentChunkText.isNotEmpty() &&
                chunkCharLimit - currentChunkText.length - 2 < (chunkCharLimit / 4).coerceAtLeast(512)
            ) {
                flushCurrentChunk()
            }
            var offset = 0
            while (offset < block.text.length) {
                if (chunks.size >= safeMax) {
                    truncated = true
                    break
                }
                val sepLen = if (currentChunkText.isEmpty()) 0 else 2
                val overlapPrefix = if (offset > 0 && previousTail.isNotEmpty()) {
                    "[Context overlap]\n$previousTail\n[Current passage]\n"
                } else ""
                val availableForPart = chunkCharLimit - currentChunkText.length - sepLen - overlapPrefix.length
                if (availableForPart < (chunkCharLimit / 5).coerceAtLeast(256) && currentChunkText.isNotEmpty()) {
                    flushCurrentChunk()
                    continue
                }
                val effectiveRoom = (
                    chunkCharLimit - currentChunkText.length -
                        (if (currentChunkText.isEmpty()) 0 else 2) - overlapPrefix.length
                    ).coerceAtLeast(1)
                val proposed = (offset + effectiveRoom).coerceAtMost(block.text.length)
                val end = chooseChunkBoundary(block.text, offset, proposed)
                val part = block.text.substring(offset, end)
                if (currentChunkText.isNotEmpty()) currentChunkText.append("\n\n")
                currentChunkText.append(overlapPrefix).append(part)
                if (currentChunkLabels.lastOrNull() != block.label) currentChunkLabels += block.label
                covered += part.length
                val rawStart = maxOf(offset, block.headerLength)
                val rawEnd = maxOf(end, block.headerLength)
                if (rawEnd > rawStart) coveredRawChars += (rawEnd - rawStart)
                previousTail = part.takeLast(overlapChars.coerceAtLeast(0))
                if (end <= offset) break
                offset = end
                if (offset < block.text.length || currentChunkText.length >= (chunkCharLimit * 85) / 100) {
                    flushCurrentChunk()
                }
            }
            previousTail = ""
            if (truncated) break
        }
    }
    if (currentChunkText.isNotEmpty()) flushCurrentChunk()
    val indexed = chunks.mapIndexed { index, chunk -> chunk.copy(index = index + 1, totalChunks = chunks.size) }
    if (covered < totalText) truncated = true
    return MapReduceChunkingResult(indexed, truncated, coveredRawChars.coerceIn(0, totalRawChars), totalRawChars)
}

internal fun buildMapReduceChunks(
    documents: List<SwarmExtractedDocument>, targetChunkTokens: Int, maxChunks: Int,
    overlapChars: Int = MAP_REDUCE_DEFAULT_OVERLAP_CHARS,
    hardMaxChunkTokens: Int = MAP_REDUCE_SAFE_CHUNK_TOKENS_HARD_CAP
): Pair<List<SwarmMapReduceChunk>, Boolean> {
    val result = buildMapReduceChunksWithMetrics(documents, targetChunkTokens, maxChunks, overlapChars, hardMaxChunkTokens)
    return result.chunks to result.wasBudgetTruncated
}

internal fun planMapReduceExecution(
    documents: List<SwarmExtractedDocument>,
    preset: SwarmPreset,
    readyKeyCount: Int,
    maxCallsPerRun: Int,
    manualConcurrencyCap: Int? = null,
    workerTokensPerMinute: Int? = null
): SwarmMapReducePlan {
    val fanIn = computeMapReduceFanIn(preset)
    val anyExtractionTruncated = documents.any { it.wasTruncated }
    if (documents.isEmpty()) return SwarmMapReducePlan(emptyList(), fanIn, 0, 0, 0, 0, false, 0, 0, false)
    val maxChunks = computeMaxMapChunksForBudget(maxCallsPerRun, fanIn)
    val tokenLimits = computeEffectiveMapChunkTokenLimits(preset, workerTokensPerMinute)
    val chunking = buildMapReduceChunksWithMetrics(documents, tokenLimits.targetTokens, maxChunks, hardMaxChunkTokens = tokenLimits.hardCapTokens)
    val reduceCalls = computeTreeReduceCallCount(chunking.chunks.size, fanIn)
    val mapCalls = chunking.chunks.size
    val totalCalls = mapCalls + reduceCalls + if (chunking.chunks.isEmpty()) 0 else 1
    return SwarmMapReducePlan(
        chunking.chunks, fanIn, mapCalls, reduceCalls, totalCalls,
        computeMapReduceConcurrency(readyKeyCount, chunking.chunks.size, manualConcurrencyCap),
        chunking.wasBudgetTruncated, chunking.coveredRawChars, chunking.totalRawChars, anyExtractionTruncated
    )
}

internal fun buildMapChunkPrompt(userQuery: String, chunk: SwarmMapReduceChunk): String = """
You are the MAP worker in a source-grounded document analysis pipeline.
Analyze only the supplied passage. Do not use web search, outside knowledge, or invent missing facts.
Preserve the language of the source and the user's query; answer in that language.
Extract precise findings, key facts, definitions, dates, names, numbers, claims, evidence, contradictions, and uncertainties.
Cite the exact filenames, section headers, or page numbers shown in the === ... === source headers (for example, [MainActivity.kt] or [Page 3]). Keep citations as source labels and quote only short phrases when needed. Do not infer beyond the passage.
User request: ${userQuery.ifBlank { MAP_REDUCE_DEFAULT_QUERY }}
Passage ${chunk.index} of ${chunk.totalChunks} — ${chunk.sourceLabel}:
${chunk.content}
Return a compact, structured summary with traceable source details and explicit gaps.
""".trimIndent()

internal fun buildTreeReducePrompt(
    userQuery: String, reduceLevel: Int, groupIndex: Int, totalGroups: Int, childSummaries: List<Pair<String, String>>
): String = buildString {
    appendLine("You are an intermediate TREE REDUCE worker at level $reduceLevel (group $groupIndex of $totalGroups).")
    appendLine("Synthesize only the supplied child summaries. Do not use web search or add outside facts.")
    appendLine("Preserve the language of the source material and user request.")
    appendLine("User request: ${userQuery.ifBlank { MAP_REDUCE_DEFAULT_QUERY }}")
    appendLine("Combine overlapping findings, preserve distinct evidence and source labels, surface disagreements and uncertainty, and avoid losing specific details.")
    appendLine("Preserve exact filenames, class names, and page numbers as citations. Do NOT invent or cite internal batch labels like CHILD 1, Group 1, or Reduction 1.")
    childSummaries.forEach { item ->
        appendLine()
        appendLine("Source: ${item.first}")
        appendLine(item.second)
    }
    appendLine()
    append("Return a concise, structured synthesis suitable as input to the next reduce level.")
}

internal fun capMapReduceJudgeFindings(findings: List<Pair<String, String>>, safeInputTokens: Int = MAP_REDUCE_JUDGE_SAFE_INPUT_TOKENS, minSummaryCharsPerItem: Int = 64): List<Pair<String, String>> {
    if (findings.isEmpty()) return emptyList()
    val totalCharBudget = (safeInputTokens.coerceAtLeast(1_000).toLong() * 2L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val currentChars = findings.sumOf { it.first.length + it.second.length }
    if (currentChars <= totalCharBudget) return findings
    val safeMinSummary = minSummaryCharsPerItem.coerceAtLeast(16)
    val perItemBudget = totalCharBudget / findings.size.coerceAtLeast(1)
    return findings.map { (label, summary) ->
        val summaryBudget = (perItemBudget - label.length).coerceAtLeast(safeMinSummary)
        label to if (summary.length > summaryBudget) summary.take(summaryBudget) else summary
    }
}

internal fun buildMapReduceJudgePrompt(
    userQuery: String,
    documentSummaryLabel: String,
    reducedFindings: List<Pair<String, String>>,
    wasBudgetTruncated: Boolean,
    totalChunks: Int,
    completedChunks: Int,
    customStyleInstruction: String = "",
    anyExtractionTruncated: Boolean = false,
    contextBrief: String = ""
): String = buildString {
    appendLine("You are the final judge for a parallel document Map-Reduce analysis.")
    appendLine("Produce a rigorous, coherent answer grounded exclusively in the provided findings. No web search and no unsupported external claims.")
    appendLine("Preserve the language of the user's request and source documents.")
    appendLine("Document set: $documentSummaryLabel")
    appendLine("User request: ${userQuery.ifBlank { MAP_REDUCE_DEFAULT_QUERY }}")
    appendLine("Coverage: $completedChunks of $totalChunks map chunks completed.")
    if (wasBudgetTruncated) appendLine("IMPORTANT: The input was truncated by the call budget. Clearly disclose incomplete coverage and do not imply the entire document set was analyzed.")
    if (anyExtractionTruncated) appendLine("IMPORTANT: One or more attached documents were truncated during offline extraction (file, page, or character limit). Clearly disclose incomplete document coverage and do not imply the entire original document set was analyzed.")
    if (contextBrief.isNotBlank()) { appendLine(); appendLine("CONTEXT:"); appendLine(contextBrief.trim()) }
    capMapReduceJudgeFindings(reducedFindings).forEachIndexed { index, item ->
        appendLine()
        appendLine("Source: ${item.first}")
        appendLine(item.second)
    }
    appendLine()
    appendLine("Cite exact source filenames, class names, or page numbers (e.g., [PanicSensor.kt], [Page 2]). NEVER output internal pipeline tags such as [CHILD 1], [REDUCED FINDINGS 2], [Reduction 1], or [Group 1] in the final answer.")
    appendLine("Deliver an organized synthesis with an executive summary, major findings, supporting source references, contradictions or caveats, and actionable conclusions where requested.")
}
