package com.ahmedbadr.myai

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ahmedbadr.myai.swarm.CustomSquad
import com.ahmedbadr.myai.swarm.CustomSquadPattern
import com.ahmedbadr.myai.swarm.SwarmRecipe
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetDefaults
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetHeader
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetStickyFooter
import com.ahmedbadr.myai.ui.components.ZunoCard
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.components.ZunoSecondaryButton
import com.ahmedbadr.myai.ui.components.ZunoSelectablePill
import com.ahmedbadr.myai.ui.components.ZunoSheetDragHandle
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.tabularNums
import java.io.File
import java.util.UUID

internal fun formatFocusNoteCounter(length: Int, maxChars: Int = 600): String {
    val safeLength = length.coerceAtLeast(0)
    val safeMax = maxChars.coerceAtLeast(1)
    return "$safeLength / $safeMax"
}

@Composable
private fun HorizontalPillRow(
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()
    val fadeState = resolveHorizontalEdgeFadeState(scrollState.value, scrollState.maxValue)
    val fadeColor = ZunoBottomSheetDefaults.containerColor()
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
        if (fadeState.showStart) {
            Box(
                Modifier.align(Alignment.CenterStart).size(width = 16.dp, height = 44.dp)
                    .drawWithContent {
                        drawRect(Brush.horizontalGradient(listOf(fadeColor, Color.Transparent)))
                    }
            )
        }
        if (fadeState.showEnd) {
            Box(
                Modifier.align(Alignment.CenterEnd).size(width = 16.dp, height = 44.dp)
                    .drawWithContent {
                        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, fadeColor)))
                    }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EscalateToAgentSheet(
    targetMessageId: String,
    targetQuestionPreview: String,
    targetReplyPreview: String,
    priorTurnsCount: Int,
    defaultRecipe: SwarmRecipe,
    canLaunch: Boolean,
    availableCustomSquads: List<CustomSquad> = emptyList<CustomSquad>(),
    defaultCustomSquadId: String? = null,
    onDismiss: () -> Unit,
    onLaunch: (SwarmRecipe, String, CustomSquad?) -> Unit,
    targetReplyFullText: String = targetReplyPreview,
    targetReplyAgentLabel: String? = null,
    readyKeysCount: Int = 1
) {
    var selectedRecipe by remember(targetMessageId, defaultRecipe) { mutableStateOf(defaultRecipe) }
    var selectedCustomSquadId by remember(targetMessageId, defaultCustomSquadId) {
        mutableStateOf(defaultCustomSquadId ?: availableCustomSquads.firstOrNull()?.id)
    }
    val activeSquad = availableCustomSquads.firstOrNull { it.id == selectedCustomSquadId }
        ?: availableCustomSquads.firstOrNull()
    var focusNote by remember(targetMessageId) { mutableStateOf("") }
    val replyBody = targetReplyFullText.ifBlank { targetReplyPreview }
    var replyExpanded by remember(targetMessageId) { mutableStateOf(false) }
    var replyHasOverflow by remember(targetMessageId, replyBody) { mutableStateOf(false) }
    val effectiveCanLaunch = canLaunch && readyKeysCount > 0 &&
        (selectedRecipe != SwarmRecipe.CUSTOM_SQUAD || activeSquad != null)
    val launchLabel = when (selectedRecipe) {
        SwarmRecipe.WAR_ROOM -> "Launch War Room"
        SwarmRecipe.DEEP_RESEARCH -> "Launch Deep Analysis"
        SwarmRecipe.BEST_OF_N -> "Launch Best-of-N"
        SwarmRecipe.CUSTOM_SQUAD -> activeSquad?.let { "Launch ${it.name}" } ?: "Launch Custom Squad"
        SwarmRecipe.MAP_REDUCE -> "Launch Map-Reduce"
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        shape = ZunoBottomSheetDefaults.Shape,
        containerColor = ZunoBottomSheetDefaults.containerColor(),
        contentColor = ZunoBottomSheetDefaults.contentColor(),
        dragHandle = { ZunoSheetDragHandle() }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            ZunoBottomSheetHeader(
                title = "Escalate to Agent",
                subtitle = "Turn this reply into a focused multi-agent run",
                icon = Icons.Rounded.AutoAwesome,
                accentColor = ZunoDesignTokens.AgentAccent,
                onClose = onDismiss
            )
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp).animateContentSize(animationSpec = tween(180)),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (targetQuestionPreview.isNotBlank()) {
                            Text(
                                "Your question",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                targetQuestionPreview,
                                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Target reply",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            targetReplyAgentLabel?.takeIf { it.isNotBlank() }?.let { agentLabel ->
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                    Text(
                                        agentLabel,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Text(
                            replyBody,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (replyExpanded) 14 else 3,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { if (it.hasVisualOverflow) replyHasOverflow = true }
                        )
                        if (replyBody.length > ESCALATION_MAX_REPLY_CHARS) {
                            Text(
                                text = "Long reply (${replyBody.length} chars): the first $ESCALATION_MAX_REPLY_CHARS chars will be forwarded with a truncation notice.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (replyHasOverflow || replyExpanded || replyBody.length > 160 || replyBody.contains('\n')) {
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (replyExpanded) 180f else 0f,
                                animationSpec = tween(180),
                                label = "replyExpandChevron"
                            )
                            Surface(
                                onClick = { replyExpanded = !replyExpanded },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                shape = ZunoDesignTokens.PillShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                            ) {
                                Row(
                                    Modifier.defaultMinSize(minHeight = 30.dp).padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        if (replyExpanded) "Show less" else "Show more",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp).rotate(chevronRotation),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalPillRow {
                    ZunoSelectablePill("War Room", selectedRecipe == SwarmRecipe.WAR_ROOM, { selectedRecipe = SwarmRecipe.WAR_ROOM }, accentColor = ZunoDesignTokens.AgentAccent)
                    ZunoSelectablePill("Deep Analysis", selectedRecipe == SwarmRecipe.DEEP_RESEARCH, { selectedRecipe = SwarmRecipe.DEEP_RESEARCH }, accentColor = ZunoDesignTokens.AgentAccent)
                    ZunoSelectablePill("Best-of-N", selectedRecipe == SwarmRecipe.BEST_OF_N, { selectedRecipe = SwarmRecipe.BEST_OF_N }, accentColor = ZunoDesignTokens.AgentAccent)
                    ZunoSelectablePill("My Squad", selectedRecipe == SwarmRecipe.CUSTOM_SQUAD, { selectedRecipe = SwarmRecipe.CUSTOM_SQUAD }, accentColor = ZunoDesignTokens.AgentAccent)
                }
                if (selectedRecipe == SwarmRecipe.CUSTOM_SQUAD && availableCustomSquads.isNotEmpty()) {
                    HorizontalPillRow {
                        availableCustomSquads.forEach { squad ->
                            ZunoSelectablePill(
                                label = squad.name,
                                selected = squad.id == activeSquad?.id,
                                onClick = { selectedCustomSquadId = squad.id },
                                accentColor = ZunoDesignTokens.AgentAccent
                            )
                        }
                    }
                }
                Text(
                    when (selectedRecipe) {
                        SwarmRecipe.WAR_ROOM ->
                            "Challenge the reply, verify claims, and catch flaws against your original question."
                        SwarmRecipe.DEEP_RESEARCH ->
                            "Explore missed angles of your question deeply, building on this reply without repeating it."
                        SwarmRecipe.BEST_OF_N ->
                            "Re-answer your question with parallel solvers using this reply as reference context."
                        SwarmRecipe.CUSTOM_SQUAD ->
                            activeSquad?.description?.ifBlank { null }
                                ?: "Run your custom multi-agent squad on this reply."
                        SwarmRecipe.MAP_REDUCE ->
                            "Split large documents into parallel Map chunks and Tree Reduce synthesis."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedRecipe == SwarmRecipe.CUSTOM_SQUAD) {
                    if (activeSquad != null) {
                        Text(
                            "${activeSquad.members.size} members · " +
                                if (activeSquad.pattern == CustomSquadPattern.LEAD_AND_CRITICS) {
                                    "Lead + Critics"
                                } else {
                                    "Parallel Specialists"
                                },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (availableCustomSquads.isEmpty()) {
                        Text(
                            "No custom squads yet — create one from Agent -> Squads.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedTextField(
                    value = focusNote,
                    onValueChange = { if (it.length <= 600) focusNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Focus instruction (optional)") },
                    placeholder = { Text("What should the agents pay special attention to?") },
                    supportingText = {
                        if (focusNote.isNotEmpty()) {
                            Text(
                                formatFocusNoteCounter(focusNote.length),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    minLines = 1,
                    maxLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    colors = zunoOutlinedTextFieldColors()
                )
            }
            ZunoBottomSheetStickyFooter {
                Text(
                    (if (targetQuestionPreview.isNotBlank()) {
                        "Includes original question + target reply"
                    } else {
                        "Includes target reply"
                    }) + when {
                        priorTurnsCount == 1 -> " · 1 prior message"
                        priorTurnsCount > 1 -> " · $priorTurnsCount prior messages"
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (readyKeysCount <= 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Text(
                                "No ready API keys available — check API & Quota in Settings.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZunoSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            onLaunch(
                                selectedRecipe,
                                focusNote.trim(),
                                if (selectedRecipe == SwarmRecipe.CUSTOM_SQUAD) activeSquad else null
                            )
                        },
                        enabled = effectiveCanLaunch,
                        modifier = Modifier.weight(1f),
                        shape = ZunoDesignTokens.PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZunoDesignTokens.AgentAccent,
                            contentColor = Color.White,
                            disabledContainerColor = ZunoDesignTokens.AgentAccent.copy(alpha = 0.30f),
                            disabledContentColor = Color.White.copy(alpha = 0.55f)
                        )
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(launchLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarkdownExportSheet(
    fileName: String, subtitle: String, hasTrace: Boolean, traceCount: Int,
    onDismiss: () -> Unit, onSaveFile: (includeTrace: Boolean) -> Unit,
    onShareFile: (includeTrace: Boolean) -> Unit,
    isBusy: Boolean = false
) {
    var includeTrace by remember(fileName, hasTrace) { mutableStateOf(true) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        shape = ZunoBottomSheetDefaults.Shape,
        containerColor = ZunoBottomSheetDefaults.containerColor(),
        contentColor = ZunoBottomSheetDefaults.contentColor(),
        dragHandle = { ZunoSheetDragHandle() }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            ZunoBottomSheetHeader(
                title = "Export Markdown (.md)",
                subtitle = null,
                icon = Icons.Rounded.Description,
                accentColor = ZunoDesignTokens.ChatAccent,
                onClose = onDismiss
            )
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ZunoCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    borderColor = ZunoDesignTokens.SubtleBorder
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ZunoDesignTokens.ChatAccentContainer,
                            border = BorderStroke(1.dp, ZunoDesignTokens.ChatAccentBorder)
                        ) {
                            Text(
                                ".md",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = ZunoDesignTokens.ChatAccent
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                fileName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDirection = TextDirection.Content
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (hasTrace) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder.copy(alpha = 0.50f))
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = ZunoDesignTokens.AgentAccent)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Include Agent Swarm Trace", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Collapsible <details> section for Obsidian & Notion · $traceCount trace(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = includeTrace, onCheckedChange = { includeTrace = it })
                        }
                    }
                }
            }
            ZunoBottomSheetStickyFooter {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZunoSecondaryButton(
                        onClick = { onShareFile(includeTrace) },
                        modifier = Modifier.weight(1f),
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share .md", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    ZunoPrimaryButton(
                        onClick = { onSaveFile(includeTrace) },
                        modifier = Modifier.weight(1f),
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save .md file", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

internal fun writeMarkdownFileToCache(context: Context, fileName: String, markdownContent: String): Uri {
    val safeName = buildSafeMarkdownFileName(fileName)
    val exportDirectory = File(context.cacheDir, "exports")
    if (!exportDirectory.exists() && !exportDirectory.mkdirs()) {
        throw IllegalStateException("Unable to create Markdown export cache.")
    }
    runCatching {
        val cutoff = System.currentTimeMillis() - 6L * 60L * 60L * 1000L
        exportDirectory.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { entry ->
            if (entry.isDirectory) entry.deleteRecursively() else entry.delete()
        }
    }
    val uniqueDirName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
    val runDirectory = File(exportDirectory, uniqueDirName)
    if (!runDirectory.exists() && !runDirectory.mkdirs()) {
        throw IllegalStateException("Unable to create Markdown export cache.")
    }
    val targetFile = File(runDirectory, safeName)
    val canonicalExportDir = exportDirectory.canonicalFile
    val canonicalRunDir = runDirectory.canonicalFile
    val canonicalTarget = targetFile.canonicalFile
    require(canonicalRunDir.parentFile == canonicalExportDir && canonicalTarget.parentFile == canonicalRunDir) {
        "Invalid Markdown export file name."
    }
    targetFile.writeBytes(markdownContent.toByteArray(Charsets.UTF_8))
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
}

internal fun launchShareMarkdownIntent(context: Context, fileName: String, uri: Uri) {
    val safeName = buildSafeMarkdownFileName(fileName)
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, safeName)
            clipData = ClipData.newRawUri(safeName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Markdown file"))
    }.onFailure { error ->
        Toast.makeText(context, error.message ?: "Unable to share Markdown file.", Toast.LENGTH_LONG).show()
    }
}
