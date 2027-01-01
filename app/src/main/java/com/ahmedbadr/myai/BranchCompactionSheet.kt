package com.ahmedbadr.myai

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetDefaults
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetHeader
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetStickyFooter
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.components.ZunoSecondaryButton
import com.ahmedbadr.myai.ui.components.ZunoSheetDragHandle
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.tabularNums

internal fun formatCompactionSavingsPill(beforeTokens: Int, afterTokens: Int, savedPercent: Int): String {
    val safeBefore = beforeTokens.coerceAtLeast(0)
    val safeAfter = afterTokens.coerceAtLeast(0)
    val safePercent = savedPercent.coerceIn(0, 100)
    val beforeLabel = formatContextMeterTokens(safeBefore)
    val afterLabel = formatContextMeterTokens(safeAfter)
    return if (safePercent > 0) "~$beforeLabel → ~$afterLabel tokens (-$safePercent%)"
    else "~$beforeLabel → ~$afterLabel tokens"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BranchCompactionSheet(
    state: BranchCompactionSheetState,
    hasAccount: Boolean,
    activeModelDisplayName: String,
    recommendedSummarizerDisplayName: String,
    plannedSummarizedCount: Int,
    plannedPreservedCount: Int,
    preservedVerbatimTokens: Int,
    onSelectMode: (BranchSheetMode) -> Unit,
    onToggleKeepRecentVerbatim: (Boolean) -> Unit,
    onToggleUseRecommendedSummarizer: (Boolean) -> Unit,
    onGenerateSummary: () -> Unit,
    onCancelGeneration: () -> Unit,
    onSummaryDraftChange: (String) -> Unit,
    onCreateFullBranch: () -> Unit,
    onCreateCompactBranch: () -> Unit,
    onDismiss: () -> Unit
) {
    val latestIsCreating by rememberUpdatedState(state.isCreatingBranch)
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            !latestIsCreating || target != androidx.compose.material3.SheetValue.Hidden
        }
    )
    ModalBottomSheet(
        onDismissRequest = { if (!state.isCreatingBranch) onDismiss() },
        sheetState = sheetState,
        shape = ZunoBottomSheetDefaults.Shape,
        containerColor = ZunoBottomSheetDefaults.containerColor(),
        contentColor = ZunoBottomSheetDefaults.contentColor(),
        dragHandle = { ZunoSheetDragHandle() }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            ZunoBottomSheetHeader(
                title = "Branch Conversation",
                subtitle = if (state.mode == BranchSheetMode.FULL) "Create an independent copy of this conversation"
                    else "Summarize earlier turns and create a compact branch",
                icon = Icons.Rounded.CallSplit,
                accentColor = ZunoDesignTokens.ChatAccent,
                closeEnabled = !state.isCreatingBranch,
                onClose = { if (!state.isCreatingBranch) onDismiss() }
            )
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ModeCard(
                        title = "Full Branch",
                        subtitle = "Instant · 0 API calls",
                        selected = state.mode == BranchSheetMode.FULL,
                        enabled = !state.isCreatingBranch && state.status != CompactionGenerationStatus.GENERATING,
                        icon = Icons.Rounded.CallSplit,
                        modifier = Modifier.weight(1f)
                    ) { onSelectMode(BranchSheetMode.FULL) }
                    ModeCard(
                        title = "Compact Branch",
                        subtitle = "Summarize · Save tokens",
                        selected = state.mode == BranchSheetMode.COMPACT,
                        enabled = !state.isCreatingBranch && state.status != CompactionGenerationStatus.GENERATING,
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier.weight(1f)
                    ) { onSelectMode(BranchSheetMode.COMPACT) }
                }
                if (state.mode == BranchSheetMode.FULL) {
                    Text(
                        if (state.targetIsUserMessage)
                            "Copies earlier history into a new branch and loads your message into the composer ready to edit & send."
                        else "Copies full conversation history up to this reply (${state.messageCountToBranch} messages) into a new branch.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.errorMessage?.takeIf { it.isNotBlank() }?.let {
                        ZunoStatusBanner(message = it, tone = ZunoBannerTone.ERROR)
                    }
                } else {
                    if (!state.canCompact) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                        ) {
                            Text(
                                state.compactUnavailableReason ?: "At least 2 messages are required to summarize and compact.",
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        if (plannedPreservedCount > 0)
                            "Summarizes $plannedSummarizedCount earlier messages · keeps last $plannedPreservedCount verbatim"
                        else "Summarizes $plannedSummarizedCount messages",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            SettingSwitch(
                                title = "Keep last 2 messages verbatim",
                                checked = state.keepRecentVerbatim,
                                enabled = state.canCompact && !state.isCreatingBranch,
                                onCheckedChange = onToggleKeepRecentVerbatim,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                            if (state.recommendedSummarizerModelId != state.activeModelId) {
                                HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                                SettingSwitch(
                                    title = "Use $recommendedSummarizerDisplayName to summarize",
                                    subtitle = "Protects quota · new branch stays on $activeModelDisplayName",
                                    checked = state.useRecommendedSummarizer,
                                    enabled = state.canCompact && !state.isCreatingBranch,
                                    onCheckedChange = onToggleUseRecommendedSummarizer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    when (state.status) {
                        CompactionGenerationStatus.IDLE -> {
                            if (!hasAccount) {
                                Text("Add an API key in Settings to summarize.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        CompactionGenerationStatus.GENERATING -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(
                                    "Summarizing ${state.summarizedMessageCount.coerceAtLeast(plannedSummarizedCount)} messages...",
                                    modifier = Modifier.weight(1f)
                                )
                                ZunoSecondaryButton(
                                    text = "Cancel",
                                    onClick = onCancelGeneration,
                                    enabled = !state.isCreatingBranch
                                )
                            }
                        }
                        CompactionGenerationStatus.ERROR -> {
                            ZunoStatusBanner(
                                message = state.errorMessage ?: "Unable to summarize conversation.",
                                tone = ZunoBannerTone.ERROR
                            )
                        }
                        CompactionGenerationStatus.READY -> {
                            val liveAfterTokens = estimateTextTokens(state.summaryDraft) +
                                estimateTextTokens(COMPACTION_ACK_MESSAGE) + preservedVerbatimTokens
                            val savings = estimateCompactionSavings(
                                beforeTokens = state.beforeTokens,
                                afterTokens = liveAfterTokens
                            )
                            val hasSavings = savings.savedPercent > 0
                            Surface(
                                shape = ZunoDesignTokens.PillShape,
                                color = if (hasSavings) ZunoDesignTokens.StatusSuccessContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (hasSavings) ZunoDesignTokens.StatusSuccess.copy(alpha = 0.35f)
                                    else ZunoDesignTokens.SubtleBorder
                                )
                            ) {
                                Text(
                                    formatCompactionSavingsPill(
                                        beforeTokens = savings.beforeTokens,
                                        afterTokens = savings.afterTokens,
                                        savedPercent = savings.savedPercent
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    color = if (hasSavings) ZunoDesignTokens.StatusSuccess
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedTextField(
                                value = state.summaryDraft,
                                onValueChange = onSummaryDraftChange,
                                enabled = !state.isCreatingBranch,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Handoff summary (editable)") },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                                minLines = 5,
                                maxLines = 12,
                                shape = RoundedCornerShape(14.dp),
                                colors = zunoOutlinedTextFieldColors()
                            )
                            state.errorMessage?.takeIf { it.isNotBlank() }?.let {
                                ZunoStatusBanner(message = it, tone = ZunoBannerTone.ERROR)
                            }
                        }
                    }
                }
            }
            ZunoBottomSheetStickyFooter {
                when {
                    state.mode == BranchSheetMode.FULL -> {
                        ZunoPrimaryButton(
                            text = if (state.isCreatingBranch) "Creating branch..." else "Create Full Branch",
                            onClick = onCreateFullBranch,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isCreatingBranch
                        )
                    }
                    state.status == CompactionGenerationStatus.READY -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZunoSecondaryButton(
                                text = "Regenerate",
                                onClick = onGenerateSummary,
                                modifier = Modifier.weight(0.85f),
                                enabled = !state.isCreatingBranch && hasAccount
                            )
                            ZunoPrimaryButton(
                                text = if (state.isCreatingBranch) "Creating..." else "Create Compact Branch",
                                onClick = onCreateCompactBranch,
                                modifier = Modifier.weight(1.15f),
                                enabled = !state.isCreatingBranch && state.summaryDraft.isNotBlank()
                            )
                        }
                    }
                    state.status == CompactionGenerationStatus.GENERATING -> {
                        ZunoPrimaryButton(
                            text = "Generating summary...",
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false
                        )
                    }
                    else -> {
                        ZunoPrimaryButton(
                            text = if (state.status == CompactionGenerationStatus.ERROR) "Retry Summary" else "Generate Summary",
                            onClick = onGenerateSummary,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = state.canCompact && hasAccount && !state.isCreatingBranch
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) ZunoDesignTokens.ChatAccentContainer
            else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = tween(160),
        label = "branchModeContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) ZunoDesignTokens.ChatAccentBorder
            else ZunoDesignTokens.SubtleBorder,
        animationSpec = tween(160),
        label = "branchModeBorder"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp), tint = if (selected) ZunoDesignTokens.ChatAccent else MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected mode" else null,
                modifier = Modifier.size(17.dp),
                tint = if (selected) ZunoDesignTokens.ChatAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
