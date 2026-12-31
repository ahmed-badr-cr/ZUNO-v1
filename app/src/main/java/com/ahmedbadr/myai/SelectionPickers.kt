package com.ahmedbadr.myai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.data.local.entity.ApiAccountEntity
import com.ahmedbadr.myai.data.local.entity.ConversationEntity
import com.ahmedbadr.myai.ui.components.ZunoElevatedDropdownMenu
import com.ahmedbadr.myai.ui.components.ZunoPickerTrigger

@Composable
internal fun ApiAccountPicker(
    accounts: List<ApiAccountEntity>,
    selectedAccountId: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit
) {
    val selected = accounts.firstOrNull { it.id == selectedAccountId }
    Box {
        ZunoPickerTrigger(
            text = selected?.accountLabel ?: "Select account",
            expanded = expanded,
            enabled = accounts.isNotEmpty(),
            onClick = { onExpandedChange(true) }
        )
        ZunoElevatedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier.widthIn(min = 210.dp)
        ) {
            accounts.forEach { account ->
                val isSelected = account.id == selectedAccountId
                DropdownMenuItem(
                    text = {
                        Text(
                            account.accountLabel + if (account.isDefault) " • Default" else "",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = { onSelect(account.id); onExpandedChange(false) },
                    trailingIcon = if (isSelected) ({ androidx.compose.material3.Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
                    colors = MenuDefaults.itemColors(
                        textColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
internal fun ConversationPicker(
    conversations: List<ConversationEntity>,
    selectedConversationId: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit
) {
    val selected = conversations.firstOrNull { it.id == selectedConversationId }
    val selectedTitle = selected?.title?.let { if (it == "محادثة جديدة") "New conversation" else it } ?: "Conversations"
    Box {
        ZunoPickerTrigger(
            text = selectedTitle,
            expanded = expanded,
            enabled = conversations.isNotEmpty(),
            onClick = { onExpandedChange(true) }
        )
        ZunoElevatedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier.widthIn(min = 210.dp)
        ) {
            conversations.forEach { conversation ->
                val isSelected = conversation.id == selectedConversationId
                DropdownMenuItem(
                    text = {
                        Text(
                            if (conversation.title == "محادثة جديدة") "New conversation" else conversation.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = { onSelect(conversation.id); onExpandedChange(false) },
                    trailingIcon = if (isSelected) ({ androidx.compose.material3.Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
                    colors = MenuDefaults.itemColors(
                        textColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent
                    )
                )
            }
        }
    }
}
