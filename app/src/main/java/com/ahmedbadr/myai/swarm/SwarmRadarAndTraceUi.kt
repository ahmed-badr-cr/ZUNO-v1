package com.ahmedbadr.myai.swarm
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.formatContextMeterTokens
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetDefaults
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetHeader
import com.ahmedbadr.myai.ui.components.ZunoDestructiveButton
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.components.ZunoSecondaryButton
import com.ahmedbadr.myai.ui.components.ZunoSectionHeader
import com.ahmedbadr.myai.ui.components.ZunoSheetDragHandle
import com.ahmedbadr.myai.ui.theme.tabularNums
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import java.util.Locale
import kotlinx.coroutines.delay

internal const val SWARM_CARD_MAX_WIDTH_DP = 680
internal const val LIVE_PEEK_INLINE_MAX_LINES = 12
internal const val TRACE_COPY_RESET_DELAY_MILLIS = 1_500L

internal data class SwarmLaneProgress(val completedCount: Int, val finishedCount: Int, val totalCount: Int, val progressFraction: Float)
internal fun formatSwarmDuration(durationMs: Long): String {
    val safe = durationMs.coerceAtLeast(0L)
    return when { safe < 1_000L -> "$safe ms"; safe < 60_000L -> String.format(Locale.US, "%.1fs", safe / 1000.0); else -> { val mins = safe / 60_000L; val secs = (safe % 60_000L) / 1_000L; "${mins}m ${secs}s" } }
}
internal fun formatSwarmElapsedSeconds(elapsedMillis: Long): String {
    val totalSeconds = elapsedMillis.coerceAtLeast(0L) / 1_000L
    val mins = totalSeconds / 60L; val secs = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
internal fun computeSwarmLaneProgress(lanes: List<SwarmLaneTrace>): SwarmLaneProgress {
    if (lanes.isEmpty()) return SwarmLaneProgress(0, 0, 0, 0f)
    val completed = lanes.count { it.status == SwarmLaneStatus.COMPLETED }
    val finished = lanes.count { it.status in setOf(SwarmLaneStatus.COMPLETED, SwarmLaneStatus.FAILED, SwarmLaneStatus.FILTERED_SAFETY, SwarmLaneStatus.SKIPPED) }
    val fraction = (finished.toFloat() / lanes.size.toFloat()).coerceIn(0f, 1f)
    return SwarmLaneProgress(completed, finished, lanes.size, fraction)
}
internal fun formatSwarmWaveHeader(waveIndex: Int, lanesInWave: List<SwarmLaneTrace>): String {
    val roles = lanesInWave.map { it.role }.toSet()
    val phaseName = when {
        SwarmAgentRole.PLANNER in roles -> "PLANNING"
        SwarmAgentRole.JUDGE in roles -> "SYNTHESIS"
        SwarmAgentRole.VERIFIER in roles || SwarmAgentRole.CRITIC in roles -> "VERIFICATION"
        SwarmAgentRole.MAPPER in roles -> "MAPPING"
        SwarmAgentRole.REDUCER in roles -> "REDUCING"
        else -> "EXECUTION"
    }
    return "WAVE $waveIndex · $phaseName"
}

@Composable private fun SwarmLivePulseDot(color: Color = ZunoDesignTokens.StatusLive) {
    val transition = rememberInfiniteTransition(label = "swarmLivePulse")
    val alpha by transition.animateFloat(0.35f, 1f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "swarmLivePulseAlpha")
    Box(Modifier.size(7.dp).alpha(alpha).background(color, CircleShape))
}

@Composable private fun SwarmElapsedTimerPill(startedAtMillis: Long) {
    var nowMillis by remember(startedAtMillis) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMillis) { while (true) { delay(1000L); nowMillis = System.currentTimeMillis() } }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = ZunoDesignTokens.PillShape, border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
        Text(formatSwarmElapsedSeconds(nowMillis - startedAtMillis), Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun zunoOutlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ZunoDesignTokens.AgentAccent,
    unfocusedBorderColor = ZunoDesignTokens.SubtleBorder,
    cursorColor = ZunoDesignTokens.AgentAccent
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SwarmLiveRadarCard(
    state: SwarmExecutionState,
    onSkipLane: (String) -> Unit,
    onStopRun: () -> Unit,
    modifier: Modifier = Modifier,
    pendingPlanDrafts: List<SwarmSubTask> = emptyList(),
    onUpdatePlanAngle: (index: Int, title: String, prompt: String) -> Unit = { _, _, _ -> },
    onRemovePlanAngle: (Int) -> Unit = {},
    onAddPlanAngle: () -> Unit = {},
    onApprovePlan: () -> Unit = {},
    onCancelPlan: () -> Unit = {}
) {
    val expandedLanes = remember(state.runId) { mutableStateMapOf<String, Boolean>() }
    val clipboard = LocalClipboardManager.current
    var copiedLaneId by remember { mutableStateOf<String?>(null) }
    var fullPeekLane by remember(state.startedAtMillis) { mutableStateOf<SwarmLaneTrace?>(null) }
    LaunchedEffect(copiedLaneId) {
        if (copiedLaneId != null) {
            delay(TRACE_COPY_RESET_DELAY_MILLIS)
            copiedLaneId = null
        }
    }
    val progress = remember(state.lanes) { computeSwarmLaneProgress(state.lanes) }
    val animatedProgress by animateFloatAsState(
        targetValue = progress.progressFraction,
        animationSpec = tween(420),
        label = "swarmLaneProgress"
    )
    val presetVisuals = swarmPresetVisuals(state.preset)

    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = SWARM_CARD_MAX_WIDTH_DP.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RadarBadge(
                    when (state.recipe) {
                        SwarmRecipe.DEEP_RESEARCH -> "Deep Analysis"
                        SwarmRecipe.WAR_ROOM -> "War Room"
                        SwarmRecipe.BEST_OF_N -> "Best-of-N"
                        SwarmRecipe.CUSTOM_SQUAD -> state.customSquadName?.trim()?.ifBlank { null } ?: "Custom Squad"
                        SwarmRecipe.MAP_REDUCE -> state.documentSummaryLabel?.trim()?.ifBlank { null }?.let { "Map-Reduce · $it" } ?: "Map-Reduce"
                    }, true
                )
                Surface(
                    color = presetVisuals.accentColor.copy(alpha = 0.13f),
                    shape = ZunoDesignTokens.PillShape,
                    border = BorderStroke(1.dp, presetVisuals.accentColor.copy(alpha = 0.38f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(presetVisuals.icon, contentDescription = null, modifier = Modifier.size(12.dp), tint = presetVisuals.accentColor)
                        Text(presetVisuals.label, style = MaterialTheme.typography.labelSmall, color = presetVisuals.accentColor, maxLines = 1)
                    }
                }
                if (state.phase == SwarmExecutionPhase.SOLVING) RadarBadge("Solving", true, tint = ZunoDesignTokens.AgentAccent)
                if (state.phase == SwarmExecutionPhase.AWAITING_PLAN_APPROVAL) RadarBadge("Review Plan", true, tint = ZunoDesignTokens.StatusWarning)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (state.isRunning) SwarmLivePulseDot()
                        Text(
                            state.statusLabel.ifBlank { state.phase.name.replace('_', ' ') },
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f, fill = false),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.isRunning && state.startedAtMillis > 0L) SwarmElapsedTimerPill(state.startedAtMillis)
                    }
                }
                if (state.isRunning && state.phase != SwarmExecutionPhase.AWAITING_PLAN_APPROVAL) {
                    ZunoDestructiveButton(
                        text = "Stop",
                        onClick = onStopRun,
                        modifier = Modifier.minimumInteractiveComponentSize().defaultMinSize(minHeight = 36.dp),
                        icon = Icons.Rounded.Stop,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }

            if (state.lanes.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.weight(1f).height(4.dp),
                        color = ZunoDesignTokens.AgentAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    Text(
                        "${progress.finishedCount}/${progress.totalCount} lanes",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    "${state.totalCalls} calls · ${formatContextMeterTokens(state.totalTokens)} tok · ${state.plannedConcurrency}x parallel" +
                        (if (state.hedgedWinCount > 0) " · ${state.hedgedWinCount} hedged" else ""),
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (state.skippedFollowUpWave) RadarBadge("Wave 4 skipped · No gaps found", true, tint = ZunoDesignTokens.StatusSuccess)
            }
            state.searchCapabilityWarning?.let { warning ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ZunoDesignTokens.StatusWarningContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ZunoDesignTokens.StatusWarning.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(15.dp), tint = ZunoDesignTokens.StatusWarning)
                        Text(warning, style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.StatusWarning)
                    }
                }
            }

            AnimatedVisibility(visible = state.phase == SwarmExecutionPhase.AWAITING_PLAN_APPROVAL) {
                val validCount = pendingPlanDrafts.count { it.title.isNotBlank() || it.prompt.isNotBlank() }
                val maxAngles = state.pendingPlanMaxAngles.coerceIn(1, 6)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, ZunoDesignTokens.StatusWarning.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pre-Flight Plan Approval", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Surface(color = ZunoDesignTokens.StatusWarningContainer, shape = ZunoDesignTokens.PillShape) {
                                Text("Review Plan · 0 keys locked", modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.StatusWarning, maxLines = 1)
                            }
                        }
                        Text("Planner finished. Edit, remove, or add up to $maxAngles angle${if (maxAngles == 1) "" else "s"} within the active call budget.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (validCount > maxAngles) {
                            Text("Call budget fits $maxAngles angle${if (maxAngles == 1) "" else "s"}; extra angles will be skipped at runtime.", style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.StatusWarning)
                        }
                        if (state.pendingPlanUsedFallback) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = ZunoDesignTokens.StatusWarningContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ZunoDesignTokens.StatusWarning.copy(alpha = 0.4f))
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ZunoDesignTokens.StatusWarning)
                                    Text("AI planner did not complete — showing fallback angles to review or edit.", style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.StatusWarning)
                                }
                            }
                        }
                        pendingPlanDrafts.forEachIndexed { index, angle ->
                            key(angle.id) {
                                Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Angle ${index + 1}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                        IconButton(
                                            onClick = { onRemovePlanAngle(index) },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                                            enabled = pendingPlanDrafts.size > 1
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete angle", tint = if (pendingPlanDrafts.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                                        }
                                    }
                                    OutlinedTextField(
                                        value = angle.title,
                                        onValueChange = { onUpdatePlanAngle(index, it, angle.prompt) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Title") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = zunoOutlinedTextFieldColors(),
                                        textStyle = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content)
                                    )
                                    OutlinedTextField(
                                        value = angle.prompt,
                                        onValueChange = { onUpdatePlanAngle(index, angle.title, it) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Focus / Prompt") },
                                        maxLines = 3,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = zunoOutlinedTextFieldColors(),
                                        textStyle = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content)
                                    )
                                }
                            }
                            }
                        }
                        ZunoSecondaryButton(
                            text = if (pendingPlanDrafts.size < maxAngles) "+ Add angle (${pendingPlanDrafts.size}/$maxAngles)" else "Call budget limit reached ($maxAngles/$maxAngles)",
                            onClick = onAddPlanAngle,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = pendingPlanDrafts.size < maxAngles,
                            icon = Icons.Rounded.Add
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ZunoSecondaryButton(text = "Cancel", onClick = onCancelPlan, modifier = Modifier.weight(1f))
                            ZunoPrimaryButton(text = "Approve & Launch ($validCount)", onClick = onApprovePlan, modifier = Modifier.weight(1f), enabled = validCount > 0, icon = Icons.Rounded.PlayArrow)
                        }
                    }
                }
            }

            val multiWave = state.lanes.map { it.waveIndex }.distinct().size > 1
            if (multiWave) {
                state.lanes.groupBy { it.waveIndex }.toSortedMap().forEach { (waveIndex, waveLanes) ->
                    Text(
                        formatSwarmWaveHeader(waveIndex, waveLanes),
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    waveLanes.forEach { lane ->
                        SwarmLiveLaneCard(lane, state, expandedLanes, copiedLaneId, clipboard, onSkipLane, { copiedLaneId = it }, onOpenFullPreview = { fullPeekLane = it })
                    }
                }
            } else {
                state.lanes.forEach { lane ->
                    SwarmLiveLaneCard(lane, state, expandedLanes, copiedLaneId, clipboard, onSkipLane, { copiedLaneId = it }, onOpenFullPreview = { fullPeekLane = it })
                }
            }
        }
        fullPeekLane?.let { peekLane ->
            AlertDialog(
                onDismissRequest = { fullPeekLane = null },
                title = {
                    Text(
                        peekLane.title,
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content)
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            Text(
                                peekLane.outputText,
                                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(peekLane.outputText))
                        copiedLaneId = peekLane.laneId
                    }) {
                        Text(if (copiedLaneId == peekLane.laneId) "Copied" else "Copy")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { fullPeekLane = null }) { Text("Close") }
                }
            )
        }
    }
}

}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwarmLiveLaneCard(
    lane: SwarmLaneTrace,
    state: SwarmExecutionState,
    expandedLanes: MutableMap<String, Boolean>,
    copiedLaneId: String?,
    clipboard: androidx.compose.ui.platform.ClipboardManager,
    onSkipLane: (String) -> Unit,
    onCopyComplete: (String?) -> Unit,
    onOpenFullPreview: (SwarmLaneTrace) -> Unit = {}
) {
    var peekHasOverflow by remember(lane.laneId, lane.outputText) { mutableStateOf(false) }
    val showFullPreviewButton = peekHasOverflow || lane.outputText.length > 500 || lane.outputText.count { it == '\n' } >= LIVE_PEEK_INLINE_MAX_LINES
    val expanded = expandedLanes[lane.laneId] == true
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, if (lane.status == SwarmLaneStatus.RUNNING) ZunoDesignTokens.AgentAccentBorder else ZunoDesignTokens.SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(lane.title, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), fontWeight = FontWeight.SemiBold)
                    Text(
                        "${formatRadarRoleLabel(lane.role)} · Wave ${lane.waveIndex} · ${lane.modelId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lane.status == SwarmLaneStatus.RUNNING) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp, color = ZunoDesignTokens.AgentAccent)
                }
                if (lane.hedgedWin) HedgedLaneBadge()
                RadarBadge(laneStatusLabel(lane.status), false, tint = laneStatusColor(lane.status))
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (lane.accountLabel.isNotBlank()) RadarBadge(lane.accountLabel, false)
                if (lane.durationMillis > 0L) Text(formatSwarmDuration(lane.durationMillis), style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (lane.totalTokens > 0) Text("${formatContextMeterTokens(lane.totalTokens)} tok", style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (lane.status == SwarmLaneStatus.COMPLETED && lane.outputText.isNotBlank()) {
                    Surface(
                        onClick = { expandedLanes[lane.laneId] = !expanded },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        shape = ZunoDesignTokens.PillShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                    ) {
                        Text(if (expanded) "Hide" else "Live Peek", modifier = Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                if (state.isRunning &&
                    lane.role in setOf(SwarmAgentRole.WEB_SEARCHER, SwarmAgentRole.VERIFIER, SwarmAgentRole.CRITIC, SwarmAgentRole.CONTESTANT, SwarmAgentRole.SPECIALIST, SwarmAgentRole.MAPPER, SwarmAgentRole.REDUCER) &&
                    lane.status in setOf(SwarmLaneStatus.RUNNING, SwarmLaneStatus.QUEUED)
                ) {
                    Surface(
                        onClick = { onSkipLane(lane.laneId) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        shape = ZunoDesignTokens.PillShape,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f))
                    ) {
                        Text("Skip", modifier = Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, maxLines = 1)
                    }
                }
            }
            AnimatedVisibility(visible = expanded && lane.outputText.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                            if (showFullPreviewButton) {
                                Surface(
                                    onClick = { onOpenFullPreview(lane) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    shape = ZunoDesignTokens.PillShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                                ) {
                                    Text("Open full preview", modifier = Modifier.defaultMinSize(minHeight = 30.dp).padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                            Surface(
                                onClick = { clipboard.setText(AnnotatedString(lane.outputText)); onCopyComplete(lane.laneId) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                shape = ZunoDesignTokens.PillShape,
                                color = if (copiedLaneId == lane.laneId) ZunoDesignTokens.StatusSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, if (copiedLaneId == lane.laneId) ZunoDesignTokens.StatusSuccess.copy(alpha = 0.4f) else ZunoDesignTokens.SubtleBorder)
                            ) {
                                Row(modifier = Modifier.defaultMinSize(minHeight = 30.dp).padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Crossfade(targetState = copiedLaneId == lane.laneId, label = "livePeekCopyIcon") { copied ->
                                        Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, contentDescription = if (copied) "Copied" else "Copy output", modifier = Modifier.size(14.dp), tint = if (copied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(if (copiedLaneId == lane.laneId) "Copied" else "Copy", style = MaterialTheme.typography.labelSmall, color = if (copiedLaneId == lane.laneId) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Text(lane.outputText, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = MaterialTheme.colorScheme.onSurface, maxLines = LIVE_PEEK_INLINE_MAX_LINES, overflow = TextOverflow.Ellipsis, onTextLayout = { if (it.hasVisualOverflow) peekHasOverflow = true })
                    }
                }
            }
            if (lane.status in setOf(SwarmLaneStatus.FAILED, SwarmLaneStatus.FILTERED_SAFETY, SwarmLaneStatus.SKIPPED)) {
                lane.errorNote?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = if (lane.status == SwarmLaneStatus.SKIPPED) ZunoDesignTokens.StatusWarning else MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SwarmPartialFindingsBanner(
    partialMarkdown: String,
    onSavePartial: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "Swarm stopped early · Save the work completed so far",
    onRetrySwarm: (() -> Unit)? = null,
    retryEnabled: Boolean = true,
    retryDisabledHint: String? = null
) {
    val previewText = partialMarkdown
        .lineSequence()
        .map { it.trim().trimStart('#', '-', '*').trim() }
        .filter { it.isNotBlank() && !it.equals("Partial findings", ignoreCase = true) }
        .take(2)
        .joinToString(" · ")
        .ifBlank { partialMarkdown.trim() }
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = SWARM_CARD_MAX_WIDTH_DP.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            ZunoSectionHeader(
                icon = Icons.Rounded.WarningAmber,
                title = "Partial findings ready",
                subtitle = subtitle,
                iconTint = ZunoDesignTokens.StatusWarning,
                iconContainerColor = ZunoDesignTokens.StatusWarningContainer
            )
            Text(
                previewText,
                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (onRetrySwarm != null && !retryEnabled && !retryDisabledHint.isNullOrBlank()) {
                Text(
                    retryDisabledHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZunoSecondaryButton(text = "Dismiss", onClick = onDismiss)
                if (onRetrySwarm != null) {
                    ZunoSecondaryButton(text = "Save Partial", onClick = onSavePartial)
                    ZunoPrimaryButton(text = "Retry Swarm", enabled = retryEnabled, onClick = onRetrySwarm)
                } else {
                    ZunoPrimaryButton(text = "Save Partial", onClick = onSavePartial)
                }
            }
        }
        }
    }
}

@Composable
internal fun SwarmRegenerateChoiceDialog(
    trace: SwarmRunTrace,
    swarmReadyKeysCount: Int,
    canRegenerateInChat: Boolean,
    onRegenerateWithSwarm: () -> Unit,
    onRegenerateInChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val isMapReduce = trace.recipe == SwarmRecipe.MAP_REDUCE
    val canRunSwarm = !isMapReduce && swarmReadyKeysCount > 0
    val recipeLabel = when (trace.recipe) {
        SwarmRecipe.DEEP_RESEARCH -> "Deep Analysis"
        SwarmRecipe.WAR_ROOM -> "War Room"
        SwarmRecipe.BEST_OF_N -> "Best-of-N"
        SwarmRecipe.CUSTOM_SQUAD -> "Custom Squad"
        SwarmRecipe.MAP_REDUCE -> "Map-Reduce"
    }
    val presetLabel = when (trace.preset) {
        SwarmPreset.TURBO -> "Turbo"
        SwarmPreset.BALANCED -> "Balanced"
        SwarmPreset.GOD_MODE -> "God Mode"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Regenerate Agent Swarm reply") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    buildString {
                        append("This reply was created by Agent Swarm · $recipeLabel · $presetLabel.")
                        trace.customSquadName?.trim()?.takeIf { it.isNotBlank() }?.let {
                            append(" Squad: $it.")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isMapReduce) {
                    Text(
                        "Original Map-Reduce documents are no longer staged. Re-attach your documents in Agent mode to re-run Map-Reduce, or explicitly choose Regenerate in Chat below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (swarmReadyKeysCount <= 0) {
                    Text(
                        "No ready Gemini API keys are available for Agent Swarm right now. Add or enable a key, or choose Regenerate in Chat below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                ZunoPrimaryButton(
                    text = "Regenerate with Agent Swarm",
                    enabled = canRunSwarm,
                    onClick = onRegenerateWithSwarm,
                    modifier = Modifier.fillMaxWidth()
                )
                ZunoSecondaryButton(
                    text = "Regenerate in Chat",
                    enabled = canRegenerateInChat,
                    onClick = onRegenerateInChat,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SwarmTraceViewerSheet(trace: SwarmRunTrace, onOpenUrl: (String) -> Unit, onDismiss: () -> Unit) {
    val expandedLanes = remember(trace.runId) { mutableStateMapOf<String, Boolean>() }
    var queryExpanded by remember(trace.runId) { mutableStateOf(false) }
    var copiedLaneId by remember(trace.runId) { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedLaneId) {
        if (copiedLaneId != null) {
            delay(TRACE_COPY_RESET_DELAY_MILLIS)
            copiedLaneId = null
        }
    }
    val clipboard = LocalClipboardManager.current
    val presetVisuals = swarmPresetVisuals(trace.preset)
    val recipeLabel = when (trace.recipe) {
        SwarmRecipe.DEEP_RESEARCH -> "Deep Analysis"
        SwarmRecipe.WAR_ROOM -> "War Room"
        SwarmRecipe.BEST_OF_N -> "Best-of-N"
        SwarmRecipe.CUSTOM_SQUAD -> trace.customSquadName?.trim()?.ifBlank { null }?.let { "Squad · ${it}" } ?: "Custom Squad"
        SwarmRecipe.MAP_REDUCE -> trace.documentSummaryLabel?.trim()?.ifBlank { null }?.let { "Map-Reduce · ${it}" } ?: "Map-Reduce"
    }
    val distinctWaves = remember(trace.lanes) { trace.lanes.map { it.waveIndex }.distinct() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = ZunoBottomSheetDefaults.Shape,
        containerColor = ZunoBottomSheetDefaults.containerColor(), contentColor = ZunoBottomSheetDefaults.contentColor(),
        dragHandle = { ZunoSheetDragHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
            ZunoBottomSheetHeader(title = "Swarm Run Trace", subtitle = "${recipeLabel} · ${presetVisuals.label}",
                icon = Icons.Rounded.Analytics, accentColor = ZunoDesignTokens.AgentAccent, onClose = onDismiss)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (trace.query.isNotBlank()) {
                    item(key = "trace-prompt") {
                        val promptChevronRotation by animateFloatAsState(if (queryExpanded) 180f else 0f,
                            animationSpec = tween(160), label = "tracePromptChevron")
                        Surface(onClick = { queryExpanded = !queryExpanded }, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
                            Column(Modifier.fillMaxWidth().animateContentSize(tween(180)).padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("PROMPT", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                                    DisableSelection {
                                        Surface(onClick = {
                                            clipboard.setText(AnnotatedString(trace.query.trim()))
                                            copiedLaneId = "trace-prompt"
                                        }, modifier = Modifier.minimumInteractiveComponentSize(), shape = ZunoDesignTokens.PillShape,
                                            color = if (copiedLaneId == "trace-prompt") ZunoDesignTokens.StatusSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, if (copiedLaneId == "trace-prompt") ZunoDesignTokens.StatusSuccess.copy(alpha = 0.4f) else ZunoDesignTokens.SubtleBorder)) {
                                            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Crossfade(copiedLaneId == "trace-prompt", label = "tracePromptCopyIcon") { copied ->
                                                    Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                        contentDescription = if (copied) "Copied" else "Copy prompt", modifier = Modifier.size(14.dp),
                                                        tint = if (copied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Text(if (copiedLaneId == "trace-prompt") "Copied" else "Copy", style = MaterialTheme.typography.labelSmall,
                                                    color = if (copiedLaneId == "trace-prompt") ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = if (queryExpanded) "Collapse prompt" else "Expand prompt",
                                        modifier = Modifier.size(16.dp).rotate(promptChevronRotation), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(trace.query.trim(), style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                    color = MaterialTheme.colorScheme.onSurface, maxLines = if (queryExpanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                item(key = "trace-metrics") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TraceMetricTile("Calls", trace.totalCalls.toString())
                        TraceMetricTile("Tokens", formatContextMeterTokens(trace.totalTokens))
                        TraceMetricTile("Duration", formatSwarmDuration((trace.completedAtMillis - trace.startedAtMillis).coerceAtLeast(0L)))
                        TraceMetricTile("Lanes", if (trace.hedgedWinCount > 0) "${trace.lanes.size} · ${trace.hedgedWinCount}H" else trace.lanes.size.toString())
                    }
                }
                if (trace.skippedFollowUpWave || trace.partialSynthesis) {
                    item(key = "trace-flags") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (trace.skippedFollowUpWave) RadarBadge("Wave 4 Skipped", true, tint = ZunoDesignTokens.StatusSuccess)
                            if (trace.partialSynthesis) RadarBadge("Partial Synthesis", true, tint = ZunoDesignTokens.StatusWarning)
                        }
                    }
                }
                item(key = "trace-lanes-header") {
                    Text("Agent Lanes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                distinctWaves.forEach { waveIndex ->
                    val waveLanes = trace.lanes.filter { it.waveIndex == waveIndex }
                    if (distinctWaves.size > 1) item(key = "wave-header-$waveIndex") {
                        Text(formatSwarmWaveHeader(waveIndex, waveLanes), style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold, color = ZunoDesignTokens.AgentAccent.copy(alpha = 0.88f),
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp))
                    }
                    items(items = waveLanes, key = { lane -> "lane-${lane.laneId}" }) { lane ->
                        val expanded = expandedLanes[lane.laneId] == true
                        val hasOutput = lane.outputText.isNotBlank()
                        val rotation by animateFloatAsState(if (expanded) 180f else 0f, animationSpec = tween(160), label = "traceLaneChevron")
                        Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (expanded) ZunoDesignTokens.AgentAccentBorder else ZunoDesignTokens.SubtleBorder)) {
                            Column(Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                    .clickable(enabled = hasOutput) { expandedLanes[lane.laneId] = !expanded }.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(lane.title, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), fontWeight = FontWeight.SemiBold)
                                            Text("${formatRadarRoleLabel(lane.role)} · ${lane.modelId}", style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (lane.hedgedWin) HedgedLaneBadge()
                                        RadarBadge(laneStatusLabel(lane.status), false, tint = laneStatusColor(lane.status))
                                        if (hasOutput) Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = if (expanded) "Collapse output" else "Expand output",
                                            modifier = Modifier.size(18.dp).rotate(rotation), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (lane.accountLabel.isNotBlank()) RadarBadge(lane.accountLabel, false)
                                        Text("${formatSwarmDuration(lane.durationMillis)} · ${formatContextMeterTokens(lane.totalTokens)} tok",
                                            style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (lane.sourcesCount > 0) Text("${lane.sourcesCount} ${if (lane.sourcesCount == 1) "source" else "sources"}",
                                            style = MaterialTheme.typography.labelSmall.tabularNums(), color = ZunoDesignTokens.ChatAccent)
                                    }
                                    lane.errorNote?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                            color = if (lane.status == SwarmLaneStatus.SKIPPED) ZunoDesignTokens.StatusWarning else MaterialTheme.colorScheme.error)
                                    }
                                }
                                AnimatedVisibility(visible = expanded && hasOutput) {
                                    Surface(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
                                        Column(Modifier.fillMaxWidth()) {
                                            Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 8.dp, top = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Lane output", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                DisableSelection {
                                                    Surface(onClick = { clipboard.setText(AnnotatedString(lane.outputText)); copiedLaneId = lane.laneId },
                                                        modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)),
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (copiedLaneId == lane.laneId) ZunoDesignTokens.StatusSuccess.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
                                                        border = BorderStroke(1.dp, if (copiedLaneId == lane.laneId) ZunoDesignTokens.StatusSuccess.copy(alpha = 0.38f) else ZunoDesignTokens.SubtleBorder)) {
                                                        Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Crossfade(copiedLaneId == lane.laneId, label = "traceLaneCopyIcon") { copied ->
                                                                Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                                    contentDescription = if (copied) "Copied" else "Copy output", modifier = Modifier.size(14.dp),
                                                                    tint = if (copied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                                            }
                                                            Text(if (copiedLaneId == lane.laneId) "Copied" else "Copy", style = MaterialTheme.typography.labelSmall,
                                                                color = if (copiedLaneId == lane.laneId) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                            }
                                            SelectionContainer { Text(lane.outputText, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = MaterialTheme.colorScheme.onSurface) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (trace.verifiedSources.isNotEmpty()) {
                    item(key = "trace-sources-header") {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Verified Sources", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
                                Text(trace.verifiedSources.size.toString(), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall.tabularNums(), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    itemsIndexed(items = trace.verifiedSources, key = { idx, src -> "source-$idx-${src.url}" }) { _, source ->
                        Surface(onClick = { onOpenUrl(source.url) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(shape = ZunoDesignTokens.PillShape, color = ZunoDesignTokens.ChatAccentContainer,
                                    border = BorderStroke(1.dp, ZunoDesignTokens.ChatAccentBorder)) {
                                    Text(source.index.toString(), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(), fontWeight = FontWeight.SemiBold, color = ZunoDesignTokens.ChatAccent)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(source.title, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                                        fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(source.domain, style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.ChatAccent,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(source.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open source", modifier = Modifier.size(16.dp).padding(top = 2.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                            }
                        }
                    }
                }
                item(key = "trace-bottom-spacer") { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun RowScope.TraceMetricTile(label: String, value: String) {
    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.titleSmall.tabularNums(), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun HedgedLaneBadge() {
    Surface(color = ZunoDesignTokens.AgentAccentContainer, shape = ZunoDesignTokens.PillShape,
        border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)) {
        Text("Hedged", modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall,
            color = ZunoDesignTokens.AgentAccent, maxLines = 1)
    }
}

@Composable
internal fun RadarBadge(label: String, emphasized: Boolean, tint: Color? = null) {
    Surface(color = (tint ?: if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
        .copy(alpha = if (emphasized) 0.16f else 0.5f), shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, (tint ?: MaterialTheme.colorScheme.outlineVariant).copy(alpha = 0.45f))) {
        Text(label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Content),
            color = tint ?: if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal fun laneStatusLabel(status: SwarmLaneStatus): String = when (status) {
    SwarmLaneStatus.QUEUED -> "Queued"
    SwarmLaneStatus.RUNNING -> "Running"
    SwarmLaneStatus.COMPLETED -> "Done"
    SwarmLaneStatus.FILTERED_SAFETY -> "Filtered by Safety"
    SwarmLaneStatus.SKIPPED -> "Skipped"
    SwarmLaneStatus.FAILED -> "Failed"
}

@Composable
internal fun laneStatusColor(status: SwarmLaneStatus): Color = when (status) {
    SwarmLaneStatus.COMPLETED -> ZunoDesignTokens.StatusSuccess
    SwarmLaneStatus.RUNNING -> ZunoDesignTokens.ChatAccent
    SwarmLaneStatus.FAILED, SwarmLaneStatus.FILTERED_SAFETY -> MaterialTheme.colorScheme.error
    SwarmLaneStatus.SKIPPED -> ZunoDesignTokens.StatusWarning
    SwarmLaneStatus.QUEUED -> ZunoDesignTokens.StatusMuted
}

private fun formatRadarRoleLabel(role: SwarmAgentRole): String = when (role) {
    SwarmAgentRole.WEB_SEARCHER -> "ANALYST"
    SwarmAgentRole.MAPPER -> "MAPPER"
    SwarmAgentRole.REDUCER -> "REDUCER"
    SwarmAgentRole.CONTESTANT -> "SOLVER"
    SwarmAgentRole.SPECIALIST -> "SPECIALIST"
    else -> role.name.replace('_', ' ')
}
