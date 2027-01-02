package com.ahmedbadr.myai.swarm

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import com.ahmedbadr.myai.gemini.ModelSafetySetting
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetDefaults
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetHeader
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetStickyFooter
import com.ahmedbadr.myai.ui.components.ZunoCard
import com.ahmedbadr.myai.ui.components.ZunoGroupedModelSettingDropdown
import com.ahmedbadr.myai.ui.components.ZunoSafetyCatalog
import com.ahmedbadr.myai.ui.components.ZunoSafetyDropdown
import com.ahmedbadr.myai.ui.components.ZunoSectionHeader
import com.ahmedbadr.myai.ui.components.ZunoSelectablePill
import com.ahmedbadr.myai.ui.components.ZunoSheetDragHandle
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.tabularNums
import com.ahmedbadr.myai.zunoOutlinedTextFieldColors

internal fun formatReadyKeysLabel(readyKeysCount: Int): String {
    val safe = readyKeysCount.coerceAtLeast(0)
    return if (safe == 1) "1 key ready" else "$safe keys ready"
}

internal data class SwarmPresetVisuals(
    val preset: SwarmPreset,
    val label: String,
    val icon: ImageVector,
    val accentColor: Color,
    val autoPolicyCaption: String
)

internal val SWARM_PRESET_DISPLAY_ORDER = listOf(
    SwarmPreset.BALANCED,
    SwarmPreset.TURBO,
    SwarmPreset.GOD_MODE
)

internal fun swarmPresetVisuals(preset: SwarmPreset): SwarmPresetVisuals = when (preset) {
    SwarmPreset.BALANCED -> SwarmPresetVisuals(
        preset, "Balanced", Icons.Rounded.Balance, ZunoDesignTokens.ChatAccent,
        "Auto: Low worker / Medium judge thinking · Balanced Judge model · standard depth."
    )
    SwarmPreset.TURBO -> SwarmPresetVisuals(
        preset, "Turbo", Icons.Rounded.Bolt, ZunoDesignTokens.StatusSuccess,
        "Auto: Low worker & judge thinking · Workhorse Judge model · fastest runs."
    )
    SwarmPreset.GOD_MODE -> SwarmPresetVisuals(
        preset, "God Mode", Icons.Rounded.LocalFireDepartment, ZunoDesignTokens.StatusWarning,
        "Auto: Medium worker / xHigh judge thinking · Heavyweight Judge · max depth."
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwarmSettingsSheet(
    config: SwarmConfig,
    customSafetySettings: List<ModelSafetySetting>,
    availableModels: List<SwarmModelDescriptor>,
    activeChatModelId: String,
    readyKeysCount: Int,
    onUpdateConfig: (SwarmConfig) -> Unit,
    onUpdateCustomSafetySettings: (List<ModelSafetySetting>) -> Unit,
    onResetDefaults: () -> Unit,
    onOpenApiPoolSettings: () -> Unit,
    onDismiss: () -> Unit,
    onToggleBackgroundRunService: ((Boolean) -> Unit)? = null,
    notificationPermissionWarning: String? = null,
    onOpenNotificationSettings: (() -> Unit)? = null
) {
    val resolved = resolveSwarmModels(config, availableModels, activeChatModelId)
    val effectiveWorkerDescriptor = availableModels.firstOrNull { it.id == resolved.nonSearchWorkerModelId }
    val effectiveWorkerDescriptors = listOfNotNull(effectiveWorkerDescriptor)
    val judgeDescriptor = availableModels.firstOrNull { it.id == resolved.judgeModelId }
    val workerDisplayName = effectiveWorkerDescriptor?.displayName
        ?: ModelCapabilityRegistry.find(resolved.nonSearchWorkerModelId)?.displayName
        ?: resolved.nonSearchWorkerModelId
    val judgeDisplayName = judgeDescriptor?.displayName
        ?: ModelCapabilityRegistry.find(resolved.judgeModelId)?.displayName
        ?: resolved.judgeModelId
    val visibility = resolveSwarmSettingsVisibility(effectiveWorkerDescriptor, judgeDescriptor)
    val workerVisibleThinkingTiers = resolveVisibleThinkingTiers(effectiveWorkerDescriptor)
    val judgeVisibleThinkingTiers = resolveVisibleThinkingTiers(judgeDescriptor)
    val effectiveWorkerThinkingTier = normalizeThinkingTierForModel(config.workerThinkingTier, effectiveWorkerDescriptor)
    val effectiveJudgeThinkingTier = normalizeThinkingTierForModel(config.judgeThinkingTier, judgeDescriptor)
    val safetyMap = remember(customSafetySettings) { customSafetySettings.associate { it.category to it.threshold } }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showFineTuning by remember { mutableStateOf(false) }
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
                title = "Agent Swarm Settings",
                icon = Icons.Rounded.AutoAwesome,
                accentColor = ZunoDesignTokens.AgentAccent,
                onClose = onDismiss
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeColor = if (readyKeysCount > 0) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.error
                Surface(
                    shape = ZunoDesignTokens.PillShape,
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).background(badgeColor, CircleShape))
                        Text(
                            formatReadyKeysLabel(readyKeysCount),
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = badgeColor,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    onClick = onOpenApiPoolSettings,
                    shape = ZunoDesignTokens.PillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        Modifier.defaultMinSize(minHeight = 34.dp).padding(horizontal = 11.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(15.dp),
                            tint = ZunoDesignTokens.AgentAccent)
                        Text(
                            "API Keys & Pool",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)

            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsSection("Quick Presets", Icons.Rounded.AutoAwesome) {
                    val activePresetVisuals = swarmPresetVisuals(config.preset)
                    SwarmPillStrip {
                        SWARM_PRESET_DISPLAY_ORDER.forEach { preset ->
                            val visuals = swarmPresetVisuals(preset)
                            val selected = config.preset == preset
                            val containerColor by animateColorAsState(
                                targetValue = if (selected) visuals.accentColor.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                animationSpec = tween(160),
                                label = "swarmPresetContainer"
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) visuals.accentColor else ZunoDesignTokens.SubtleBorder,
                                animationSpec = tween(160),
                                label = "swarmPresetBorder"
                            )
                            val iconColor by animateColorAsState(
                                targetValue = if (selected) visuals.accentColor else visuals.accentColor.copy(alpha = 0.8f),
                                animationSpec = tween(160),
                                label = "swarmPresetIcon"
                            )
                            val labelColor by animateColorAsState(
                                targetValue = if (selected) visuals.accentColor else MaterialTheme.colorScheme.onSurface,
                                animationSpec = tween(160),
                                label = "swarmPresetLabel"
                            )
                            Surface(
                                onClick = { onUpdateConfig(config.copy(preset = preset)) },
                                modifier = Modifier,
                                shape = ZunoDesignTokens.PillShape,
                                color = containerColor,
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(visuals.icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = iconColor)
                                    Text(visuals.label, style = MaterialTheme.typography.labelLarge, color = labelColor)
                                }
                            }
                        }
                    }
                    val captionBorderColor by animateColorAsState(
                        targetValue = activePresetVisuals.accentColor.copy(alpha = 0.32f),
                        animationSpec = tween(160),
                        label = "swarmPresetCaptionBorder"
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, captionBorderColor)
                    ) {
                        Text(
                            activePresetVisuals.autoPolicyCaption,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SettingsSection("Models & Thinking", Icons.Rounded.Psychology) {
                    ZunoGroupedModelSettingDropdown(
                        label = "Worker Model",
                        selectedModelId = config.workerModelOverrideId.orEmpty(),
                        models = availableModels.map { it.id to it.displayName },
                        topOption = "" to "Auto (Workhorse)",
                        onSelectModel = {
                            val nextOverride = it.takeIf(String::isNotBlank)
                            val nextResolved = resolveSwarmModels(config.copy(workerModelOverrideId = nextOverride), availableModels, activeChatModelId)
                            val nextWorker = availableModels.firstOrNull { m -> m.id == nextResolved.nonSearchWorkerModelId }
                            onUpdateConfig(config.copy(
                                workerModelOverrideId = nextOverride,
                                workerThinkingTier = normalizeThinkingTierForModel(config.workerThinkingTier, nextWorker),
                                workerThinkingBudgetOverride = if (nextWorker?.supportsThinkingBudget == true && !nextWorker.supportsThinkingLevels) config.workerThinkingBudgetOverride else null,
                                workerTemperatureOverride = if (nextWorker?.supportsSampling == true) config.workerTemperatureOverride else null
                            ))
                        }
                    )
                    if (config.workerModelOverrideId == null) {
                        Surface(
                            shape = ZunoDesignTokens.PillShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                        ) {
                            Text("Auto: $workerDisplayName (Workhorse)", modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (visibility.showWorkerThinkingLevels) {
                        Text("Worker Thinking", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        ThinkingTierStrip(effectiveWorkerThinkingTier, workerVisibleThinkingTiers) {
                            onUpdateConfig(config.copy(workerThinkingTier = it))
                        }
                    } else if (visibility.showWorkerThinkingBudget) {
                        Text("Worker Thinking Budget", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        SwarmPillStrip {
                            resolveThinkingBudgetPresets(effectiveWorkerDescriptor).forEach { (label, budget) ->
                                SwarmPill(label, config.workerThinkingBudgetOverride == budget) {
                                    onUpdateConfig(config.copy(workerThinkingBudgetOverride = budget))
                                }
                            }
                        }
                    }
                    if (visibility.showWorkerSampling) {
                        Text("Worker Temperature", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        SwarmPillStrip {
                            listOf("Auto" to null, "Focused 0.2" to 0.2, "Balanced 0.45" to 0.45, "Creative 0.75" to 0.75, "Wild 1.0" to 1.0).forEach { (label, temp) ->
                                val selected = (temp == null && config.workerTemperatureOverride == null) ||
                                    (temp != null && config.workerTemperatureOverride != null && kotlin.math.abs(config.workerTemperatureOverride - temp) < 0.05)
                                SwarmPill(label, selected) { onUpdateConfig(config.copy(workerTemperatureOverride = temp)) }
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = ZunoDesignTokens.HairlineDivider)
                    ZunoGroupedModelSettingDropdown(
                        label = "Judge Model",
                        selectedModelId = config.judgeModelOverrideId.orEmpty(),
                        models = availableModels.map { it.id to it.displayName },
                        topOption = "" to "Auto (Preset)",
                        onSelectModel = {
                            val nextOverride = it.takeIf(String::isNotBlank)
                            val nextResolved = resolveSwarmModels(config.copy(judgeModelOverrideId = nextOverride), availableModels, activeChatModelId)
                            val nextJudge = availableModels.firstOrNull { m -> m.id == nextResolved.judgeModelId }
                            onUpdateConfig(config.copy(
                                judgeModelOverrideId = nextOverride,
                                judgeThinkingTier = normalizeThinkingTierForModel(config.judgeThinkingTier, nextJudge),
                                judgeThinkingBudgetOverride = if (nextJudge?.supportsThinkingBudget == true && !nextJudge.supportsThinkingLevels) config.judgeThinkingBudgetOverride else null,
                                judgeTemperatureOverride = if (nextJudge?.supportsSampling == true) config.judgeTemperatureOverride else null
                            ))
                        }
                    )
                    if (config.judgeModelOverrideId == null) {
                        Surface(
                            shape = ZunoDesignTokens.PillShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                        ) {
                            Text("Auto: $judgeDisplayName", modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (visibility.showJudgeThinkingLevels) {
                        Text("Judge Thinking", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        ThinkingTierStrip(effectiveJudgeThinkingTier, judgeVisibleThinkingTiers) {
                            onUpdateConfig(config.copy(judgeThinkingTier = it))
                        }
                    } else if (visibility.showJudgeThinkingBudget) {
                        Text("Judge Thinking Budget", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        SwarmPillStrip {
                            resolveThinkingBudgetPresets(judgeDescriptor).forEach { (label, budget) ->
                                SwarmPill(label, config.judgeThinkingBudgetOverride == budget) {
                                    onUpdateConfig(config.copy(judgeThinkingBudgetOverride = budget))
                                }
                            }
                        }
                    }
                    if (visibility.showJudgeSampling) {
                        Text("Judge Temperature", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        SwarmPillStrip {
                            listOf("Auto" to null, "Focused 0.2" to 0.2, "Balanced 0.45" to 0.45, "Creative 0.75" to 0.75, "Wild 1.0" to 1.0).forEach { (label, temp) ->
                                val selected = (temp == null && config.judgeTemperatureOverride == null) ||
                                    (temp != null && config.judgeTemperatureOverride != null && kotlin.math.abs(config.judgeTemperatureOverride - temp) < 0.05)
                                SwarmPill(label, selected) { onUpdateConfig(config.copy(judgeTemperatureOverride = temp)) }
                            }
                        }
                    }
                }

                SettingsSection("Parallelism & Quota Guardrails", Icons.Rounded.Hub) {
                    Text("Max Parallel Lanes", style = MaterialTheme.typography.labelMedium.tabularNums(), fontWeight = FontWeight.SemiBold)
                    SwarmPillStrip {
                        SwarmPill("Auto", config.manualConcurrencyCap == null) {
                            onUpdateConfig(config.copy(manualConcurrencyCap = null))
                        }
                        (1..MAX_MANUAL_CONCURRENCY_CAP).forEach { count ->
                            SwarmPill(count.toString(), config.manualConcurrencyCap == count) {
                                onUpdateConfig(config.copy(manualConcurrencyCap = count))
                            }
                        }
                    }
                    Text("Call Budget per Run", style = MaterialTheme.typography.labelMedium.tabularNums(), fontWeight = FontWeight.SemiBold)
                    SwarmPillStrip {
                        listOf(6 to "Light (6)", 12 to "Standard (12)", 20 to "Beast (20)", 30 to "Ultra (30)").forEach { (calls, label) ->
                            SwarmPill(label, config.maxCallsPerRun == calls) {
                                onUpdateConfig(config.copy(maxCallsPerRun = calls))
                            }
                        }
                    }
                    val reservePercent = (config.reserveFraction.coerceIn(0.0, 0.9) * 100.0 + 0.5).toInt()
                    val reserveHeading = if (reservePercent == 0) "Chat Quota Reserve (Off)" else "Chat Quota Reserve ($reservePercent%)"
                    Text(reserveHeading, style = MaterialTheme.typography.labelMedium.tabularNums(), fontWeight = FontWeight.SemiBold)
                    SwarmPillStrip {
                        listOf(
                            "Off (0%)" to 0.0,
                            "10%" to 0.10,
                            "15%" to 0.15,
                            "25%" to 0.25
                        ).forEach { (label, fraction) ->
                            SwarmPill(label, kotlin.math.abs(config.reserveFraction - fraction) < 0.005) {
                                onUpdateConfig(config.copy(reserveFraction = fraction))
                            }
                        }
                    }
                    SwarmPillStrip {
                        SwarmPill("Soft (Recommended)", config.reserveMode == SwarmReserveMode.SOFT) {
                            onUpdateConfig(config.copy(reserveMode = SwarmReserveMode.SOFT))
                        }
                        SwarmPill(
                            if (reservePercent == 0) "Strict (Lock 15%)" else "Strict (Lock $reservePercent%)",
                            config.reserveMode == SwarmReserveMode.STRICT
                        ) {
                            val strictFraction = if (config.reserveFraction <= 0.0) 0.15 else config.reserveFraction
                            onUpdateConfig(config.copy(reserveMode = SwarmReserveMode.STRICT, reserveFraction = strictFraction))
                        }
                    }
                    Text(
                        when {
                            reservePercent == 0 -> "Chat quota reserve is off; Swarm can use 100% of available daily quota."
                            config.reserveMode == SwarmReserveMode.SOFT ->
                                "Prefer preserving $reservePercent% for Chat; Swarm may borrow it when needed."
                            else ->
                                "Keep $reservePercent% of available quota locked for Chat during Swarm runs."
                        },
                        style = MaterialTheme.typography.bodySmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = ZunoDesignTokens.HairlineDivider)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Adaptive Turbo Hedge", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Race slow lanes on spare keys outside Chat Reserve; cancels the slower request immediately.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.turboHedgeEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(turboHedgeEnabled = it)) })
                    }
                }

                val hasCustomFineTuning = config.workerOutputLengthTier != SwarmOutputLengthTier.AUTO ||
                    config.judgeOutputLengthTier != SwarmOutputLengthTier.AUTO ||
                    config.deepResearchAngleCountOverride != null ||
                    !config.deepResearchVerificationEnabled ||
                    config.bestOfNContestantCountOverride != null
                SettingsSection(
                    title = "Output & Depth Fine-Tuning",
                    icon = Icons.Rounded.Tune,
                    subtitle = if (hasCustomFineTuning) "Custom overrides active" else "Auto defaults · tap to customize"
                ) {
                    Surface(
                        onClick = { showFineTuning = !showFineTuning },
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = ZunoDesignTokens.PillShape,
                        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (showFineTuning) "Hide fine-tuning controls" else "Show fine-tuning controls",
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            Icon(if (showFineTuning) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    AnimatedVisibility(visible = showFineTuning) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Worker Output Length", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            SwarmPillStrip {
                                SwarmOutputLengthTier.values().forEach { tier ->
                                    val label = when (tier) {
                                        SwarmOutputLengthTier.AUTO -> "Auto"
                                        SwarmOutputLengthTier.COMPACT -> "Compact"
                                        SwarmOutputLengthTier.STANDARD -> "Standard"
                                        SwarmOutputLengthTier.LONG -> "Long"
                                        SwarmOutputLengthTier.MAX -> "Max"
                                    }
                                    SwarmPill(label, config.workerOutputLengthTier == tier) {
                                        onUpdateConfig(config.copy(workerOutputLengthTier = tier))
                                    }
                                }
                            }
                            Text("Judge Output Length", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            SwarmPillStrip {
                                SwarmOutputLengthTier.values().forEach { tier ->
                                    val label = when (tier) {
                                        SwarmOutputLengthTier.AUTO -> "Auto"
                                        SwarmOutputLengthTier.COMPACT -> "Compact"
                                        SwarmOutputLengthTier.STANDARD -> "Standard"
                                        SwarmOutputLengthTier.LONG -> "Long"
                                        SwarmOutputLengthTier.MAX -> "Max"
                                    }
                                    SwarmPill(label, config.judgeOutputLengthTier == tier) {
                                        onUpdateConfig(config.copy(judgeOutputLengthTier = tier))
                                    }
                                }
                            }
                            Text("Deep Analysis Angles", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            SwarmPillStrip {
                                SwarmPill("Auto", config.deepResearchAngleCountOverride == null) {
                                    onUpdateConfig(config.copy(deepResearchAngleCountOverride = null))
                                }
                                (2..6).forEach { count ->
                                    SwarmPill(count.toString(), config.deepResearchAngleCountOverride == count) {
                                        onUpdateConfig(config.copy(deepResearchAngleCountOverride = count))
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Gap Check & Follow-Up Verification", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Run a second verification pass when gaps are detected; turn off to save calls.",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = config.deepResearchVerificationEnabled,
                                    onCheckedChange = { onUpdateConfig(config.copy(deepResearchVerificationEnabled = it)) })
                            }
                            Text("Best-of-N Solvers", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            SwarmPillStrip {
                                SwarmPill("Auto", config.bestOfNContestantCountOverride == null) {
                                    onUpdateConfig(config.copy(bestOfNContestantCountOverride = null))
                                }
                                (2..4).forEach { count ->
                                    SwarmPill(count.toString(), config.bestOfNContestantCountOverride == count) {
                                        onUpdateConfig(config.copy(bestOfNContestantCountOverride = count))
                                    }
                                }
                            }
                        }
                    }
                }

                if (visibility.showJudgeOutputStyle) {
                    SettingsSection(
                        title = "Judge Output Style",
                    icon = Icons.Rounded.EditNote,
                    subtitle = "Kitchen vs Dining Room · isolated workers, styled final judge"
                ) {
                    SwarmPillStrip {
                        SwarmPill("Clean Neutral", config.judgeStyleMode == SwarmJudgeStyleMode.CLEAN_NEUTRAL) {
                            onUpdateConfig(config.copy(judgeStyleMode = SwarmJudgeStyleMode.CLEAN_NEUTRAL))
                        }
                        SwarmPill("Custom Agent", config.judgeStyleMode == SwarmJudgeStyleMode.CUSTOM_AGENT) {
                            onUpdateConfig(config.copy(judgeStyleMode = SwarmJudgeStyleMode.CUSTOM_AGENT))
                        }
                        SwarmPill("Borrow Chat Style", config.judgeStyleMode == SwarmJudgeStyleMode.BORROW_CHAT_STYLE) {
                            onUpdateConfig(config.copy(judgeStyleMode = SwarmJudgeStyleMode.BORROW_CHAT_STYLE))
                        }
                    }
                    Text("Workers always run in an isolated clean room without chat system prompts.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedVisibility(visible = config.judgeStyleMode == SwarmJudgeStyleMode.CUSTOM_AGENT) {
                        OutlinedTextField(
                            value = config.customJudgeInstruction,
                            onValueChange = { onUpdateConfig(config.copy(customJudgeInstruction = it.take(SWARM_MAX_CUSTOM_JUDGE_INSTRUCTION_CHARS))) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Custom Judge Instruction") },
                            placeholder = { Text("e.g., Answer in concise Arabic bullet points with an executive summary first") },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                            colors = zunoOutlinedTextFieldColors(),
                            supportingText = {
                                Text(
                                    "${config.customJudgeInstruction.length} /$SWARM_MAX_CUSTOM_JUDGE_INSTRUCTION_CHARS",
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = if (config.customJudgeInstruction.length >= SWARM_MAX_CUSTOM_JUDGE_INSTRUCTION_CHARS) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            minLines = 3,
                            maxLines = 7,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                }

                if (visibility.showSafetySettings) {
                    SettingsSection("Safety Settings", Icons.Rounded.Shield) {
                        if (visibility.safetyScopeHint != null) {
                            Text(visibility.safetyScopeHint, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    Text("Safety Mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    SwarmPillStrip {
                        SwarmPill("Match Chat Safety", config.safetyMode == SwarmSafetyMode.MATCH_CHAT) {
                            onUpdateConfig(config.copy(safetyMode = SwarmSafetyMode.MATCH_CHAT))
                        }
                        SwarmPill("Custom Agent Safety", config.safetyMode == SwarmSafetyMode.CUSTOM) {
                            onUpdateConfig(config.copy(safetyMode = SwarmSafetyMode.CUSTOM))
                        }
                    }
                    AnimatedVisibility(visible = config.safetyMode == SwarmSafetyMode.CUSTOM) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ZunoSafetyCatalog.categories.forEach { category ->
                                ZunoSafetyDropdown(
                                    label = category.label,
                                    selectedThresholdKey = safetyMap[category.key] ?: "HARM_BLOCK_THRESHOLD_UNSPECIFIED",
                                    onSelectThreshold = { selected ->
                                        val updated = safetyMap.toMutableMap()
                                        if (selected == "HARM_BLOCK_THRESHOLD_UNSPECIFIED") updated.remove(category.key)
                                        else updated[category.key] = selected
                                        onUpdateCustomSafetySettings(updated.map { (key, threshold) -> ModelSafetySetting(key, threshold) })
                                    }
                                )
                            }
                            Text("Less restrictive settings may be subject to Google review or project restrictions.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                }

                SettingsSection("Workflow", Icons.Rounded.AltRoute) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Review Plan Before Launch", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Pause Deep Analysis after Wave 1 to edit, trim, or add angles before workers run.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.requirePlanApproval,
                            onCheckedChange = { onUpdateConfig(config.copy(requirePlanApproval = it)) })
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = ZunoDesignTokens.HairlineDivider)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Include Recent Chat Context", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Share recent chat turns for continuity, or turn off for clean isolated runs.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.includeRecentChatContext,
                            onCheckedChange = { onUpdateConfig(config.copy(includeRecentChatContext = it)) })
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = ZunoDesignTokens.HairlineDivider)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("One-Shot Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Return to Chat automatically after each Swarm run",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.oneShotReturnToChat,
                            onCheckedChange = { onUpdateConfig(config.copy(oneShotReturnToChat = it)) })
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = ZunoDesignTokens.HairlineDivider)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Background Swarm Run", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Keep long runs alive with a live progress notification and Stop action when switching apps or locking the screen.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.backgroundRunServiceEnabled,
                            onCheckedChange = { enabled ->
                                if (onToggleBackgroundRunService != null) onToggleBackgroundRunService(enabled)
                                else onUpdateConfig(config.copy(backgroundRunServiceEnabled = enabled))
                            })
                    }
                    if (!notificationPermissionWarning.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = notificationPermissionWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (onOpenNotificationSettings != null) {
                                    TextButton(
                                        onClick = onOpenNotificationSettings,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "Open Notification Settings",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ZunoBottomSheetStickyFooter {
                Text("Changes save automatically", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset Defaults")
                    }
                    ZunoPrimaryButton(text = "Done", onClick = onDismiss)
                }
            }
        }
    }

    if (showResetConfirm) {
        com.ahmedbadr.myai.ZunoAlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = "Reset Agent Swarm defaults?",
            icon = Icons.Rounded.RestartAlt,
            isDestructive = true,
            text = { Text("Presets, overrides, and custom Agent safety settings will revert to defaults. Your saved Custom Squads will be preserved.") },
            confirmButton = {
                com.ahmedbadr.myai.ZunoDialogDestructiveButton("Reset") {
                    showResetConfirm = false
                    onResetDefaults()
                }
            },
            dismissButton = { com.ahmedbadr.myai.ZunoDialogCancelButton { showResetConfirm = false } }
        )
    }
}

@Composable
internal fun SettingsSection(
    title: String,
    icon: ImageVector,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ZunoCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalSpacing = 12.dp,
        content = {
            ZunoSectionHeader(
                icon = icon,
                title = title,
                subtitle = subtitle,
                iconTint = ZunoDesignTokens.AgentAccent,
                iconContainerColor = ZunoDesignTokens.AgentAccentContainer
            )
            content(this)
        }
    )
}

@Composable
internal fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    SettingsSection(title, Icons.Rounded.AutoAwesome, content = content)
}

@Composable
internal fun SwarmPillStrip(content: @Composable RowScope.() -> Unit) {
    val scrollState = rememberScrollState()
    val fadeColor = MaterialTheme.colorScheme.surfaceContainer
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) { content(this) }
        if (scrollState.canScrollBackward) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart).width(16.dp).height(36.dp)
                    .background(Brush.horizontalGradient(listOf(fadeColor, Color.Transparent)))
            )
        }
        if (scrollState.canScrollForward) {
            Box(
                modifier = Modifier.align(Alignment.CenterEnd).width(16.dp).height(36.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, fadeColor)))
            )
        }
    }
}

@Composable
internal fun SwarmPill(label: String, selected: Boolean, onClick: () -> Unit) {
    ZunoSelectablePill(
        label = label,
        selected = selected,
        onClick = onClick,
        accentColor = ZunoDesignTokens.AgentAccent
    )
}

@Composable
internal fun ThinkingTierStrip(
    selected: SwarmThinkingTier,
    visibleTiers: List<SwarmThinkingTier>,
    onSelect: (SwarmThinkingTier) -> Unit
) {
    SwarmPillStrip {
        visibleTiers.forEach { tier ->
            SwarmPill(
                when (tier) {
                    SwarmThinkingTier.AUTO -> "Auto"
                    SwarmThinkingTier.MINIMAL -> "Minimal"
                    SwarmThinkingTier.LOW -> "Low"
                    SwarmThinkingTier.MEDIUM -> "Medium"
                    SwarmThinkingTier.HIGH -> "High"
                    SwarmThinkingTier.XHIGH -> "XHigh"
                },
                selected == tier
            ) { onSelect(tier) }
        }
    }
}
