package com.ahmedbadr.myai.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.ZunoMotionTokens

internal fun calculateResponsiveDropdownMaxHeightDp(screenHeightDp: Int): Int =
    (screenHeightDp * 0.55f).toInt().coerceIn(420, 680)

internal fun resolveSettingDropdownDisplayValue(value: String, options: List<Pair<String, String>>): String =
    options.firstOrNull { it.first == value || it.second == value }?.second ?: value

internal fun isSettingDropdownOptionSelected(optionKey: String, optionTitle: String, currentValue: String): Boolean =
    optionKey == currentValue || optionTitle == currentValue

@Composable
internal fun ZunoPickerTrigger(
    text: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = ZunoMotionTokens.FastMs),
        label = "zunoPickerArrow"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else ZunoDesignTokens.ElevatedBorder
        )
    ) {
        Row(
            modifier = Modifier.defaultMinSize(minHeight = 40.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp).rotate(arrowRotation)
            )
        }
    }
}

internal enum class ZunoModelGroup(val header: String) {
    FAST_RECOMMENDED("Fast & Recommended"),
    ADVANCED("Advanced"),
    OPEN_GEMMA("Open Models (Gemma)"),
    LEGACY("Legacy")
}

internal data class ZunoModelOption(val id: String, val displayName: String, val badge: String? = null)

internal data class ZunoGroupedModelSection(val group: ZunoModelGroup, val items: List<ZunoModelOption>)

internal fun classifyZunoModelGroup(modelId: String): ZunoModelGroup = when {
    modelId in setOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-3.8-flash",
        "gemini-3.6-flash",
        "gemini-3-flash-preview"
    ) -> ZunoModelGroup.FAST_RECOMMENDED
    modelId == "gemini-4-hydrogen" || modelId == "gemini-helium" -> ZunoModelGroup.ADVANCED
    modelId.startsWith("gemma-") -> ZunoModelGroup.OPEN_GEMMA
    modelId == "gemini-2.5-flash-lite" || modelId.contains("2.5") -> ZunoModelGroup.LEGACY
    else -> if (modelId.contains("flash")) ZunoModelGroup.FAST_RECOMMENDED else ZunoModelGroup.ADVANCED
}

internal fun badgeForZunoModel(modelId: String): String? = when (modelId) {
    "gemini-3.5-flash-lite", "gemini-3.1-flash-lite" -> "Fastest"
    "gemini-3-flash-preview" -> "Preview"
    "gemini-4-hydrogen", "gemini-helium" -> "Heavy reasoning"
    "gemini-2.5-flash-lite" -> "Legacy"
    "gemma-4-26b-a4b-it", "gemma-4-31b-it" -> "Open"
    else -> null
}

internal fun groupZunoModels(models: List<Pair<String, String>>): List<ZunoGroupedModelSection> =
    ZunoModelGroup.entries.mapNotNull { group ->
        val items = models.filter { (id, _) -> classifyZunoModelGroup(id) == group }
            .map { (id, displayName) -> ZunoModelOption(id, displayName, badgeForZunoModel(id)) }
        if (items.isEmpty()) null else ZunoGroupedModelSection(group, items)
    }

internal object ZunoSafetyCatalog {
    internal data class SafetyCategoryOption(val key: String, val label: String)
    internal data class SafetyThresholdOption(val key: String, val title: String, val subtitle: String? = null)

    val categories: List<SafetyCategoryOption> = listOf(
        SafetyCategoryOption("HARM_CATEGORY_HARASSMENT", "Harassment"),
        SafetyCategoryOption("HARM_CATEGORY_HATE_SPEECH", "Hate Speech"),
        SafetyCategoryOption("HARM_CATEGORY_SEXUALLY_EXPLICIT", "Sexually Explicit"),
        SafetyCategoryOption("HARM_CATEGORY_DANGEROUS_CONTENT", "Dangerous Content")
    )

    val thresholds: List<SafetyThresholdOption> = listOf(
        SafetyThresholdOption("HARM_BLOCK_THRESHOLD_UNSPECIFIED", "Google default"),
        SafetyThresholdOption("OFF", "Off"),
        SafetyThresholdOption("BLOCK_NONE", "Block none"),
        SafetyThresholdOption("BLOCK_ONLY_HIGH", "Block few", "High only"),
        SafetyThresholdOption("BLOCK_MEDIUM_AND_ABOVE", "Block some", "Medium and high"),
        SafetyThresholdOption("BLOCK_LOW_AND_ABOVE", "Block most", "Low, medium and high")
    )

    fun selectedLabelFor(thresholdKey: String): String =
        thresholds.firstOrNull { it.key == thresholdKey }?.title ?: thresholdKey
}

@Composable
internal fun ZunoElevatedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = MaterialTheme.shapes.medium,
        containerColor = ZunoDesignTokens.ElevatedMenuContainer,
        tonalElevation = 0.dp,
        shadowElevation = ZunoDesignTokens.ElevatedMenuShadowElevation,
        border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedMenuBorder),
        content = content
    )
}

@Composable
internal fun ZunoSettingDropdown(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Box {
            ZunoPickerTrigger(
                text = resolveSettingDropdownDisplayValue(value, options),
                expanded = expanded,
                onClick = { expanded = true }
            )
            ZunoElevatedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, title) ->
                    val isSelected = isSettingDropdownOptionSelected(key, title, value)
                    DropdownMenuItem(
                        text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        onClick = { onSelect(key); expanded = false },
                        trailingIcon = if (isSelected) ({ Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
                        colors = MenuDefaults.itemColors(textColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.widthIn(min = 200.dp).background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else androidx.compose.ui.graphics.Color.Transparent
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun ZunoGroupedModelDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    selectedModelId: String,
    models: List<Pair<String, String>>,
    onSelectModel: (String) -> Unit,
    modifier: Modifier = Modifier,
    topOption: Pair<String, String>? = null
) {
    val sections = groupZunoModels(models)
    ZunoElevatedDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = 248.dp, max = 320.dp).heightIn(max = calculateResponsiveDropdownMaxHeightDp(LocalConfiguration.current.screenHeightDp).dp)
    ) {
        if (topOption != null) {
            DropdownMenuItem(
                text = { Text(topOption.second, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                onClick = { onSelectModel(topOption.first); onDismissRequest() },
                trailingIcon = if (selectedModelId == topOption.first) ({ Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
                colors = MenuDefaults.itemColors(textColor = if (selectedModelId == topOption.first) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.background(if (selectedModelId == topOption.first) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
            )
            HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
        }
        sections.forEachIndexed { index, section ->
            Text(
                section.group.header.uppercase(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                fontWeight = FontWeight.SemiBold
            )
            section.items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(item.displayName, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (item.badge != null) {
                                val badgeColors = when (item.badge) {
                                    "Fastest" -> ZunoDesignTokens.StatusSuccessContainer to ZunoDesignTokens.StatusSuccess
                                    "Heavy reasoning" -> ZunoDesignTokens.AgentAccentContainer to ZunoDesignTokens.AgentAccent
                                    "Open" -> ZunoDesignTokens.ChatAccentContainer to ZunoDesignTokens.ChatAccent
                                    "Preview" -> ZunoDesignTokens.StatusWarningContainer to ZunoDesignTokens.StatusWarning
                                    "Legacy" -> ZunoDesignTokens.StatusMutedContainer to ZunoDesignTokens.StatusMuted
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) to MaterialTheme.colorScheme.primary
                                }
                                Surface(shape = ZunoDesignTokens.PillShape, color = badgeColors.first) {
                                    Text(item.badge, color = badgeColors.second, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                }
                            }
                        }
                    },
                    onClick = { onSelectModel(item.id); onDismissRequest() },
                    trailingIcon = if (selectedModelId == item.id) ({ Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
                    colors = MenuDefaults.itemColors(textColor = if (selectedModelId == item.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.background(if (selectedModelId == item.id) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                )
            }
            if (index < sections.lastIndex) {
                HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
            }
        }
    }
}

@Composable
internal fun ZunoGroupedModelSettingDropdown(
    label: String,
    selectedModelId: String,
    models: List<Pair<String, String>>,
    onSelectModel: (String) -> Unit,
    modifier: Modifier = Modifier,
    topOption: Pair<String, String>? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = models.firstOrNull { it.first == selectedModelId }?.second
        ?: topOption?.takeIf { it.first == selectedModelId }?.second
        ?: selectedModelId
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Box {
            ZunoPickerTrigger(text = selectedName, expanded = expanded, onClick = { expanded = true })
            ZunoGroupedModelDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                selectedModelId = selectedModelId,
                models = models,
                onSelectModel = { onSelectModel(it); expanded = false },
                topOption = topOption
            )
        }
    }
}

@Composable
internal fun ZunoSafetyDropdown(
    label: String,
    selectedThresholdKey: String,
    onSelectThreshold: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Box {
            ZunoPickerTrigger(
                text = ZunoSafetyCatalog.selectedLabelFor(selectedThresholdKey),
                expanded = expanded,
                onClick = { expanded = true }
            )
            ZunoElevatedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 236.dp)
            ) {
                ZunoSafetyCatalog.thresholds.forEach { option ->
                    val isSelected = option.key == selectedThresholdKey
                    DropdownMenuItem(
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    option.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                                option.subtitle?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        },
                        onClick = { onSelectThreshold(option.key); expanded = false },
                        trailingIcon = if (isSelected) ({ Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
                        colors = MenuDefaults.itemColors(textColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                    )
                }
            }
        }
    }
}
