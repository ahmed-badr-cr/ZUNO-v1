package com.ahmedbadr.myai.swarm

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.zunoOutlinedTextFieldColors
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetDefaults
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetHeader
import com.ahmedbadr.myai.ui.components.ZunoBottomSheetStickyFooter
import com.ahmedbadr.myai.ui.components.ZunoCard
import com.ahmedbadr.myai.ui.components.ZunoDestructiveButton
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.components.ZunoSecondaryButton
import com.ahmedbadr.myai.ui.components.ZunoSheetDragHandle
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.tabularNums
import java.util.UUID
import kotlin.math.abs

internal fun formatSquadEditorCharCounter(length: Int, maxChars: Int): String {
    val safeLength = length.coerceAtLeast(0)
    val safeMax = maxChars.coerceAtLeast(1)
    return "$safeLength/$safeMax"
}

internal fun shouldUseWideSquadIdentityRow(maxWidthDp: Int): Boolean = maxWidthDp >= 460

internal fun resolveSquadEditorValidationHint(
    squadName: String,
    members: List<CustomSquadMember>
): String? {
    return if (
        squadName.isNotBlank() &&
        members.size >= MIN_CUSTOM_SQUAD_MEMBERS &&
        members.all { it.name.isNotBlank() && it.instruction.isNotBlank() }
    ) null else "Add a squad name and fill every member's name & role to save"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomSquadsSheet(
    squads: List<CustomSquad>,
    selectedSquadId: String?,
    isCustomSquadRecipeActive: Boolean,
    onSelectSquad: (CustomSquad) -> Unit,
    onCreateNewSquad: () -> Unit,
    onEditSquad: (CustomSquad) -> Unit,
    onCloneSquad: (CustomSquad) -> Unit,
    onDeleteSquad: (CustomSquad) -> Unit,
    onDismiss: () -> Unit,
    isBusy: Boolean = false
) {
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    val userSquads = remember(squads) { squads.filter { !it.isBuiltIn } }
    val templates = remember(squads) { squads.filter { it.isBuiltIn } }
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
                title = "My Squads",
                subtitle = "Run a starter template or build your own multi-agent squad.",
                icon = Icons.Rounded.Groups,
                accentColor = ZunoDesignTokens.AgentAccent,
                onClose = onDismiss
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                ZunoPrimaryButton(
                    text = "New Squad",
                    icon = Icons.Rounded.Add,
                    onClick = onCreateNewSquad,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 13.dp, vertical = 7.dp)
                )
            }
            HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SquadSectionTitle("Your Squads", userSquads.size)
                if (userSquads.isEmpty()) {
                    ZunoCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        borderColor = ZunoDesignTokens.SubtleBorder,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                        verticalSpacing = 8.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZunoDesignTokens.AgentAccentContainer,
                                border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null,
                                    tint = ZunoDesignTokens.AgentAccent, modifier = Modifier.padding(10.dp).size(20.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("No custom squads yet", style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content), fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Clone any starter template below or tap + New Squad to build your own team.",
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                userSquads.forEach { squad ->
                    CustomSquadCard(
                        squad, selectedSquadId, isCustomSquadRecipeActive, pendingDeleteId == squad.id,
                        { onSelectSquad(squad) }, { onCloneSquad(squad) }, { onEditSquad(squad) },
                        { pendingDeleteId = squad.id },
                        { onDeleteSquad(squad); pendingDeleteId = null },
                        { pendingDeleteId = null },
                        isBusy = isBusy
                    )
                }
                SquadSectionTitle("Starter Templates", templates.size)
                templates.forEach { squad ->
                    CustomSquadCard(
                        squad, selectedSquadId, isCustomSquadRecipeActive, false,
                        { onSelectSquad(squad) }, { onCloneSquad(squad) }, {}, {}, {}, {},
                        isBusy = isBusy
                    )
                }
            }
        }
    }
}

@Composable
private fun SquadSectionTitle(title: String, count: Int) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = ZunoDesignTokens.PillShape,
            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
        ) {
            Text(count.toString(), modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomSquadCard(
    squad: CustomSquad,
    selectedSquadId: String?,
    isCustomSquadRecipeActive: Boolean,
    confirmDelete: Boolean,
    onSelect: () -> Unit,
    onClone: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    isBusy: Boolean = false
) {
    val active = squad.id == selectedSquadId && isCustomSquadRecipeActive
    val borderColor by animateColorAsState(
        if (active) ZunoDesignTokens.AgentAccentBorder else ZunoDesignTokens.SubtleBorder,
        animationSpec = tween(160), label = "squadCardBorder"
    )
    val accentColor by animateColorAsState(
        if (active) ZunoDesignTokens.AgentAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160), label = "squadCardAccent"
    )
    val scrollState = rememberScrollState()
    val fadeColor = MaterialTheme.colorScheme.surfaceContainer
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                SquadBadgePill(squad.badge)
                Text(
                    squad.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    
                )
                if (active) StatusSquadPill("ACTIVE", true) else StatusSquadPill(if (squad.isBuiltIn) "TEMPLATE" else "CUSTOM", false)
            }
            if (squad.description.isNotBlank()) {
                Text(
                    squad.description, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                when (squad.pattern) {
                    CustomSquadPattern.PARALLEL_SPECIALISTS -> "Parallel · ${squad.members.size} specialists + Judge"
                    CustomSquadPattern.LEAD_AND_CRITICS -> "Lead + ${(squad.members.size - 1).coerceAtLeast(1)} critics + Judge"
                },
                style = MaterialTheme.typography.labelSmall.tabularNums(), color = accentColor
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    squad.members.forEach { member -> MemberPill(member.name) }
                }
                if (scrollState.canScrollBackward) {
                    Box(Modifier.align(Alignment.CenterStart).width(16.dp).height(28.dp)
                        .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(fadeColor, Color.Transparent))))
                }
                if (scrollState.canScrollForward) {
                    Box(Modifier.align(Alignment.CenterEnd).width(16.dp).height(28.dp)
                        .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, fadeColor))))
                }
            }
            AnimatedContent(targetState = confirmDelete, label = "squadDeleteConfirm") { deleting ->
                if (deleting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Delete this squad?", modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = onCancelDelete) { Text("Cancel") }
                        ZunoDestructiveButton(
                            text = "Delete", icon = Icons.Rounded.DeleteOutline, onClick = onConfirmDelete,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (active) {
                            Surface(
                                onClick = onSelect,
                                enabled = !isBusy,
                                shape = ZunoDesignTokens.PillShape,
                                color = ZunoDesignTokens.AgentAccentContainer,
                                border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder),
                                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                            ) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ZunoDesignTokens.AgentAccent, modifier = Modifier.size(15.dp))
                                    Text("Active", color = ZunoDesignTokens.AgentAccent, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        } else {
                            ZunoPrimaryButton(
                                text = "Use Squad", onClick = onSelect, enabled = !isBusy,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        TextButton(onClick = onClone, enabled = !isBusy) { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp)); Text("Clone", maxLines = 1) }
                        if (!squad.isBuiltIn) {
                            TextButton(onClick = onEdit, enabled = !isBusy) { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp)); Text("Edit", maxLines = 1) }
                            TextButton(
                                onClick = onRequestDelete,
                                enabled = !isBusy,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp)); Text("Delete", maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SquadBadgePill(label: String) {
    Surface(color = ZunoDesignTokens.AgentAccentContainer, shape = ZunoDesignTokens.PillShape,
        border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)) {
        Text(label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.AgentAccent, maxLines = 1)
    }
}

@Composable
private fun StatusSquadPill(label: String, active: Boolean) {
    Surface(
        color = if (active) ZunoDesignTokens.StatusSuccessContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = ZunoDesignTokens.PillShape,
        border = BorderStroke(1.dp, if (active) ZunoDesignTokens.StatusSuccess.copy(alpha = 0.22f) else ZunoDesignTokens.SubtleBorder)
    ) {
        Row(Modifier.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = ZunoDesignTokens.StatusSuccess, modifier = Modifier.size(12.dp))
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = if (active) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun MemberPill(label: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
        shape = ZunoDesignTokens.PillShape, border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
        Text(label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Content), color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomSquadEditorSheet(
    initialSquad: CustomSquad?,
    onSave: (CustomSquad) -> Unit,
    onDismiss: () -> Unit,
    workerSupportsSampling: Boolean = false,
    isSaving: Boolean = false
) {
    val draftKey = initialSquad?.id ?: "new"
    var name by remember(draftKey) { mutableStateOf(initialSquad?.name.orEmpty()) }
    var badge by remember(draftKey) { mutableStateOf(initialSquad?.badge ?: "SQUAD") }
    var description by remember(draftKey) { mutableStateOf(initialSquad?.description.orEmpty()) }
    var pattern by remember(draftKey) { mutableStateOf(initialSquad?.pattern ?: CustomSquadPattern.PARALLEL_SPECIALISTS) }
    var judgeInstruction by remember(draftKey) { mutableStateOf(initialSquad?.judgeInstruction.orEmpty()) }
    val initialMembers = remember(draftKey) {
        initialSquad?.members ?: listOf(
            CustomSquadMember(UUID.randomUUID().toString(), "Specialist 1", "", SQUAD_TEMP_BALANCED),
            CustomSquadMember(UUID.randomUUID().toString(), "Specialist 2", "", SQUAD_TEMP_BALANCED)
        )
    }
    var members by remember(draftKey) { mutableStateOf(initialMembers) }
    var showDiscardConfirm by remember(draftKey) { mutableStateOf(false) }
    val isDirty = name != initialSquad?.name.orEmpty() ||
        badge != (initialSquad?.badge ?: "SQUAD") ||
        description != initialSquad?.description.orEmpty() ||
        pattern != (initialSquad?.pattern ?: CustomSquadPattern.PARALLEL_SPECIALISTS) ||
        judgeInstruction != initialSquad?.judgeInstruction.orEmpty() ||
        members != initialMembers
    val requestDismiss: () -> Unit = {
        if (!isSaving) {
            if (isDirty) showDiscardConfirm = true else onDismiss()
        }
    }
    val validationHint = resolveSquadEditorValidationHint(name, members)
    val latestIsSaving by rememberUpdatedState(isSaving)
    val latestIsDirty by rememberUpdatedState(isDirty)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            when {
                target == SheetValue.Hidden && latestIsSaving -> false
                target == SheetValue.Hidden && latestIsDirty -> {
                    showDiscardConfirm = true
                    false
                }
                else -> true
            }
        }
    )

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = requestDismiss,
        shape = ZunoBottomSheetDefaults.Shape,
        containerColor = ZunoBottomSheetDefaults.containerColor(),
        contentColor = ZunoBottomSheetDefaults.contentColor(),
        dragHandle = { ZunoSheetDragHandle() }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            ZunoBottomSheetHeader(
                title = if (initialSquad == null) "New Custom Squad" else "Edit Squad",
                subtitle = "Define squad identity, execution pattern, and specialist roles.",
                icon = Icons.Rounded.AutoAwesome,
                accentColor = ZunoDesignTokens.AgentAccent,
                onClose = requestDismiss
            )
            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ZunoCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                    verticalSpacing = 10.dp
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val useWideRow = shouldUseWideSquadIdentityRow(maxWidth.value.toInt())
                        if (useWideRow) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SquadEditorTextField(
                                    value = name, onValueChange = { name = it.take(48) }, label = "Squad Name",
                                    maxChars = 48, modifier = Modifier.weight(1f), singleLine = true,
                                    isError = name.isBlank(), supportingHint = if (name.isBlank()) "Required" else null
                                )
                                SquadEditorTextField(
                                    value = badge, onValueChange = { badge = it.take(12) }, label = "Badge",
                                    maxChars = 12, modifier = Modifier.width(136.dp), singleLine = true,
                                    placeholder = "CODE, QA"
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SquadEditorTextField(
                                    value = name, onValueChange = { name = it.take(48) }, label = "Squad Name",
                                    maxChars = 48, modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    isError = name.isBlank(), supportingHint = if (name.isBlank()) "Required" else null
                                )
                                SquadEditorTextField(
                                    value = badge, onValueChange = { badge = it.take(12) }, label = "Badge",
                                    maxChars = 12, modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    placeholder = "CODE, QA"
                                )
                            }
                        }
                    }
                    SquadEditorTextField(
                        value = description, onValueChange = { description = it.take(160) },
                        label = "Description (Optional)", maxChars = 160, modifier = Modifier.fillMaxWidth(),
                        minLines = 2, maxLines = 3
                    )
                }

                Text("Execution Pattern", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SquadPatternOption(
                        "Parallel Specialists + Judge",
                        "Specialists run in parallel, then Judge synthesizes.",
                        pattern == CustomSquadPattern.PARALLEL_SPECIALISTS,
                        Modifier.weight(1f)
                    ) { pattern = CustomSquadPattern.PARALLEL_SPECIALISTS }
                    SquadPatternOption(
                        "Lead + Critics + Judge",
                        "Lead drafts Wave 1, Critics review Wave 2, Judge finalizes.",
                        pattern == CustomSquadPattern.LEAD_AND_CRITICS,
                        Modifier.weight(1f)
                    ) { pattern = CustomSquadPattern.LEAD_AND_CRITICS }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Members", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = ZunoDesignTokens.PillShape,
                        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)) {
                        Text("${members.size}/$MAX_CUSTOM_SQUAD_MEMBERS", modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                members.forEachIndexed { index, member ->
                    key(member.id) {
                    ZunoCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                        verticalSpacing = 8.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val roleLabel = if (pattern == CustomSquadPattern.LEAD_AND_CRITICS) {
                                if (index == 0) "Lead · Wave 1" else "Critic · Wave 2"
                            } else "Specialist #${index + 1}"
                            Surface(
                                color = if (roleLabel.startsWith("Critic")) ZunoDesignTokens.StatusWarning.copy(alpha = 0.13f) else ZunoDesignTokens.AgentAccentContainer,
                                shape = ZunoDesignTokens.PillShape,
                                border = BorderStroke(1.dp, if (roleLabel.startsWith("Critic")) ZunoDesignTokens.StatusWarning.copy(alpha = 0.35f) else ZunoDesignTokens.AgentAccentBorder)
                            ) {
                                Text(roleLabel, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (roleLabel.startsWith("Critic")) ZunoDesignTokens.StatusWarning else ZunoDesignTokens.AgentAccent)
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = { members = members.toMutableList().also { it.add(index - 1, it.removeAt(index)) } },
                                enabled = index > 0,
                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                            ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move member up") }
                            IconButton(
                                onClick = { members = members.toMutableList().also { it.add(index + 1, it.removeAt(index)) } },
                                enabled = index < members.lastIndex,
                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                            ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move member down") }
                            IconButton(
                                onClick = { members = members.filterNot { it.id == member.id } },
                                enabled = members.size > MIN_CUSTOM_SQUAD_MEMBERS,
                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline, contentDescription = "Remove member",
                                    tint = if (members.size > MIN_CUSTOM_SQUAD_MEMBERS) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                            }
                        }
                        SquadEditorTextField(
                            value = member.name,
                            onValueChange = { value -> members = members.map { if (it.id == member.id) it.copy(name = value.take(40)) else it } },
                            label = "Member Name", maxChars = 40, modifier = Modifier.fillMaxWidth(), singleLine = true,
                            isError = member.name.isBlank(), supportingHint = if (member.name.isBlank()) "Required" else null
                        )
                        SquadEditorTextField(
                            value = member.instruction,
                            onValueChange = { value -> members = members.map { if (it.id == member.id) it.copy(instruction = value.take(1000)) else it } },
                            label = "Member Role Instruction", maxChars = 1000, modifier = Modifier.fillMaxWidth(),
                            minLines = 2, maxLines = 4,
                            isError = member.instruction.isBlank(), supportingHint = if (member.instruction.isBlank()) "Required" else null
                        )
                        if (workerSupportsSampling) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Focused 0.2" to SQUAD_TEMP_FOCUSED,
                                "Balanced 0.45" to SQUAD_TEMP_BALANCED,
                                "Creative 0.75" to SQUAD_TEMP_CREATIVE).forEach { (label, temperature) ->
                                SquadTemperaturePill(
                                    label = label,
                                    selected = abs(member.temperature - temperature) < 0.12,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    members = members.map { if (it.id == member.id) it.copy(temperature = temperature) else it }
                                }
                            }
                        }
                        }
                    }
                    }
                }
                ZunoSecondaryButton(
                    text = "Add Member",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        members = members + CustomSquadMember(
                            UUID.randomUUID().toString(), "Specialist ${members.size + 1}", "", SQUAD_TEMP_BALANCED
                        )
                    },
                    enabled = members.size < MAX_CUSTOM_SQUAD_MEMBERS,
                    modifier = Modifier.fillMaxWidth()
                )
                SquadEditorTextField(
                    value = judgeInstruction,
                    onValueChange = { judgeInstruction = it.take(1200) },
                    label = "Judge Instructions (Optional)", maxChars = 1200,
                    modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4,
                    placeholder = "How should the Final Judge synthesize and format the answer?"
                )
            }
            ZunoBottomSheetStickyFooter {
                AnimatedVisibility(visible = validationHint != null) {
                    Text(
                        validationHint.orEmpty(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZunoSecondaryButton(onClick = requestDismiss, enabled = !isSaving, modifier = Modifier.weight(1f)) {
                        Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    ZunoPrimaryButton(
                        text = if (isSaving) "Saving..." else "Save Squad",
                        onClick = {
                            onSave(sanitizeCustomSquad(CustomSquad(
                                id = initialSquad?.id ?: UUID.randomUUID().toString(),
                                name = name, badge = badge, description = description, pattern = pattern,
                                members = members, judgeInstruction = judgeInstruction, isBuiltIn = false
                            ), forceUserOwned = true))
                        },
                        enabled = validationHint == null && !isSaving,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
    if (showDiscardConfirm) {
        com.ahmedbadr.myai.ZunoAlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = "Discard unsaved changes?",
            isDestructive = true,
            text = { Text("Your unsaved edits to this squad will be lost.") },
            confirmButton = {
                com.ahmedbadr.myai.ZunoDialogDestructiveButton("Discard") {
                    showDiscardConfirm = false
                    onDismiss()
                }
            },
            dismissButton = {
                com.ahmedbadr.myai.ZunoDialogCancelButton(text = "Keep Editing") {
                    showDiscardConfirm = false
                }
            }
        )
    }
}

@Composable
private fun SquadEditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxChars: Int,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 1,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingHint: String? = null
) {
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        label = { Text(label) },
        placeholder = placeholder?.let { hint -> { Text(hint) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        isError = isError,
        colors = zunoOutlinedTextFieldColors(),
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
        supportingText = if (isError && !supportingHint.isNullOrBlank()) {
            {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(supportingHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    if (focused || value.length >= (maxChars * 4) / 5) {
                        Text(formatSquadEditorCharCounter(value.length, maxChars), style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else if (focused || value.length >= (maxChars * 4) / 5) {
            { Text(
                formatSquadEditorCharCounter(value.length, maxChars),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ) }
        } else null
    )
}

@Composable
private fun SquadPatternOption(
    label: String,
    caption: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val container by animateColorAsState(
        if (selected) ZunoDesignTokens.AgentAccentContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(160), label = "squadPatternContainer"
    )
    val border by animateColorAsState(
        if (selected) ZunoDesignTokens.AgentAccentBorder else ZunoDesignTokens.SubtleBorder,
        animationSpec = tween(160), label = "squadPatternBorder"
    )
    val content by animateColorAsState(
        if (selected) ZunoDesignTokens.AgentAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160), label = "squadPatternContent"
    )
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = content, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SquadTemperaturePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val container by animateColorAsState(
        if (selected) ZunoDesignTokens.AgentAccentContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(160), label = "squadTemperatureContainer"
    )
    val border by animateColorAsState(
        if (selected) ZunoDesignTokens.AgentAccentBorder else ZunoDesignTokens.SubtleBorder,
        animationSpec = tween(160), label = "squadTemperatureBorder"
    )
    val content by animateColorAsState(
        if (selected) ZunoDesignTokens.AgentAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160), label = "squadTemperatureContent"
    )
    Surface(onClick = onClick, modifier = modifier, color = container, shape = ZunoDesignTokens.PillShape,
        border = BorderStroke(1.dp, border)) {
        Text(
            label, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelSmall.tabularNums(), color = content,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}
