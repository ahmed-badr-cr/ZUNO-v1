package com.ahmedbadr.myai

import com.ahmedbadr.myai.ui.components.ZunoSecondaryButton
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedContent
import com.ahmedbadr.myai.ui.theme.tabularNums
import com.ahmedbadr.myai.ui.theme.ZunoMotionTokens
import com.ahmedbadr.myai.ui.components.ZunoTonalIconButton
import com.ahmedbadr.myai.ui.components.ZunoIconButton
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.unit.DpOffset
import com.ahmedbadr.myai.gemini.VoiceStatus

import androidx.compose.material.icons.rounded.ArrowDownward

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.animation.core.animateFloatAsState

import androidx.compose.animation.Crossfade

import androidx.compose.foundation.BorderStroke
import com.ahmedbadr.myai.gemini.formatCompactTokenCount
import com.ahmedbadr.myai.gemini.TokenBudgetSeverity
import com.ahmedbadr.myai.gemini.PreFlightTokenState
import androidx.compose.ui.draw.clip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import com.ahmedbadr.myai.swarm.CustomSquad
import com.ahmedbadr.myai.swarm.CustomSquadPattern
import com.ahmedbadr.myai.swarm.SwarmConfig
import com.ahmedbadr.myai.swarm.SwarmExtractedDocument
import com.ahmedbadr.myai.swarm.SwarmMapReducePlan
import com.ahmedbadr.myai.swarm.MAX_AGENT_DOCUMENTS
import com.ahmedbadr.myai.swarm.SwarmPreFlightEstimate
import com.ahmedbadr.myai.swarm.SwarmPreset
import com.ahmedbadr.myai.swarm.SwarmRecipe
import com.ahmedbadr.myai.swarm.SWARM_PRESET_DISPLAY_ORDER
import com.ahmedbadr.myai.swarm.swarmPresetVisuals
import com.ahmedbadr.myai.swarm.WorkspaceWorld
import com.ahmedbadr.myai.ui.components.ZunoElevatedDropdownMenu
import com.ahmedbadr.myai.ui.components.ZunoGroupedModelDropdownMenu
import androidx.compose.foundation.layout.widthIn
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens

internal fun resolveAgentComposerPlaceholder(recipe: SwarmRecipe, activeSquadName: String?): String = when (recipe) {
    SwarmRecipe.DEEP_RESEARCH -> "Ask Deep Analysis..."
    SwarmRecipe.WAR_ROOM -> "Stress-test in War Room..."
    SwarmRecipe.BEST_OF_N -> "Compare answers in Best-of-N..."
    SwarmRecipe.CUSTOM_SQUAD -> activeSquadName?.trim()?.takeIf { it.isNotEmpty() }?.let { "Ask $it..." } ?: "Ask your squad..."
    SwarmRecipe.MAP_REDUCE -> "Ask about your attached documents..."
}

internal const val ADAPTIVE_WIDE_PHONE_THRESHOLD_DP = 460

internal fun resolveAdaptiveSquadChipMaxChars(screenWidthDp: Int): Int =
    if (screenWidthDp >= ADAPTIVE_WIDE_PHONE_THRESHOLD_DP) 18 else 11

internal fun resolveAdaptiveDocumentChipMaxWidthDp(screenWidthDp: Int): Int =
    if (screenWidthDp >= ADAPTIVE_WIDE_PHONE_THRESHOLD_DP) 220 else 140

internal fun abbreviateSquadChipLabel(squadName: String?, maxChars: Int = 11): String {
    val clean = squadName?.trim().orEmpty()
    if (clean.isEmpty()) return "Squads"
    if (clean.length <= maxChars) return clean
    return clean.take((maxChars - 1).coerceAtLeast(1)).trimEnd() + "…"
}

internal fun formatAgentTopBarTelemetry(estimate: SwarmPreFlightEstimate): String {
    if (estimate.readyKeysCount <= 0) return "No keys ready"
    return "~${estimate.estimatedCalls} calls · ${estimate.maxParallelLanes}x · ${estimate.readyKeysCount} keys"
}

internal fun calculateWelcomeHeroSizeDp(maxWidthDp: Int, maxHeightDp: Int, isLiveVoiceActive: Boolean): Int {
    val heightTarget = (maxHeightDp * if (isLiveVoiceActive) 0.34f else 0.30f).toInt()
    val widthTarget = (maxWidthDp * if (isLiveVoiceActive) 0.56f else 0.48f).toInt()
    val minDp = if (isLiveVoiceActive) 148 else 136
    val maxDp = if (isLiveVoiceActive) 256 else 244
    return minOf(heightTarget, widthTarget).coerceIn(minDp, maxDp)
}

@Composable
internal fun ZunoWorldAmbientBackdrop(isAgentWorld: Boolean, modifier: Modifier = Modifier) {
    val accent by animateColorAsState(
        targetValue = if (isAgentWorld) ZunoDesignTokens.AgentAccent else ZunoDesignTokens.ChatAccent,
        animationSpec = tween(durationMillis = ZunoMotionTokens.StandardMs),
        label = "worldAmbientBackdropColor"
    )
    Box(modifier.fillMaxSize().drawBehind {
        val glowHeight = 156.dp.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.08f), accent.copy(alpha = 0.03f), Color.Transparent),
                startY = 0f, endY = glowHeight
            ),
            size = androidx.compose.ui.geometry.Size(size.width, glowHeight)
        )
    })
}

@Composable
internal fun ZunoTopBarBottomFade(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier.fillMaxWidth(), color = ZunoDesignTokens.HairlineDivider)
}

@Composable
internal fun ZunoAnimatedSearchSlot(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible, enter = expandVertically(tween(180)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(150)) + fadeOut(tween(150))) { content() }
}

@Composable
internal fun ZunoAnimatedBannerSlot(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible, enter = expandVertically(tween(180)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(150)) + fadeOut(tween(150))) { content() }
}

internal data class SwarmComposerUiState(
    internal val world: WorkspaceWorld = WorkspaceWorld.CHAT,
    internal val canToggleWorld: Boolean = true,
    internal val onSelectWorld: (WorkspaceWorld) -> Unit = {},
    internal val config: SwarmConfig = SwarmConfig(),
    internal val onSelectRecipe: (SwarmRecipe) -> Unit = {},
    internal val onToggleRequirePlanApproval: () -> Unit = {},
    internal val onCyclePreset: () -> Unit = {},
    internal val onOpenAgentSettings: () -> Unit = {},
    internal val selectedCustomSquadName: String? = null,
    internal val onOpenCustomSquads: () -> Unit = {},
    internal val preFlightEstimate: SwarmPreFlightEstimate = SwarmPreFlightEstimate(0, 1, 2, 0),
    internal val isSwarmRunning: Boolean = false,
    internal val canLaunchSwarm: Boolean = false,
    internal val onLaunchOrStopSwarm: () -> Unit = {},
    internal val attachedDocuments: List<SwarmExtractedDocument> = emptyList<SwarmExtractedDocument>(),
    internal val isExtractingDocument: Boolean = false,
    internal val documentIntakeError: String? = null,
    internal val mapReducePlan: SwarmMapReducePlan? = null,
    internal val onAttachDocuments: () -> Unit = {},
    internal val onRemoveAttachedDocument: (String) -> Unit = {},
    internal val onClearAttachedDocuments: () -> Unit = {},
    internal val onDismissDocumentError: () -> Unit = {},
    internal val readinessBlockingReason: String? = null,
    internal val onOpenApiPoolSettings: () -> Unit = {}
)

@Composable
private fun PulsingStatusDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "topBarLiveStatusPulse")
    val scale by transition.animateFloat(0.85f, 1.35f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "topBarLiveStatusScale")
    val alpha by transition.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "topBarLiveStatusAlpha")
    Surface(Modifier.size(6.dp).graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }, shape = CircleShape, color = color) {}
}

@Composable
internal fun ChatTopBar(
    selectedModelId: String,
    modelMenuExpanded: Boolean,
    onModelMenuExpandedChange: (Boolean) -> Unit = {},
    onSelectModel: (String) -> Unit,
    accountStatus: String = "",
    isStreaming: Boolean,
    hasAccount: Boolean,
    controlsEnabled: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    showNewChatAction: Boolean = false,
    onNewChat: () -> Unit = {},
    showInChatSearchAction: Boolean = false,
    inChatSearchActive: Boolean = false,
    onToggleInChatSearch: () -> Unit = {},
    showNoAccountWarning: Boolean = !hasAccount,
    isAgentWorld: Boolean = false,
    isSwarmRunning: Boolean = false,
    swarmPreset: SwarmPreset = SwarmPreset.BALANCED,
    onSelectSwarmPreset: (SwarmPreset) -> Unit = {},
    swarmPreFlightEstimate: SwarmPreFlightEstimate? = null,
    onPresetMenuExpandedChange: (Boolean) -> Unit = {},
    onOpenApiPoolSettings: () -> Unit = onOpenSettings
) {
    var presetMenuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(isAgentWorld) {
        if (!isAgentWorld && presetMenuExpanded) { presetMenuExpanded = false; onPresetMenuExpandedChange(false) }
    }
    DisposableEffect(Unit) { onDispose { onModelMenuExpandedChange(false); onPresetMenuExpandedChange(false) } }
    val selectedModel = ModelCapabilityRegistry.find(selectedModelId)
    val isActivelyRunning = isStreaming || isSwarmRunning
    val worldAccent = if (isAgentWorld) ZunoDesignTokens.AgentAccent else ZunoDesignTokens.ChatAccent
    val statusColor = when {
        isActivelyRunning -> ZunoDesignTokens.StatusLive
        showNoAccountWarning -> MaterialTheme.colorScheme.error
        else -> ZunoDesignTokens.StatusSuccess
    }
    val modelChevronRotation by animateFloatAsState(if (modelMenuExpanded) 180f else 0f, tween(160), label = "modelMenuChevronRotation")
    val presetChevronRotation by animateFloatAsState(if (presetMenuExpanded) 180f else 0f, tween(160), label = "presetMenuChevronRotation")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ZunoIconButton(onClick = onOpenDrawer, icon = Icons.Rounded.Menu, contentDescription = "Open navigation drawer",
            enabled = controlsEnabled, containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            borderColor = ZunoDesignTokens.SubtleBorder, size = 40.dp, iconSize = 20.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ZUNO", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                if (isAgentWorld) Surface(shape = ZunoDesignTokens.PillShape, color = ZunoDesignTokens.AgentAccentContainer,
                    border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)) {
                    Text("AGENT", Modifier.padding(horizontal = 7.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold, color = ZunoDesignTokens.AgentAccent)
                }
                if (isActivelyRunning) PulsingStatusDot(statusColor)
                else Surface(Modifier.size(6.dp), shape = CircleShape, color = statusColor) {}
                when {
                    isSwarmRunning -> Text("Running...", style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.StatusLive, maxLines = 1)
                    isStreaming -> Text("Streaming...", style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.StatusLive, maxLines = 1)
                    showNoAccountWarning -> Text("No API key", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, maxLines = 1)
                }
            }
            AnimatedContent(targetState = isAgentWorld, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) }, label = "topBarWorldSlot") { agentMode ->
                if (!agentMode) {
                    Box {
                        Surface(Modifier.clip(ZunoDesignTokens.PillShape).clickable(enabled = controlsEnabled) { onModelMenuExpandedChange(true) },
                            shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
                            Row(Modifier.defaultMinSize(minHeight = 32.dp).padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(selectedModel?.displayName ?: selectedModelId, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.Rounded.KeyboardArrowDown, "Choose chat model", Modifier.size(16.dp).rotate(modelChevronRotation),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        ZunoGroupedModelDropdownMenu(expanded = modelMenuExpanded, onDismissRequest = { onModelMenuExpandedChange(false) },
                            selectedModelId = selectedModelId, models = ModelCapabilityRegistry.chatModels.map { it.id to it.displayName }, onSelectModel = onSelectModel)
                    }
                } else {
                    val presetVisuals = swarmPresetVisuals(swarmPreset)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box {
                            Surface(Modifier.minimumInteractiveComponentSize().clip(ZunoDesignTokens.PillShape).clickable(enabled = controlsEnabled) {
                                presetMenuExpanded = true; onPresetMenuExpandedChange(true)
                            }, shape = ZunoDesignTokens.PillShape, color = presetVisuals.accentColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, presetVisuals.accentColor.copy(alpha = 0.72f))) {
                                Row(Modifier.defaultMinSize(minHeight = 32.dp).padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(presetVisuals.icon, null, Modifier.size(14.dp), tint = presetVisuals.accentColor)
                                    Text(presetVisuals.label.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                        color = presetVisuals.accentColor, maxLines = 1)
                                    Icon(Icons.Rounded.KeyboardArrowDown, "Choose agent power tier", Modifier.size(16.dp).rotate(presetChevronRotation),
                                        tint = presetVisuals.accentColor.copy(alpha = 0.9f))
                                }
                            }
                            ZunoElevatedDropdownMenu(expanded = presetMenuExpanded,
                                onDismissRequest = { presetMenuExpanded = false; onPresetMenuExpandedChange(false) },
                                modifier = Modifier.widthIn(min = 248.dp, max = 300.dp)) {
                                SWARM_PRESET_DISPLAY_ORDER.forEach { preset ->
                                    val visuals = swarmPresetVisuals(preset); val selected = preset == swarmPreset
                                    DropdownMenuItem(text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(visuals.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                                                color = if (selected) visuals.accentColor else MaterialTheme.colorScheme.onSurface)
                                            Text(visuals.autoPolicyCaption, style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                        }
                                    }, onClick = { presetMenuExpanded = false; onPresetMenuExpandedChange(false); onSelectSwarmPreset(preset) },
                                        leadingIcon = { Icon(visuals.icon, null, Modifier.size(18.dp), tint = visuals.accentColor) },
                                        trailingIcon = if (selected) ({ Icon(Icons.Rounded.Check, null) }) else null)
                                }
                            }
                        }
                        swarmPreFlightEstimate?.let { estimate ->
                            val isZeroKeys = estimate.readyKeysCount <= 0
                            val telemetryText = "· " + formatAgentTopBarTelemetry(estimate)
                            if (isZeroKeys) {
                                Surface(
                                    onClick = onOpenApiPoolSettings,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    shape = ZunoDesignTokens.PillShape,
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        telemetryText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    telemetryText,
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showInChatSearchAction) {
            if (inChatSearchActive) ZunoTonalIconButton(onClick = onToggleInChatSearch, icon = Icons.Rounded.Search,
                contentDescription = "Search in chat", enabled = controlsEnabled, accentColor = worldAccent, size = 40.dp, iconSize = 20.dp)
            else ZunoIconButton(onClick = onToggleInChatSearch, icon = Icons.Rounded.Search, contentDescription = "Search in chat",
                enabled = controlsEnabled, containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = ZunoDesignTokens.SubtleBorder, size = 40.dp, iconSize = 20.dp)
        }
        if (showNewChatAction) ZunoTonalIconButton(onClick = onNewChat, icon = Icons.Rounded.Add, contentDescription = "New chat",
            enabled = controlsEnabled, accentColor = worldAccent, size = 40.dp, iconSize = 20.dp)
        ZunoIconButton(onClick = onOpenSettings, icon = Icons.Rounded.Settings, contentDescription = "Open settings",
            enabled = controlsEnabled, containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            borderColor = ZunoDesignTokens.SubtleBorder, size = 40.dp, iconSize = 20.dp)
    }
}

@Composable
internal fun InChatSearchBar(query: String, onQueryChange: (String) -> Unit, matchCount: Int, activeMatchIndex: Int,
    onPrevious: () -> Unit, onNext: () -> Unit, onClose: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.Search, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(Modifier.weight(1f).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text("Find in this chat...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BasicTextField(value = query, onValueChange = onQueryChange, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, textDirection = TextDirection.Content),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary))
            }
            if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }, modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)) {
                Surface(Modifier.size(18.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, "Clear search query", Modifier.size(12.dp)) }
                }
            }
            if (query.isNotBlank()) Surface(shape = ZunoDesignTokens.PillShape,
                color = if (matchCount == 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerHighest) {
                Text(if (matchCount == 0) "0/0" else "${activeMatchIndex + 1}/$matchCount",
                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = if (matchCount == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onPrevious, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp), enabled = matchCount > 0) {
                Icon(Icons.Rounded.KeyboardArrowUp, "Previous match", Modifier.size(20.dp))
            }
            IconButton(onClick = onNext, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp), enabled = matchCount > 0) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Next match", Modifier.size(20.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                Icon(Icons.Rounded.Close, "Close search", Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun NoApiAccountCard(enabled: Boolean, onOpenSettings: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = ZunoDesignTokens.ChatAccentContainer, border = BorderStroke(1.dp, ZunoDesignTokens.ChatAccentBorder)) {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.padding(10.dp), tint = ZunoDesignTokens.ChatAccent)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Add a Gemini API key to get started", style = MaterialTheme.typography.titleSmall)
                Text("Open Settings to add an API account and choose a model.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ZunoPrimaryButton(text = "Open Settings", enabled = enabled, onClick = onOpenSettings)
            }
        }
    }
}

@Composable
internal fun InterruptedResponseCard(enabled: Boolean, onRetry: () -> Unit,
    subtitle: String = "The last reply was not completed. Retry the saved message without duplicating it.",
    title: String = "Response interrupted",
    buttonText: String = "Retry",
    disabledHint: String? = null) {
    Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!enabled && !disabledHint.isNullOrBlank()) {
                    Text(disabledHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
            ZunoPrimaryButton(text = buttonText, enabled = enabled, onClick = onRetry,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun LiveVoiceHeroOrb(robotSize: Dp, liveVoiceStatus: VoiceStatus) {
    val auraColor = when (liveVoiceStatus) {
        VoiceStatus.CONNECTING, VoiceStatus.LISTENING -> ZunoDesignTokens.ChatAccent
        VoiceStatus.SPEAKING -> ZunoDesignTokens.AgentAccent
        VoiceStatus.MUTED -> MaterialTheme.colorScheme.error
        VoiceStatus.STOPPING, VoiceStatus.STOPPED -> ZunoDesignTokens.ChatAccent
    }
    val outerAuraColor = if (liveVoiceStatus == VoiceStatus.SPEAKING) ZunoDesignTokens.ChatAccent else auraColor
    val pulseStart = when (liveVoiceStatus) {
        VoiceStatus.CONNECTING, VoiceStatus.SPEAKING -> 0.94f
        VoiceStatus.LISTENING -> 0.98f
        VoiceStatus.MUTED, VoiceStatus.STOPPING, VoiceStatus.STOPPED -> 1f
    }
    val pulseEnd = when (liveVoiceStatus) {
        VoiceStatus.CONNECTING, VoiceStatus.SPEAKING -> 1.06f
        VoiceStatus.LISTENING -> 1.02f
        VoiceStatus.MUTED, VoiceStatus.STOPPING, VoiceStatus.STOPPED -> 1f
    }
    val pulseDuration = if (liveVoiceStatus == VoiceStatus.SPEAKING) 560 else 1_800
    val auraAlpha by animateFloatAsState(targetValue = when (liveVoiceStatus) {
        VoiceStatus.CONNECTING -> 0.62f
        VoiceStatus.LISTENING -> 0.46f
        VoiceStatus.SPEAKING -> 0.78f
        VoiceStatus.MUTED -> 0.24f
        VoiceStatus.STOPPING, VoiceStatus.STOPPED -> 0f
    }, animationSpec = tween(ZunoMotionTokens.StandardMs), label = "liveVoiceAuraAlpha")
    val auraTransition = rememberInfiniteTransition(label = "liveVoiceAura")
    val auraPulse by auraTransition.animateFloat(initialValue = pulseStart, targetValue = pulseEnd,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = pulseDuration), repeatMode = RepeatMode.Reverse),
        label = "liveVoiceAuraPulse")
    Box(Modifier.size(robotSize + 36.dp), contentAlignment = Alignment.Center) {
        Surface(Modifier.size(robotSize + 28.dp).graphicsLayer { scaleX = auraPulse; scaleY = auraPulse; alpha = auraAlpha },
            shape = CircleShape, color = Color.Transparent,
            border = BorderStroke(1.5.dp, outerAuraColor.copy(alpha = if (liveVoiceStatus == VoiceStatus.MUTED) 0.45f else 0.72f))) {}
        Surface(Modifier.size(robotSize + 10.dp).graphicsLayer { scaleX = auraPulse; scaleY = auraPulse; alpha = auraAlpha * 0.72f },
            shape = CircleShape, color = auraColor.copy(alpha = 0.045f),
            border = BorderStroke(2.dp, (if (liveVoiceStatus == VoiceStatus.MUTED) MaterialTheme.colorScheme.error else auraColor)
                .copy(alpha = if (liveVoiceStatus == VoiceStatus.MUTED) 0.22f else 0.42f))) {}
        Image(painter = painterResource(id = R.drawable.zuno_robot_mark), contentDescription = "ZUNO AI assistant",
            modifier = Modifier.size(robotSize).clip(CircleShape), contentScale = ContentScale.Fit)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatWelcomeEmptyState(
    modifier: Modifier = Modifier,
    isLiveVoiceActive: Boolean = false,
    liveVoiceStatus: VoiceStatus = VoiceStatus.STOPPED,
    canStartLiveVoice: Boolean = false,
    canUseAudioToText: Boolean = false,
    supportsUrlContext: Boolean = false,
    canAddImage: Boolean = false,
    onStartLiveVoice: () -> Unit = {},
    onAudioToText: () -> Unit = {},
    onAnalyzeUrl: () -> Unit = {},
    onAddImage: () -> Unit = {},
    isAgentWorld: Boolean = false,
    activeAgentRecipe: SwarmRecipe = SwarmRecipe.DEEP_RESEARCH,
    activeCustomSquad: CustomSquad? = null
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val targetRobotSize = calculateWelcomeHeroSizeDp(maxWidth.value.toInt(), maxHeight.value.toInt(), isLiveVoiceActive).dp
        val robotSize by animateDpAsState(targetValue = targetRobotSize,
            animationSpec = tween(ZunoMotionTokens.StandardMs), label = "welcomeRobotSize")
        val heroMode = when { isLiveVoiceActive -> "live"; isAgentWorld -> "agent"; else -> "chat" }
        val statusCaption = when (liveVoiceStatus) {
            VoiceStatus.CONNECTING -> "Connecting live voice..."
            VoiceStatus.LISTENING -> "Listening..."
            VoiceStatus.SPEAKING -> "ZUNO is speaking..."
            VoiceStatus.MUTED -> "Microphone muted"
            VoiceStatus.STOPPING -> "Ending session..."
            VoiceStatus.STOPPED -> "Live voice ended"
        }
        val hasQuickStarts = canStartLiveVoice || canUseAudioToText || supportsUrlContext || canAddImage
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Crossfade(targetState = heroMode, animationSpec = tween(ZunoMotionTokens.StandardMs), label = "welcomeHeroWorld") { mode ->
                when (mode) {
                    "live" -> LiveVoiceHeroOrb(robotSize = robotSize, liveVoiceStatus = liveVoiceStatus)
                    "agent" -> Box(Modifier.size(robotSize + 36.dp), contentAlignment = Alignment.Center) {
                        Surface(Modifier.size(robotSize + 18.dp), shape = CircleShape,
                            color = ZunoDesignTokens.AgentAccent.copy(alpha = 0.06f),
                            border = BorderStroke(1.5.dp, ZunoDesignTokens.AgentAccent.copy(alpha = 0.22f))) {}
                        Box(Modifier.size(robotSize + 12.dp).background(
                            Brush.radialGradient(listOf(ZunoDesignTokens.AgentAccent.copy(alpha = 0.22f), Color.Transparent)), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.zuno_robot_mark), contentDescription = "ZUNO AI assistant",
                                modifier = Modifier.size(robotSize).clip(CircleShape), contentScale = ContentScale.Fit)
                        }
                        Surface(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp), shape = CircleShape,
                            color = ZunoDesignTokens.AgentAccentContainer, border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)) {
                            Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(6.dp).size(14.dp), tint = ZunoDesignTokens.AgentAccent)
                        }
                    }
                    else -> Box(Modifier.size(robotSize + 36.dp), contentAlignment = Alignment.Center) {
                        Surface(Modifier.size(robotSize + 18.dp), shape = CircleShape,
                            color = ZunoDesignTokens.ChatAccent.copy(alpha = 0.045f),
                            border = BorderStroke(1.5.dp, ZunoDesignTokens.ChatAccent.copy(alpha = 0.16f))) {}
                        Box(Modifier.size(robotSize + 12.dp).background(
                            Brush.radialGradient(listOf(ZunoDesignTokens.ChatAccent.copy(alpha = 0.16f), Color.Transparent)), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.zuno_robot_mark), contentDescription = "ZUNO AI assistant",
                                modifier = Modifier.size(robotSize).clip(CircleShape), contentScale = ContentScale.Fit)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (isAgentWorld && !isLiveVoiceActive) {
                val agentTitle = when (activeAgentRecipe) {
                    SwarmRecipe.WAR_ROOM -> "ZUNO · War Room"
                    SwarmRecipe.DEEP_RESEARCH -> "ZUNO · Deep Analysis"
                    SwarmRecipe.BEST_OF_N -> "ZUNO · Best-of-N"
                    SwarmRecipe.CUSTOM_SQUAD -> activeCustomSquad?.name?.ifBlank { "Custom Squad" } ?: "Custom Squad"
                    SwarmRecipe.MAP_REDUCE -> "ZUNO · Parallel Map-Reduce"
                }
                val agentSubtitle = when (activeAgentRecipe) {
                    SwarmRecipe.WAR_ROOM -> "Stress-test a plan, code, or tough decision from multiple angles"
                    SwarmRecipe.DEEP_RESEARCH -> "Multi-step structured research and deep comparison"
                    SwarmRecipe.BEST_OF_N -> "Generate multiple candidates and synthesize the strongest answer"
                    SwarmRecipe.CUSTOM_SQUAD -> activeCustomSquad?.description?.ifBlank { "Custom multi-agent specialist squad" } ?: "Custom multi-agent specialist squad"
                    SwarmRecipe.MAP_REDUCE -> "Analyze large PDFs, documents, or code dumps in parallel across your API pool"
                }
                if (activeAgentRecipe == SwarmRecipe.CUSTOM_SQUAD) {
                    Surface(shape = ZunoDesignTokens.PillShape, color = ZunoDesignTokens.AgentAccentContainer,
                        border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)) {
                        Text(activeCustomSquad?.badge?.ifBlank { "SQUAD" } ?: "SQUAD",
                            Modifier.padding(horizontal = 9.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold, color = ZunoDesignTokens.AgentAccent)
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text(agentTitle, style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Content), fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(agentSubtitle, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content), color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center)
                if (activeAgentRecipe == SwarmRecipe.CUSTOM_SQUAD && activeCustomSquad != null) {
                    Spacer(Modifier.height(8.dp))
                    val patternLabel = if (activeCustomSquad.pattern == CustomSquadPattern.LEAD_AND_CRITICS) "Lead + Critics" else "Parallel Specialists"
                    Surface(shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text("${activeCustomSquad.members.size} members · $patternLabel",
                            Modifier.padding(horizontal = 9.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Text("Welcome to ZUNO", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(6.dp))
                Text("How can I help you today?", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f))
            }
            if (isLiveVoiceActive) {
                Spacer(Modifier.height(10.dp))
                Text(statusCaption, style = MaterialTheme.typography.labelMedium,
                    color = if (liveVoiceStatus == VoiceStatus.MUTED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.9f))
            } else if (hasQuickStarts && !isAgentWorld) {
                Spacer(Modifier.height(14.dp))
                FlowRow(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canStartLiveVoice) WelcomeQuickStartChip("Start live voice", Icons.Rounded.Mic, onStartLiveVoice)
                    if (canUseAudioToText) WelcomeQuickStartChip("Summarize audio", Icons.Rounded.GraphicEq, onAudioToText)
                    if (supportsUrlContext) WelcomeQuickStartChip("Analyze a URL", Icons.Rounded.Link, onAnalyzeUrl)
                    if (canAddImage) WelcomeQuickStartChip("Analyze an image", Icons.Rounded.Image, onAddImage)
                }
            }
        }
    }
}

@Composable
private fun WelcomeQuickStartChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.minimumInteractiveComponentSize(),
        shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)) {
        Row(modifier = Modifier.defaultMinSize(minHeight = 38.dp).padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = ZunoDesignTokens.ChatAccent)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f))
        }
    }
}

@Composable
internal fun RetryAndPartialActionsRow(
    showSavePartial: Boolean,
    onSavePartial: () -> Unit,
    onRetry: () -> Unit,
    retryEnabled: Boolean = true,
    retryText: String = "Retry",
    disabledHint: String? = null
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!retryEnabled && !disabledHint.isNullOrBlank()) {
            Text(disabledHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showSavePartial) ZunoSecondaryButton(text = "Save partial", onClick = onSavePartial)
            ZunoPrimaryButton(text = retryText, enabled = retryEnabled, onClick = onRetry)
        }
    }
}

internal enum class ZunoBannerTone { ERROR, WARNING, SUCCESS }

@Composable
internal fun ZunoStatusBanner(
    message: String,
    tone: ZunoBannerTone = ZunoBannerTone.ERROR,
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val accentColor = when (tone) {
        ZunoBannerTone.ERROR -> MaterialTheme.colorScheme.error
        ZunoBannerTone.WARNING -> ZunoDesignTokens.StatusWarning
        ZunoBannerTone.SUCCESS -> ZunoDesignTokens.StatusSuccess
    }
    val containerColor = when (tone) {
        ZunoBannerTone.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.24f)
        ZunoBannerTone.WARNING -> ZunoDesignTokens.StatusWarningContainer
        ZunoBannerTone.SUCCESS -> ZunoDesignTokens.StatusSuccessContainer
    }
    val borderColor = when (tone) {
        ZunoBannerTone.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        ZunoBannerTone.WARNING -> ZunoDesignTokens.StatusWarning.copy(alpha = 0.45f)
        ZunoBannerTone.SUCCESS -> ZunoDesignTokens.StatusSuccess.copy(alpha = 0.45f)
    }
    val icon = when (tone) {
        ZunoBannerTone.ERROR -> Icons.Rounded.ErrorOutline
        ZunoBannerTone.WARNING -> Icons.Rounded.WarningAmber
        ZunoBannerTone.SUCCESS -> Icons.Rounded.CheckCircle
    }
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = containerColor,
        border = BorderStroke(1.dp, borderColor)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.24f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(17.dp))
                }
                Text(text = message, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                if (onDismiss != null) {
                    IconButton(modifier = Modifier.minimumInteractiveComponentSize().size(34.dp), onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss message", modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                OutlinedButton(onClick = onAction, enabled = actionEnabled, shape = ZunoDesignTokens.PillShape,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

internal data class HorizontalEdgeFadeState(val showStart: Boolean, val showEnd: Boolean)
internal fun resolveHorizontalEdgeFadeState(scrollValue: Int, maxValue: Int): HorizontalEdgeFadeState =
    if (maxValue <= 0) HorizontalEdgeFadeState(showStart = false, showEnd = false)
    else HorizontalEdgeFadeState(showStart = scrollValue > 0, showEnd = scrollValue < maxValue)

@Composable
internal fun ChatComposer(
    isEditing: Boolean, onCancelEdit: () -> Unit,
    toolsExpanded: Boolean, onToolsExpandedChange: (Boolean) -> Unit,
    canOpenTools: Boolean, canStartLiveTranscription: Boolean, canStartLiveVoice: Boolean,
    supportsImageInput: Boolean, canAddImage: Boolean, canUseAudioToText: Boolean,
    onLiveTranscription: () -> Unit, onLiveVoice: () -> Unit, onAddImage: () -> Unit, onAudioToText: () -> Unit,
    draft: String, onDraftChange: (String) -> Unit, canEditText: Boolean,
    canSend: Boolean, isSending: Boolean, onSendOrStop: () -> Unit,
    supportsPdfInput: Boolean = false,
    supportsOfficeInput: Boolean = false,
    canAddDocument: Boolean = false,
    onAddPdf: () -> Unit = {},
    onAddOfficeDocument: () -> Unit = {},
    onAddTextDocument: () -> Unit = {},
    supportsGoogleSearch: Boolean = false,
    supportsUrlContext: Boolean = false,
    googleSearchEnabled: Boolean = false,
    urlContextEnabled: Boolean = false,
    onToggleGoogleSearch: () -> Unit = {},
    onToggleUrlContext: () -> Unit = {},
    tokenState: PreFlightTokenState? = null,
    canVerifyTokens: Boolean = false,
    onVerifyTokens: () -> Unit = {},
    supportsYouTubeUrl: Boolean = false,
    detectedYouTubeCount: Int = 0,
    youtubeUnderstandingEnabled: Boolean = true,
    onToggleYouTubeUnderstanding: () -> Unit = {},
    detectedWebUrlCount: Int = 0,
    canAttachLiveVoiceContext: Boolean = false,
    liveVoiceAttachChatContext: Boolean = true,
    onToggleLiveVoiceAttachChatContext: () -> Unit = {},
    showSharedPresets: Boolean = false,
    onApplySharedPreset: (SharedPromptPreset) -> Unit = {},
    onDismissSharedPresets: () -> Unit = {},
    showCompactAction: Boolean = false,
    canCompact: Boolean = false,
    onCompact: () -> Unit = {},
    swarmUiState: SwarmComposerUiState? = null,
    showJumpToBottom: Boolean = false,
    showWelcome: Boolean = false,
    hasStagedAttachments: Boolean = false,
    onJumpToBottom: () -> Unit = {},
    hasSelectedAudio: Boolean = false,
    contextMeterBreakdown: ContextMeterBreakdown? = null,
    autoCompactEnabled: Boolean = true,
    isAutoCompacting: Boolean = false,
    autoCompactionStatusMessage: String? = null,
    poolPulseText: String? = null,
    hasActiveCheckpoint: Boolean = false,
    canCompactContextNow: Boolean = false,
    onCompactContextNow: () -> Unit = {},
    onOpenContextCheckpoint: () -> Unit = {},
    onDismissAutoCompactionStatus: () -> Unit = {}
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val inAgentWorld = swarmUiState?.world == WorkspaceWorld.AGENT
    if (swarmUiState != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(WorkspaceWorld.CHAT, WorkspaceWorld.AGENT).forEach { world ->
                        val active = swarmUiState.world == world
                        val accent = if (world == WorkspaceWorld.AGENT) ZunoDesignTokens.AgentAccent else ZunoDesignTokens.ChatAccent
                        val segmentContainer by animateColorAsState(if (active) accent.copy(alpha = 0.20f) else Color.Transparent, tween(180), label = "worldSegmentContainer")
                        val segmentBorder by animateColorAsState(if (active) accent.copy(alpha = 0.65f) else Color.Transparent, tween(180), label = "worldSegmentBorder")
                        val inactiveContent = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (swarmUiState.canToggleWorld) 1f else 0.45f)
                        val segmentContent by animateColorAsState(if (active) accent else inactiveContent, tween(180), label = "worldSegmentContent")
                        Surface(
                            modifier = Modifier.minimumInteractiveComponentSize().clip(ZunoDesignTokens.PillShape).clickable(
                                enabled = swarmUiState.canToggleWorld && !active
                            ) { swarmUiState.onSelectWorld(world) }.defaultMinSize(minHeight = 36.dp),
                            shape = ZunoDesignTokens.PillShape, color = segmentContainer,
                            border = BorderStroke(1.dp, segmentBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(if (world == WorkspaceWorld.CHAT) Icons.Rounded.ChatBubbleOutline else Icons.Rounded.AutoAwesome,
                                    contentDescription = null, modifier = Modifier.size(15.dp), tint = segmentContent)
                                Text(if (world == WorkspaceWorld.CHAT) "Chat" else "Agent",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onBackground else segmentContent)
                            }
                        }
                    }
                }
            }
        }
    }
    if (inAgentWorld && swarmUiState != null) {
        var deepMenuExpanded by remember { mutableStateOf(false) }
        val recipeScrollState = rememberScrollState()
        val recipeFades = resolveHorizontalEdgeFadeState(recipeScrollState.value, recipeScrollState.maxValue)
        Box(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(recipeScrollState),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                @Composable
                fun AgentChip(label: String, onClick: () -> Unit, selected: Boolean = false,
                    enabled: Boolean = true, trailing: @Composable (() -> Unit)? = null) {
                    val chipContainer by animateColorAsState(if (selected) ZunoDesignTokens.AgentAccentContainer else MaterialTheme.colorScheme.surfaceContainer, tween(ZunoMotionTokens.FastMs), label = "agentChipContainer")
                    val chipBorder by animateColorAsState(if (selected) ZunoDesignTokens.AgentAccent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), tween(ZunoMotionTokens.FastMs), label = "agentChipBorder")
                    val chipContent by animateColorAsState(if (selected) ZunoDesignTokens.AgentAccent else MaterialTheme.colorScheme.onSurfaceVariant, tween(ZunoMotionTokens.FastMs), label = "agentChipContent")
                    Surface(Modifier.minimumInteractiveComponentSize().alpha(if (enabled) 1f else 0.48f).clip(ZunoDesignTokens.PillShape).clickable(enabled = enabled, onClick = onClick).defaultMinSize(minHeight = 32.dp),
                        shape = ZunoDesignTokens.PillShape, color = chipContainer,
                        border = BorderStroke(1.dp, chipBorder)) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                                color = chipContent, maxLines = 1)
                            trailing?.invoke()
                        }
                    }
                }
                Box {
                    AgentChip("Deep", {
                        if (swarmUiState.config.recipe != SwarmRecipe.DEEP_RESEARCH) swarmUiState.onSelectRecipe(SwarmRecipe.DEEP_RESEARCH)
                        else deepMenuExpanded = true
                    }, swarmUiState.config.recipe == SwarmRecipe.DEEP_RESEARCH,
                        enabled = !swarmUiState.isSwarmRunning) {
                        if (swarmUiState.config.requirePlanApproval)
                            Surface(Modifier.size(5.dp), shape = CircleShape, color = ZunoDesignTokens.AgentAccent) {}
                        val deepChevronRotation by animateFloatAsState(if (deepMenuExpanded) 180f else 0f, tween(160), label = "deepRecipeChevron")
                        Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(15.dp).rotate(deepChevronRotation), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ZunoElevatedDropdownMenu(expanded = deepMenuExpanded && !swarmUiState.isSwarmRunning, onDismissRequest = { deepMenuExpanded = false }) {
                        DropdownMenuItem(text = {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Review plan", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Pause after Wave 1 to edit angles", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }, leadingIcon = {
                            Icon(if (swarmUiState.config.requirePlanApproval) Icons.Rounded.CheckCircle else Icons.Rounded.Visibility,
                                null, tint = if (swarmUiState.config.requirePlanApproval) ZunoDesignTokens.AgentAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }, trailingIcon = {
                            val enabled = swarmUiState.config.requirePlanApproval
                            Surface(shape = ZunoDesignTokens.PillShape,
                                color = if (enabled) ZunoDesignTokens.AgentAccentContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                                Text(if (enabled) "ON" else "OFF", Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                    color = if (enabled) ZunoDesignTokens.AgentAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }, onClick = { swarmUiState.onToggleRequirePlanApproval(); deepMenuExpanded = false })
                    }
                }
                AgentChip("War Room", { swarmUiState.onSelectRecipe(SwarmRecipe.WAR_ROOM) }, swarmUiState.config.recipe == SwarmRecipe.WAR_ROOM,
                    enabled = !swarmUiState.isSwarmRunning)
                AgentChip("Best-of-N", { swarmUiState.onSelectRecipe(SwarmRecipe.BEST_OF_N) }, swarmUiState.config.recipe == SwarmRecipe.BEST_OF_N,
                    enabled = !swarmUiState.isSwarmRunning)
                AgentChip(if (swarmUiState.config.recipe == SwarmRecipe.CUSTOM_SQUAD)
                    abbreviateSquadChipLabel(swarmUiState.selectedCustomSquadName, resolveAdaptiveSquadChipMaxChars(screenWidthDp)) else "Squads",
                    swarmUiState.onOpenCustomSquads, swarmUiState.config.recipe == SwarmRecipe.CUSTOM_SQUAD,
                    enabled = !swarmUiState.isSwarmRunning) {
                    Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(modifier = Modifier.matchParentSize()) {
                if (recipeFades.showStart) Box(modifier = Modifier.align(Alignment.CenterStart).width(16.dp).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.background, Color.Transparent))))
                if (recipeFades.showEnd) Box(modifier = Modifier.align(Alignment.CenterEnd).width(16.dp).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
            }
        }
        if (!swarmUiState.isSwarmRunning &&
            (swarmUiState.preFlightEstimate.readyKeysCount <= 0 ||
                !swarmUiState.readinessBlockingReason.isNullOrBlank())
        ) {
            val readinessMessage = swarmUiState.readinessBlockingReason?.takeIf { it.isNotBlank() }
                ?: "No ready API keys available for Agent Swarm."
            Surface(
                onClick = swarmUiState.onOpenApiPoolSettings,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = readinessMessage,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Content),
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "API & Quota",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1
                    )
                }
            }
        }
        if (swarmUiState.attachedDocuments.isNotEmpty() ||
            swarmUiState.isExtractingDocument ||
            !swarmUiState.documentIntakeError.isNullOrBlank()
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (swarmUiState.isExtractingDocument) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 1.75.dp,
                            color = ZunoDesignTokens.AgentAccent
                        )
                        Text("Extracting document text locally...", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                swarmUiState.documentIntakeError?.takeIf { it.isNotBlank() }?.let { error ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = swarmUiState.onDismissDocumentError)
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.error)
                        Text(error, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss document error",
                            modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
                if (swarmUiState.attachedDocuments.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Surface(shape = ZunoDesignTokens.PillShape,
                                    color = ZunoDesignTokens.AgentAccentContainer) {
                                    Text("Map-Reduce", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                        color = ZunoDesignTokens.AgentAccent)
                                }
                                swarmUiState.mapReducePlan?.let { plan ->
                                    val planSummary = "${plan.chunks.size} chunks · ~${plan.estimatedTotalCalls} calls · ${plan.plannedConcurrency}x" +
                                        (if (plan.anyExtractionTruncated) " · trimmed" else "") +
                                        (if (plan.wasBudgetTruncated) " · capped" else "")
                                    Text(planSummary, modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis)
                                } ?: Spacer(Modifier.weight(1f))
                                if (!swarmUiState.isSwarmRunning) {
                                    Text("Clear", modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = swarmUiState.onClearAttachedDocuments)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                                        color = ZunoDesignTokens.AgentAccent)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                swarmUiState.attachedDocuments.forEach { doc ->
                                    Surface(shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))) {
                                        Row(modifier = Modifier.padding(start = 8.dp, end = 3.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(doc.kind.badge, style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold, color = ZunoDesignTokens.AgentAccent)
                                            Text(doc.displayName, modifier = Modifier.widthIn(max = resolveAdaptiveDocumentChipMaxWidthDp(screenWidthDp).dp),
                                                style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Content),
                                                color = MaterialTheme.colorScheme.onSurface, maxLines = 1,
                                                overflow = TextOverflow.Ellipsis)
                                            val docEstimate = doc.pageCount?.let { "${it}p" }
                                                ?: formatContextMeterTokens(doc.estimatedTokens)
                                            Text(docEstimate, style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                            if (doc.wasTruncated) {
                                                Text(
                                                    "trimmed",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = ZunoDesignTokens.StatusWarning,
                                                    maxLines = 1
                                                )
                                            }
                                            IconButton(modifier = Modifier.minimumInteractiveComponentSize().size(30.dp),
                                                enabled = !swarmUiState.isSwarmRunning,
                                                onClick = { swarmUiState.onRemoveAttachedDocument(doc.id) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove ${doc.displayName}",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                            val truncationWarning = swarmUiState.attachedDocuments.firstNotNullOfOrNull {
                                it.warningNote?.takeIf(String::isNotBlank)
                            } ?: if (swarmUiState.attachedDocuments.any { it.wasTruncated }) {
                                "Some document content was trimmed to stay within safe extraction limits."
                            } else null
                            if (truncationWarning != null) {
                                Text(
                                    truncationWarning,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZunoDesignTokens.StatusWarning,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        var agentInputFocused by remember { mutableStateOf(false) }
        val agentComposerBorder by animateColorAsState(
            targetValue = if (agentInputFocused) ZunoDesignTokens.AgentAccent else ZunoDesignTokens.AgentAccent.copy(alpha = 0.42f),
            animationSpec = tween(160), label = "agentComposerBorder"
        )
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.25.dp, agentComposerBorder)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = ZunoDesignTokens.AgentAccentContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)
                ) {
                    IconButton(
                        modifier = Modifier.fillMaxSize(),
                        enabled = !swarmUiState.isSwarmRunning,
                        onClick = swarmUiState.onOpenAgentSettings
                    ) {
                        Icon(
                            Icons.Rounded.AutoFixHigh,
                            contentDescription = "Agent settings",
                            modifier = Modifier.size(20.dp),
                            tint = ZunoDesignTokens.AgentAccent
                        )
                    }
                }
                Box(Modifier.weight(1f).defaultMinSize(minHeight = 42.dp).padding(horizontal = 5.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                    val effectivePlaceholderRecipe = if (swarmUiState.attachedDocuments.isNotEmpty())
                        SwarmRecipe.MAP_REDUCE else swarmUiState.config.recipe
                    val placeholder = resolveAgentComposerPlaceholder(effectivePlaceholderRecipe, swarmUiState.selectedCustomSquadName)
                    if (draft.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        modifier = Modifier.fillMaxWidth().onFocusChanged { agentInputFocused = it.isFocused },
                        enabled = canEditText && !swarmUiState.isSwarmRunning,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textDirection = TextDirection.Content),
                        cursorBrush = SolidColor(ZunoDesignTokens.AgentAccent),
                        minLines = 1,
                        maxLines = 5
                    )
                }
                Surface(
                    modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                    shape = CircleShape,
                    color = if (swarmUiState.attachedDocuments.isNotEmpty()) ZunoDesignTokens.AgentAccentContainer.copy(alpha = 0.55f) else Color.Transparent,
                    border = if (swarmUiState.attachedDocuments.isNotEmpty()) BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder) else null
                ) {
                    IconButton(
                        modifier = Modifier.fillMaxSize(),
                        enabled = !swarmUiState.isSwarmRunning &&
                            !swarmUiState.isExtractingDocument &&
                            swarmUiState.attachedDocuments.size < MAX_AGENT_DOCUMENTS,
                        onClick = swarmUiState.onAttachDocuments
                    ) {
                        Icon(
                            Icons.Rounded.AttachFile,
                            contentDescription = "Attach documents for Agent Map-Reduce",
                            modifier = Modifier.size(20.dp),
                            tint = if (swarmUiState.attachedDocuments.isNotEmpty()) {
                                ZunoDesignTokens.AgentAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (!swarmUiState.isSwarmRunning && !swarmUiState.isExtractingDocument) 0.9f else 0.4f
                                )
                            }
                        )
                    }
                }
                val hasAgentDocs = swarmUiState.attachedDocuments.isNotEmpty()
                val launchEnabled = swarmUiState.canLaunchSwarm && (draft.isNotBlank() || hasAgentDocs)
                val agentActionMode = resolveComposerPrimaryActionMode(
                    isStopActionActive = swarmUiState.isSwarmRunning,
                    canSubmit = launchEnabled,
                    showJumpToBottom = showJumpToBottom,
                    showWelcome = showWelcome,
                    isSending = isSending,
                    isSwarmRunning = swarmUiState.isSwarmRunning,
                    isEditing = isEditing,
                    hasDraftText = draft.isNotBlank(),
                    hasStagedAttachments = hasStagedAttachments || hasAgentDocs
                )
                val agentColorTarget = when (agentActionMode) {
                    ComposerPrimaryActionMode.STOP -> MaterialTheme.colorScheme.error
                    ComposerPrimaryActionMode.SEND -> ZunoDesignTokens.AgentAccent
                    ComposerPrimaryActionMode.JUMP_TO_BOTTOM -> ZunoDesignTokens.AgentAccentContainer
                    ComposerPrimaryActionMode.MIC -> MaterialTheme.colorScheme.surfaceContainerHighest
                    ComposerPrimaryActionMode.DISABLED -> MaterialTheme.colorScheme.surfaceContainerHighest
                }
                val agentContentColorTarget = when (agentActionMode) {
                    ComposerPrimaryActionMode.STOP -> MaterialTheme.colorScheme.onError
                    ComposerPrimaryActionMode.SEND -> Color.White
                    ComposerPrimaryActionMode.JUMP_TO_BOTTOM -> ZunoDesignTokens.AgentAccent
                    ComposerPrimaryActionMode.MIC -> MaterialTheme.colorScheme.primary
                    ComposerPrimaryActionMode.DISABLED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                }
                val agentColor by animateColorAsState(agentColorTarget, tween(ZunoMotionTokens.FastMs), label = "agentPrimaryActionContainer")
                val agentContentColor by animateColorAsState(agentContentColorTarget, tween(ZunoMotionTokens.FastMs), label = "agentPrimaryActionContent")
                val agentBorder = if (agentActionMode == ComposerPrimaryActionMode.JUMP_TO_BOTTOM) {
                    BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)
                } else null
                val agentEnabled = agentActionMode != ComposerPrimaryActionMode.DISABLED
                val agentClick = when (agentActionMode) {
                    ComposerPrimaryActionMode.STOP, ComposerPrimaryActionMode.SEND ->
                        swarmUiState.onLaunchOrStopSwarm
                    ComposerPrimaryActionMode.JUMP_TO_BOTTOM -> onJumpToBottom
                    ComposerPrimaryActionMode.MIC, ComposerPrimaryActionMode.DISABLED -> ({})
                }
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = agentColor,
                    contentColor = agentContentColor,
                    border = agentBorder
                ) {
                    IconButton(
                        modifier = Modifier.fillMaxSize(),
                        enabled = agentEnabled,
                        onClick = agentClick
                    ) {
                        Crossfade(targetState = agentActionMode, label = "agentPrimaryActionIcon") { mode ->
                            val (imageVector, description) = when (mode) {
                                ComposerPrimaryActionMode.STOP -> Icons.Rounded.Stop to "Stop Swarm"
                                ComposerPrimaryActionMode.JUMP_TO_BOTTOM ->
                                    Icons.Rounded.ArrowDownward to "Jump to latest message"
                                ComposerPrimaryActionMode.SEND, ComposerPrimaryActionMode.MIC,
                                ComposerPrimaryActionMode.DISABLED -> Icons.Rounded.AutoAwesome to "Launch Swarm"
                            }
                            Icon(
                                imageVector = imageVector,
                                contentDescription = description,
                                modifier = Modifier.size(20.dp),
                                tint = agentContentColor
                            )
                        }
                    }
                }
            }
        }
    } else {
    val chatActionMode = resolveComposerPrimaryActionMode(
        isStopActionActive = isSending,
        canSubmit = canSend,
        showJumpToBottom = showJumpToBottom,
        showWelcome = showWelcome,
        isSending = isSending,
        isSwarmRunning = swarmUiState?.isSwarmRunning == true,
        isEditing = isEditing,
        hasDraftText = draft.isNotBlank(),
        hasStagedAttachments = hasStagedAttachments,
        canStartMic = canStartLiveVoice && !hasSelectedAudio
    )
    val chatArrowRotation by animateFloatAsState(
        targetValue = if (chatActionMode == ComposerPrimaryActionMode.JUMP_TO_BOTTOM) 180f else 0f,
        label = "chatPrimaryActionRotation"
    )
    val showYouTubeChip = supportsYouTubeUrl && detectedYouTubeCount > 0
    val showWebUrlSuggestionChip = supportsUrlContext && !urlContextEnabled && detectedWebUrlCount > 0
    val chatChipScrollState = rememberScrollState()
    val chatChipFades = resolveHorizontalEdgeFadeState(chatChipScrollState.value, chatChipScrollState.maxValue)
    if (!showWelcome && contextMeterBreakdown != null) {
        ChatContextMeterCard(
            breakdown = contextMeterBreakdown,
            autoCompactEnabled = autoCompactEnabled,
            isAutoCompacting = isAutoCompacting,
            poolPulseText = poolPulseText,
            statusMessage = autoCompactionStatusMessage,
            hasActiveCheckpoint = hasActiveCheckpoint,
            canCompactNow = canCompactContextNow,
            onCompactNow = onCompactContextNow,
            onOpenCheckpoint = onOpenContextCheckpoint,
            showManualBranchAction = showCompactAction && canCompact,
            onOpenManualBranch = onCompact,
            onDismissStatusMessage = onDismissAutoCompactionStatus
        )
    }
    if (isEditing) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    "Editing message · later replies will be replaced",
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onCancelEdit) { Text("Cancel") }
            }
        }
    }
    if (showSharedPresets) {
        SharedContentPresetStrip(onApplyPreset = onApplySharedPreset, onDismiss = onDismissSharedPresets)
    }
    if ((supportsGoogleSearch && googleSearchEnabled) || (supportsUrlContext && urlContextEnabled) || (tokenState != null && contextMeterBreakdown == null) || showYouTubeChip || showWebUrlSuggestionChip || (showCompactAction && contextMeterBreakdown == null)) {
        Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(chatChipScrollState),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (supportsGoogleSearch && googleSearchEnabled) {
                Surface(
                    modifier = Modifier.clip(ZunoDesignTokens.PillShape).clickable(onClick = onToggleGoogleSearch),
                    shape = ZunoDesignTokens.PillShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Google Search", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Icon(Icons.Rounded.Close, contentDescription = "Disable Google Search", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            if (supportsUrlContext && urlContextEnabled) {
                Surface(
                    modifier = Modifier.clip(ZunoDesignTokens.PillShape).clickable(onClick = onToggleUrlContext),
                    shape = ZunoDesignTokens.PillShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("URL Context", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Icon(Icons.Rounded.Close, contentDescription = "Disable URL Context", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            if (showYouTubeChip) {
                YouTubeLinkChip(
                    count = detectedYouTubeCount,
                    enabled = youtubeUnderstandingEnabled,
                    onToggle = onToggleYouTubeUnderstanding
                )
            }
            if (showWebUrlSuggestionChip) {
                WebLinkSuggestionChip(
                    count = detectedWebUrlCount,
                    onEnableUrlContext = onToggleUrlContext
                )
            }
            if (contextMeterBreakdown == null) {
                tokenState?.let { state ->
                    TokenBudgetPill(state = state, canVerify = canVerifyTokens, onVerify = onVerifyTokens)
                }
                if (showCompactAction) CompactContextPill(enabled = canCompact, onClick = onCompact)
            }
        }
        if (chatChipFades.showStart) Box(Modifier.align(Alignment.CenterStart).width(16.dp).fillMaxHeight()
            .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.background, Color.Transparent))))
        if (chatChipFades.showEnd) Box(Modifier.align(Alignment.CenterEnd).width(16.dp).fillMaxHeight()
            .background(Brush.horizontalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
        }
    }
    var chatInputFocused by remember { mutableStateOf(false) }
    val chatComposerBorder by animateColorAsState(
        targetValue = if (chatInputFocused) ZunoDesignTokens.ChatAccent else ZunoDesignTokens.ElevatedBorder,
        animationSpec = tween(160), label = "chatComposerBorder"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(if (chatInputFocused) 1.25.dp else 1.dp, chatComposerBorder)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box {
                val toolsIconRotation by animateFloatAsState(
                    targetValue = if (toolsExpanded) 45f else 0f,
                    animationSpec = tween(160), label = "chatToolsIconRotation"
                )
                val toolsContainerTarget = if (toolsExpanded) ZunoDesignTokens.ChatAccentContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (canOpenTools) 1f else 0.45f)
                val toolsIconTarget = if (toolsExpanded) ZunoDesignTokens.ChatAccent
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = if (canOpenTools) 1f else 0.4f)
                val toolsBorderTarget = if (toolsExpanded) ZunoDesignTokens.ChatAccentBorder else Color.Transparent
                val toolsContainerColor by animateColorAsState(toolsContainerTarget, animationSpec = tween(ZunoMotionTokens.FastMs), label = "chatToolsContainer")
                val toolsIconColor by animateColorAsState(toolsIconTarget, animationSpec = tween(ZunoMotionTokens.FastMs), label = "chatToolsIcon")
                val toolsBorderColor by animateColorAsState(toolsBorderTarget, animationSpec = tween(ZunoMotionTokens.FastMs), label = "chatToolsBorder")
                Surface(
                    modifier = Modifier.size(42.dp), shape = CircleShape, color = toolsContainerColor,
                    border = BorderStroke(1.dp, toolsBorderColor)
                ) {
                    IconButton(modifier = Modifier.fillMaxSize(), enabled = canOpenTools, onClick = { onToolsExpandedChange(true) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Open tools", modifier = Modifier.size(20.dp).rotate(toolsIconRotation), tint = toolsIconColor)
                    }
                }
                ZunoElevatedDropdownMenu(
                    expanded = toolsExpanded,
                    onDismissRequest = { onToolsExpandedChange(false) },
                    offset = DpOffset(0.dp, (-12).dp)
                ) {
                    Text("VOICE & AUDIO", modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)))
                    DropdownMenuItem(text = { Text("Live transcription") },
                        leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                        enabled = canStartLiveTranscription, onClick = onLiveTranscription)
                    DropdownMenuItem(text = { Text("Live voice") },
                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                        enabled = canStartLiveVoice, onClick = onLiveVoice)
                    if (canAttachLiveVoiceContext) {
                        DropdownMenuItem(
                            text = { Text(if (liveVoiceAttachChatContext) "Voice chat context (On)" else "Voice chat context (Off)") },
                            leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null,
                                tint = if (liveVoiceAttachChatContext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                            trailingIcon = if (liveVoiceAttachChatContext) { { Icon(Icons.Rounded.Check, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary) } } else null,
                            enabled = canOpenTools,
                            onClick = { onToolsExpandedChange(false); onToggleLiveVoiceAttachChatContext() }
                        )
                    }
                    DropdownMenuItem(text = { Text("Audio to text") },
                        leadingIcon = { Icon(Icons.Rounded.AudioFile, contentDescription = null) },
                        enabled = canUseAudioToText, onClick = onAudioToText)
                    HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                    Text("ATTACHMENTS", modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)))
                    if (supportsImageInput) DropdownMenuItem(text = { Text("Add image") },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                        enabled = canAddImage, onClick = onAddImage)
                    if (supportsPdfInput) DropdownMenuItem(text = { Text("Add PDF") },
                        leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                        enabled = canAddDocument, onClick = onAddPdf)
                    if (supportsOfficeInput) DropdownMenuItem(text = { Text("Add Office doc") },
                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                        enabled = canAddDocument, onClick = onAddOfficeDocument)
                    DropdownMenuItem(text = { Text("Add text / code") },
                        leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null) },
                        enabled = canAddDocument, onClick = onAddTextDocument)
                    if (supportsGoogleSearch || supportsUrlContext) {
                        HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                        Text("WEB & LINKS", modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)))
                        if (supportsGoogleSearch) DropdownMenuItem(
                            text = { Text(if (googleSearchEnabled) "Google Search (On)" else "Google Search") },
                            leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = if (googleSearchEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                            trailingIcon = if (googleSearchEnabled) { { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) } } else null,
                            enabled = canOpenTools, onClick = { onToolsExpandedChange(false); onToggleGoogleSearch() })
                        if (supportsUrlContext) DropdownMenuItem(
                            text = { Text(if (urlContextEnabled) "URL Context (On)" else "URL Context") },
                            leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = if (urlContextEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                            trailingIcon = if (urlContextEnabled) { { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) } } else null,
                            enabled = canOpenTools, onClick = { onToolsExpandedChange(false); onToggleUrlContext() })
                    }
                }
            }
            Box(Modifier.weight(1f).defaultMinSize(minHeight = 42.dp).padding(horizontal = 5.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                if (draft.isEmpty()) Text("Type your message...", style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { chatInputFocused = it.isFocused },
                    enabled = canEditText,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textDirection = TextDirection.Content),
                    cursorBrush = SolidColor(ZunoDesignTokens.ChatAccent),
                    minLines = 1,
                    maxLines = 5
                )
            }
            val sendColorTarget = when (chatActionMode) {
                ComposerPrimaryActionMode.STOP -> MaterialTheme.colorScheme.error
                ComposerPrimaryActionMode.SEND -> ZunoDesignTokens.CtaPrimaryContainer
                ComposerPrimaryActionMode.JUMP_TO_BOTTOM ->
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                ComposerPrimaryActionMode.MIC -> MaterialTheme.colorScheme.surfaceContainerHighest
                ComposerPrimaryActionMode.DISABLED -> MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val sendContentColorTarget = when (chatActionMode) {
                ComposerPrimaryActionMode.STOP -> Color.White
                ComposerPrimaryActionMode.SEND -> ZunoDesignTokens.CtaPrimaryContent
                ComposerPrimaryActionMode.JUMP_TO_BOTTOM -> MaterialTheme.colorScheme.primary
                ComposerPrimaryActionMode.MIC -> MaterialTheme.colorScheme.primary
                ComposerPrimaryActionMode.DISABLED ->
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            }
            val sendColor by animateColorAsState(sendColorTarget, animationSpec = tween(ZunoMotionTokens.FastMs), label = "chatPrimaryActionContainer")
            val sendContentColor by animateColorAsState(sendContentColorTarget, animationSpec = tween(ZunoMotionTokens.FastMs), label = "chatPrimaryActionContent")
            val sendBorder = when (chatActionMode) {
                ComposerPrimaryActionMode.MIC ->
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ComposerPrimaryActionMode.JUMP_TO_BOTTOM ->
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                else -> null
            }
            val sendEnabled = chatActionMode != ComposerPrimaryActionMode.DISABLED
            val sendClick = when (chatActionMode) {
                ComposerPrimaryActionMode.STOP, ComposerPrimaryActionMode.SEND -> onSendOrStop
                ComposerPrimaryActionMode.MIC -> onLiveVoice
                ComposerPrimaryActionMode.JUMP_TO_BOTTOM -> onJumpToBottom
                ComposerPrimaryActionMode.DISABLED -> ({})
            }
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = sendColor,
                contentColor = sendContentColor,
                border = sendBorder
            ) {
                IconButton(
                    modifier = Modifier.fillMaxSize(),
                    enabled = sendEnabled,
                    onClick = sendClick
                ) {
                    AnimatedContent(
                        targetState = when (chatActionMode) {
                            ComposerPrimaryActionMode.STOP -> "stop"
                            ComposerPrimaryActionMode.MIC -> "mic"
                            else -> "arrow"
                        },
                        transitionSpec = {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.82f, animationSpec = tween(150))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(120)))
                        },
                        label = "chatPrimaryIcon"
                    ) { iconMode ->
                        when (iconMode) {
                            "stop" -> Icon(
                                Icons.Rounded.Stop,
                                contentDescription = "Stop response",
                                modifier = Modifier.size(20.dp),
                                tint = sendContentColor
                            )
                            "mic" -> Icon(
                                Icons.Rounded.Mic,
                                contentDescription = "Start live voice",
                                modifier = Modifier.size(20.dp),
                                tint = sendContentColor
                            )
                            else -> Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = if (chatActionMode == ComposerPrimaryActionMode.JUMP_TO_BOTTOM)
                                    "Jump to latest message" else "Send message",
                                modifier = Modifier.size(20.dp).graphicsLayer {
                                    rotationZ = chatArrowRotation
                                },
                                tint = sendContentColor
                            )
                        }
                    }
                }
            }
        }
    }
    }
}


@Composable
private fun TokenBudgetPill(
    state: PreFlightTokenState,
    canVerify: Boolean,
    onVerify: () -> Unit
) {
    val amberAccent = ZunoDesignTokens.StatusWarning
    val accentColor = when {
        state.errorMessage != null -> MaterialTheme.colorScheme.error
        state.severity == TokenBudgetSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        state.severity == TokenBudgetSeverity.WARNING -> amberAccent
        else -> MaterialTheme.colorScheme.primary
    }
    val containerColor = when {
        state.errorMessage != null || state.severity == TokenBudgetSeverity.CRITICAL ->
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        state.severity == TokenBudgetSeverity.WARNING -> ZunoDesignTokens.StatusWarningContainer
        state.isVerified -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = when {
        state.errorMessage != null || state.severity == TokenBudgetSeverity.CRITICAL ->
            MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
        state.severity == TokenBudgetSeverity.WARNING -> amberAccent.copy(alpha = 0.55f)
        state.isVerified -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
    }
    val prefix = if (state.isVerified && !state.includesLargeFileEstimate) "" else "~"
    val cueText = when {
        state.isVerifying -> "Checking"
        state.errorMessage != null -> "Retry"
        state.isVerified && state.includesLargeFileEstimate -> "Est+"
        state.isVerified -> "Exact"
        canVerify -> "Check"
        else -> null
    }

    Surface(
        shape = ZunoDesignTokens.PillShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clip(ZunoDesignTokens.PillShape)
            .clickable(enabled = canVerify && !state.isVerifying, onClick = onVerify)
    ) {
        Row(
            Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when {
                state.isVerifying -> CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.6.dp,
                    color = accentColor
                )
                state.errorMessage != null || state.severity == TokenBudgetSeverity.CRITICAL ->
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp), tint = accentColor)
                state.isVerified ->
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = accentColor)
                else ->
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(14.dp), tint = accentColor)
            }
            Text(
                text = "$prefix${formatCompactTokenCount(state.tokenCount)} / ${formatCompactTokenCount(state.ceilingTokens)} ${state.ceilingLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabularNums(),
                color = if (state.severity == TokenBudgetSeverity.NORMAL && state.errorMessage == null)
                    MaterialTheme.colorScheme.onSurface else accentColor,
                maxLines = 1
            )
            Box(
                Modifier.width(26.dp).height(4.dp).clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Box(
                    Modifier.fillMaxHeight()
                        .fillMaxWidth(state.usageRatio.coerceIn(0.06f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
            }
            if (cueText != null) {
                Text(
                    text = cueText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
    }
}


@Composable
private fun YouTubeLinkChip(count: Int, enabled: Boolean, onToggle: () -> Unit) {
    val youtubeAccent = ZunoDesignTokens.CtaDestructiveContainer
    val containerColor = if (enabled) youtubeAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = if (enabled) youtubeAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val iconTint = if (enabled) youtubeAccent else MaterialTheme.colorScheme.onSurfaceVariant
    val textColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val label = when {
        !enabled -> if (count == 1) "YouTube (link only)" else "YouTube ($count · link only)"
        count == 1 -> "YouTube · ~300 tok/s"
        else -> "YouTube ($count) · ~300 tok/s"
    }

    Surface(
        shape = ZunoDesignTokens.PillShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clip(ZunoDesignTokens.PillShape).clickable(onClick = onToggle)
    ) {
        Row(
            Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp), tint = iconTint)
            Text(label, style = MaterialTheme.typography.labelSmall.tabularNums(), fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1)
            if (enabled) {
                Icon(Icons.Rounded.Close, contentDescription = "Send YouTube link as plain text", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WebLinkSuggestionChip(count: Int, onEnableUrlContext: () -> Unit) {
    val label = if (count == 1) "Use URL Context" else "Use URL Context ($count)"

    Surface(
        shape = ZunoDesignTokens.PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.clip(ZunoDesignTokens.PillShape).clickable(onClick = onEnableUrlContext)
    ) {
        Row(
            Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
    }
}

@Composable
private fun SharedContentPresetStrip(
    onApplyPreset: (SharedPromptPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val sharedScrollState = rememberScrollState()
    val sharedFades = resolveHorizontalEdgeFadeState(sharedScrollState.value, sharedScrollState.maxValue)
    Box(Modifier.fillMaxWidth()) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(sharedScrollState),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = ZunoDesignTokens.PillShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        ) {
            Row(
                Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Shared",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        SharedPromptPreset.entries.forEach { preset ->
            Surface(
                shape = ZunoDesignTokens.PillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                ),
                modifier = Modifier.clip(ZunoDesignTokens.PillShape).clickable { onApplyPreset(preset) }
            ) {
                Text(
                    preset.label,
                    modifier = Modifier.defaultMinSize(minHeight = 32.dp).padding(horizontal = 11.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
        Surface(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().size(32.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Dismiss shared quick actions",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (sharedFades.showStart) Box(Modifier.align(Alignment.CenterStart).width(16.dp).fillMaxHeight()
        .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.background, Color.Transparent))))
    if (sharedFades.showEnd) Box(Modifier.align(Alignment.CenterEnd).width(16.dp).fillMaxHeight()
        .background(Brush.horizontalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
    }
}


@Composable
private fun CompactContextPill(enabled: Boolean, onClick: () -> Unit) {
    val accent = Color(0xFFFBBF24)
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = if (enabled) 0.14f else 0.07f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.5f else 0.2f)),
        modifier = Modifier.clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.CallSplit, contentDescription = null, modifier = Modifier.size(14.dp),
                tint = accent.copy(alpha = if (enabled) 1f else 0.45f))
            Text("Compact", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
internal fun ZunoComposerBottomFade(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().height(18.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background)))
    )
}
