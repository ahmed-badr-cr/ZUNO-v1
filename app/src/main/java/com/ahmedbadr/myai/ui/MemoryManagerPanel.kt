package com.ahmedbadr.myai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.ZunoAlertDialog
import com.ahmedbadr.myai.ZunoDialogCancelButton
import com.ahmedbadr.myai.ZunoDialogDestructiveButton
import com.ahmedbadr.myai.ZunoDialogPrimaryButton
import com.ahmedbadr.myai.ZunoSectionHeader
import com.ahmedbadr.myai.ZunoSettingsCard
import com.ahmedbadr.myai.data.local.entity.MemoryEntity
import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import com.ahmedbadr.myai.ui.components.ZunoGroupedModelSettingDropdown
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.components.ZunoSecondaryButton
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.tabularNums
import com.ahmedbadr.myai.zunoOutlinedTextFieldColors
import com.ahmedbadr.myai.zunoSwitchColors

internal fun formatMemoryCharCounter(length: Int, maxChars: Int): String {
    val safeLength = length.coerceAtLeast(0)
    val safeMax = maxChars.coerceAtLeast(1)
    return "$safeLength/$safeMax"
}

@Composable
fun MemoryManagerPanel(
    memories: List<MemoryEntity>,
    memoryEnabled: Boolean,
    onMemoryEnabledChange: (Boolean) -> Unit,
    suggestionsEnabled: Boolean,
    onSuggestionsEnabledChange: (Boolean) -> Unit,
    onAdd: (String, String) -> Unit,
    onUpdate: (String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit,
    onClearAll: () -> Unit,
    memoryStatus: String? = null,
    suggestionModelId: String = "",
    onSuggestionModelIdChange: (String) -> Unit = {}
) {
    var editing by remember { mutableStateOf<MemoryEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    val pending = remember(memories) { memories.filter { it.status == "pending" } }
    val saved = remember(memories) { memories.filter { it.status == "active" } }

    ZunoSettingsCard {
        ZunoSectionHeader(
            icon = Icons.Rounded.Psychology,
            title = "Memory",
            subtitle = "Stored locally on this device"
        )
        Text(
            "Saved information stays on this device. When Memory is off, no memories are added to Gemini requests.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Enable Memory", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = memoryEnabled,
                onCheckedChange = onMemoryEnabledChange,
                colors = zunoSwitchColors()
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("Suggest memories", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "ZUNO may suggest stable facts after a completed reply. Nothing is saved without your approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = suggestionsEnabled,
                enabled = memoryEnabled,
                onCheckedChange = onSuggestionsEnabledChange,
                colors = zunoSwitchColors()
            )
        }
        if (memoryEnabled && suggestionsEnabled) {
            ZunoGroupedModelSettingDropdown(
                label = "Memory Suggestion Model",
                selectedModelId = suggestionModelId,
                models = ModelCapabilityRegistry.chatModels.map { it.id to it.displayName },
                topOption = "" to "Match active chat model",
                onSelectModel = onSuggestionModelIdChange
            )
            Text(
                "Choose a dedicated fast model to save quota on heavyweight chat models.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = !memoryStatus.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = memoryStatus.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        AnimatedVisibility(visible = !memoryEnabled) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PauseCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Memory is paused — enable Memory to add or apply memories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (memoryEnabled) {
                ZunoPrimaryButton(
                    text = "Add memory",
                    icon = Icons.Rounded.Add,
                    onClick = { title = ""; content = ""; adding = true },
                    modifier = Modifier.weight(1f)
                )
            } else {
                ZunoSecondaryButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add memory")
                }
            }
            OutlinedButton(
                onClick = { confirmClear = true },
                enabled = memories.isNotEmpty(),
                shape = ZunoDesignTokens.PillShape,
                modifier = Modifier.weight(1f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                    disabledContentColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                )
            ) {
                Text("Clear all")
            }
        }

        if (pending.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Suggestions awaiting approval",
                    style = MaterialTheme.typography.titleSmall
                )
                MemoryCountPill(count = pending.size)
            }
            pending.forEach { memory ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = memory.title,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDirection = TextDirection.Content
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MemoryCategoryPill(category = memory.category)
                        }
                        Text(
                            text = memory.content,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = TextDirection.Content
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ZunoPrimaryButton(
                                text = "Save",
                                icon = Icons.Rounded.Check,
                                onClick = { onAccept(memory.id) },
                                enabled = memoryEnabled
                            )
                            IconButton(
                                onClick = { onReject(memory.id) },
                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Reject memory suggestion",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Saved memories", style = MaterialTheme.typography.titleSmall)
            MemoryCountPill(count = saved.size)
        }
        if (saved.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = ZunoDesignTokens.PillShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            modifier = Modifier.padding(10.dp).size(22.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text("No saved memories yet", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Your approved memories will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        saved.forEach { memory ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = memory.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall.copy(
                                textDirection = TextDirection.Content
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MemoryCategoryPill(category = memory.category)
                    }
                    Text(
                        text = memory.content,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDirection = TextDirection.Content
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                title = memory.title
                                content = memory.content
                                editing = memory
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit memory",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { onDelete(memory.id) },
                            modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete memory",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (adding || editing != null) {
        MemoryEditorDialog(
            adding = adding,
            title = title,
            content = content,
            onTitleChange = { title = it.take(80) },
            onContentChange = { content = it.take(1000) },
            onDismiss = { adding = false; editing = null },
            onSave = {
                val current = editing
                if (current == null) onAdd(title.trim(), content.trim())
                else onUpdate(current.id, title.trim(), content.trim())
                adding = false
                editing = null
            }
        )
    }
    if (confirmClear) {
        ZunoAlertDialog(
            onDismissRequest = { confirmClear = false },
            title = "Delete all memories?",
            icon = Icons.Rounded.DeleteOutline,
            isDestructive = true,
            text = {
                Text(
                    "This permanently deletes saved memories and pending suggestions from this device. Chat history is not affected."
                )
            },
            confirmButton = {
                ZunoDialogDestructiveButton(
                    "Delete all",
                    onClick = { onClearAll(); confirmClear = false }
                )
            },
            dismissButton = { ZunoDialogCancelButton(onClick = { confirmClear = false }) }
        )
    }
}

@Composable
private fun MemoryCountPill(count: Int) {
    Surface(
        shape = ZunoDesignTokens.PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
    ) {
        Text(
            text = count.toString(),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MemoryCategoryPill(category: String) {
    Surface(
        shape = ZunoDesignTokens.PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = category,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1
        )
    }
}

@Composable
private fun MemoryEditorDialog(
    adding: Boolean,
    title: String,
    content: String,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    ZunoAlertDialog(
        onDismissRequest = onDismiss,
        title = if (adding) "Add memory" else "Edit memory",
        icon = Icons.Rounded.EditNote,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = zunoOutlinedTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Content
                    ),
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                formatMemoryCharCounter(title.length, 80),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = onContentChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Information") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = zunoOutlinedTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Content
                    ),
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                formatMemoryCharCounter(content.length, 1000),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            ZunoDialogPrimaryButton(
                "Save",
                enabled = title.isNotBlank() && content.isNotBlank(),
                onClick = onSave
            )
        },
        dismissButton = { ZunoDialogCancelButton(onClick = onDismiss) }
    )
}
