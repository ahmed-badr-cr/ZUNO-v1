package com.ahmedbadr.myai.swarm

import android.content.Context
import org.json.JSONObject
import java.io.File

internal data class SwarmPendingRetryRecord(
    val conversationId: String,
    val userMessageId: String,
    val query: String,
    val recipe: SwarmRecipe,
    val preset: SwarmPreset,
    val customSquadId: String? = null,
    val customSquadName: String? = null,
    val backgroundRunServiceEnabled: Boolean = false,
    val requirePlanApproval: Boolean = false,
    val requiresDocumentReattach: Boolean = false,
    val documentSummaryLabel: String? = null,
    val stopReason: SwarmStopReason? = null,
    val savedAtMillis: Long
)

internal class SwarmPendingRetryStore internal constructor(
    private val retriesDir: File,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    constructor(context: Context) : this(
        File(context.applicationContext.filesDir, "swarm-pending-retries")
    )

    private val lock = Any()

    private fun sanitizeId(raw: String): String =
        raw.filter {
            it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '-'
        }.take(80).ifBlank { "unknown" }

    private fun retryFile(conversationId: String): File =
        File(retriesDir, "retry_${sanitizeId(conversationId)}.json")

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun encode(record: SwarmPendingRetryRecord): String = JSONObject().apply {
        put("conversationId", record.conversationId)
        put("userMessageId", record.userMessageId)
        put("query", record.query)
        put("recipe", record.recipe.name)
        put("preset", record.preset.name)
        put("customSquadId", record.customSquadId ?: JSONObject.NULL)
        put("customSquadName", record.customSquadName ?: JSONObject.NULL)
        put("backgroundRunServiceEnabled", record.backgroundRunServiceEnabled)
        put("requirePlanApproval", record.requirePlanApproval)
        put("requiresDocumentReattach", record.requiresDocumentReattach)
        put("documentSummaryLabel", record.documentSummaryLabel ?: JSONObject.NULL)
        put("stopReason", record.stopReason?.name ?: JSONObject.NULL)
        put("savedAtMillis", record.savedAtMillis)
    }.toString()

    private fun decode(raw: String): SwarmPendingRetryRecord {
        val json = JSONObject(raw)
        val recipe = enumValueOf<SwarmRecipe>(json.getString("recipe"))
        val preset = enumValueOf<SwarmPreset>(json.getString("preset"))
        val stopReasonName = json.optNullableString("stopReason")
        val stopReason = stopReasonName?.let { enumValueOf<SwarmStopReason>(it) }
        return SwarmPendingRetryRecord(
            conversationId = json.getString("conversationId"),
            userMessageId = json.getString("userMessageId"),
            query = json.getString("query"),
            recipe = recipe,
            preset = preset,
            customSquadId = json.optNullableString("customSquadId"),
            customSquadName = json.optNullableString("customSquadName"),
            backgroundRunServiceEnabled = json.optBoolean("backgroundRunServiceEnabled", false),
            requirePlanApproval = json.optBoolean("requirePlanApproval", false),
            requiresDocumentReattach = json.optBoolean("requiresDocumentReattach", false),
            documentSummaryLabel = json.optNullableString("documentSummaryLabel"),
            stopReason = stopReason,
            savedAtMillis = json.optLong("savedAtMillis", clock())
        )
    }

    fun save(record: SwarmPendingRetryRecord) = synchronized(lock) {
        runCatching {
            retriesDir.mkdirs()
            val target = retryFile(record.conversationId)
            val temp = File(target.parentFile, target.name + ".tmp")
            try {
                temp.writeText(encode(record), Charsets.UTF_8)
                if (!temp.renameTo(target)) {
                    target.delete()
                    temp.copyTo(target, overwrite = true)
                }
            } finally {
                if (temp.exists()) temp.delete()
            }
        }.getOrThrow()
    }

    fun load(conversationId: String): SwarmPendingRetryRecord? = synchronized(lock) {
        runCatching {
            val file = retryFile(conversationId)
            if (!file.isFile) null else decode(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    fun delete(conversationId: String) = synchronized(lock) {
        retryFile(conversationId).let { if (it.exists()) it.delete() }
        Unit
    }

    fun deleteIfMatchesMessage(conversationId: String, userMessageId: String) = synchronized(lock) {
        val file = retryFile(conversationId)
        val record = if (file.isFile) runCatching { decode(file.readText(Charsets.UTF_8)) }.getOrNull() else null
        if (record?.userMessageId == userMessageId) file.delete()
        Unit
    }

    fun clearAll() = synchronized(lock) {
        retriesDir.listFiles()
            ?.filter {
                it.isFile && it.name.startsWith("retry_") &&
                    (it.name.endsWith(".json") || it.name.endsWith(".json.tmp"))
            }
            ?.forEach { it.delete() }
        Unit
    }
}

internal object SwarmRetryRoutingPolicy {
    enum class InterruptedRetryTarget {
        IN_MEMORY_SWARM,
        PERSISTED_SWARM,
        PERSISTED_MAP_REDUCE_REATTACH,
        NORMAL_CHAT
    }

    fun resolveInterruptedRetryTarget(
        interruptedConversationId: String,
        interruptedUserMessageId: String,
        hasMatchingInMemorySwarmRetry: Boolean,
        persistedRecord: SwarmPendingRetryRecord?
    ): InterruptedRetryTarget {
        if (hasMatchingInMemorySwarmRetry) return InterruptedRetryTarget.IN_MEMORY_SWARM
        if (persistedRecord != null &&
            persistedRecord.conversationId == interruptedConversationId &&
            persistedRecord.userMessageId == interruptedUserMessageId
        ) {
            return if (persistedRecord.requiresDocumentReattach) {
                InterruptedRetryTarget.PERSISTED_MAP_REDUCE_REATTACH
            } else {
                InterruptedRetryTarget.PERSISTED_SWARM
            }
        }
        return InterruptedRetryTarget.NORMAL_CHAT
    }

    fun partialBannerSubtitle(
        stopReason: SwarmStopReason?,
        failedDuringSynthesis: Boolean
    ): String = when {
        failedDuringSynthesis ->
            "Final synthesis failed · Save completed worker findings or retry"
        stopReason == SwarmStopReason.BACKGROUND_TIMEOUT ->
            "Background time limit reached · Save completed work or retry"
        else -> "Swarm stopped early · Save completed work or retry"
    }

    fun partialFooterNote(
        stopReason: SwarmStopReason?,
        failedDuringSynthesis: Boolean
    ): String = when {
        failedDuringSynthesis ->
            "_Final synthesis failed — partial worker findings saved._"
        stopReason == SwarmStopReason.BACKGROUND_TIMEOUT ->
            "_Background time limit reached — partial synthesis saved._"
        else -> "_Stopped early — partial synthesis saved._"
    }
}
