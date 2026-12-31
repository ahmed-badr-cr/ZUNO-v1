package com.ahmedbadr.myai

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.data.local.entity.ConversationEntity
import com.ahmedbadr.myai.data.repository.MessageSearchHit
import com.ahmedbadr.myai.ui.components.ZunoElevatedDropdownMenu
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.components.ZunoSecondaryButton
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.ZunoMarkdownTokens
import com.ahmedbadr.myai.ui.theme.tabularNums
internal val ZunoDrawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)

internal fun calculateResponsiveDrawerWidthDp(screenWidthDp: Int): Int {
    if (screenWidthDp <= 0) return 320
    return if (screenWidthDp < 440) {
        (screenWidthDp * 0.84f).toInt().coerceIn(280, 340)
    } else {
        (screenWidthDp * 0.62f).toInt().coerceIn(340, 372)
    }
}

@Composable
internal fun zunoResponsiveDrawerWidthDp(): androidx.compose.ui.unit.Dp =
    calculateResponsiveDrawerWidthDp(LocalConfiguration.current.screenWidthDp).dp

internal fun Modifier.zunoDrawerTrailingEdgeBorder(
    color: Color = ZunoDesignTokens.ElevatedBorder
): Modifier = this.drawWithContent {
    drawContent()
    val stroke = 1.dp.toPx()
    val inset = 20.dp.toPx()
    val edgeX = if (layoutDirection == LayoutDirection.Rtl) stroke / 2f else size.width - stroke / 2f
    drawLine(
        color = color,
        start = Offset(edgeX, inset),
        end = Offset(edgeX, (size.height - inset).coerceAtLeast(inset)),
        strokeWidth = stroke
    )
}

internal fun formatConversationCountLabel(count: Int): String {
    val safe = count.coerceAtLeast(0)
    return if (safe == 1) "1 chat" else "$safe chats"
}

internal fun normalizeDrawerConversationTitle(rawTitle: String): String {
    val trimmed = rawTitle.trim()
    return if (trimmed.isEmpty() || trimmed == "محادثة جديدة") "New conversation" else trimmed
}

internal enum class ConversationRecencyBucket(val label: String) {
    TODAY("TODAY"),
    YESTERDAY("YESTERDAY"),
    PREVIOUS_7_DAYS("PREVIOUS 7 DAYS"),
    OLDER("OLDER")
}

internal data class ConversationRecencyGroup(
    val bucket: ConversationRecencyBucket,
    val conversations: List<ConversationEntity>
)

internal fun resolveConversationRecencyBucket(
    updatedAtMillis: Long,
    nowMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): ConversationRecencyBucket {
    if (updatedAtMillis <= 0L) return ConversationRecencyBucket.OLDER
    val calendar = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayStart = calendar.timeInMillis
    calendar.add(Calendar.DAY_OF_YEAR, -1)
    val yesterdayStart = calendar.timeInMillis
    calendar.timeInMillis = todayStart
    calendar.add(Calendar.DAY_OF_YEAR, -7)
    val previous7DaysStart = calendar.timeInMillis

    return when {
        updatedAtMillis >= todayStart -> ConversationRecencyBucket.TODAY
        updatedAtMillis >= yesterdayStart -> ConversationRecencyBucket.YESTERDAY
        updatedAtMillis >= previous7DaysStart -> ConversationRecencyBucket.PREVIOUS_7_DAYS
        else -> ConversationRecencyBucket.OLDER
    }
}

internal fun groupConversationsByRecency(
    conversations: List<ConversationEntity>,
    nowMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): List<ConversationRecencyGroup> {
    val grouped = conversations.groupBy {
        resolveConversationRecencyBucket(it.updatedAt, nowMillis, timeZone)
    }
    return ConversationRecencyBucket.entries.mapNotNull { bucket ->
        grouped[bucket]?.takeIf { it.isNotEmpty() }?.let { ConversationRecencyGroup(bucket, it) }
    }
}

internal fun formatDrawerRelativeTimestamp(
    timestampMillis: Long,
    nowMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    if (timestampMillis <= 0L) return ""
    return when (resolveConversationRecencyBucket(timestampMillis, nowMillis, timeZone)) {
        ConversationRecencyBucket.TODAY -> {
            val diffMs = (nowMillis - timestampMillis).coerceAtLeast(0L)
            val diffMins = diffMs / 60_000L
            val diffHours = diffMs / 3_600_000L
            when {
                diffMins < 1L -> "Now"
                diffMins < 60L -> "${diffMins}m"
                else -> "${diffHours}h"
            }
        }
        ConversationRecencyBucket.YESTERDAY -> "Yesterday"
        else -> {
            val timestampCalendar = Calendar.getInstance(timeZone).apply { timeInMillis = timestampMillis }
            val nowCalendar = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
            val sameYear = timestampCalendar.get(Calendar.YEAR) == nowCalendar.get(Calendar.YEAR)
            SimpleDateFormat(if (sameYear) "MMM d" else "MMM d, yy", Locale.US)
                .apply { this.timeZone = timeZone }
                .format(Date(timestampMillis))
        }
    }
}

internal fun buildDrawerHighlightedText(
    text: String,
    query: String,
    highlightColor: Color
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val match = text.indexOf(cleanQuery, startIndex = cursor, ignoreCase = true)
            if (match < 0) {
                append(text.substring(cursor))
                break
            }
            append(text.substring(cursor, match))
            pushStyle(SpanStyle(background = highlightColor))
            append(text.substring(match, match + cleanQuery.length))
            pop()
            cursor = match + cleanQuery.length
        }
    }
}

@Composable
internal fun ChatHistoryDrawerContent(
    conversations: List<ConversationEntity>,
    selectedConversationId: String?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onImportBackup: () -> Unit,
    onExportAll: () -> Unit,
    onSelect: (String) -> Unit,
    onRename: (String) -> Unit,
    onExport: (String) -> Unit,
    onDelete: (String) -> Unit,
    messageSearchHits: List<MessageSearchHit> = emptyList<MessageSearchHit>(),
    isSearchingMessages: Boolean = false,
    onSelectMessageHit: (conversationId: String, messageId: String) -> Unit = { _, _ -> },
    backupActionsEnabled: Boolean = true,
    onExportMarkdown: (String) -> Unit = {}
) {
    val filtered = remember(conversations, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) conversations else conversations.filter {
            normalizeDrawerConversationTitle(it.title).contains(query, ignoreCase = true) ||
                it.title.contains(query, ignoreCase = true)
        }
    }
    val nowMillis = remember(conversations) { System.currentTimeMillis() }
    val recencyGroups = remember(conversations, nowMillis) {
        groupConversationsByRecency(conversations, nowMillis)
    }
    val listState = rememberLazyListState()
    var searchFocused by remember { mutableStateOf(false) }
    val searchBorderColor by animateColorAsState(
        targetValue = if (searchFocused) ZunoDesignTokens.ChatAccent else ZunoDesignTokens.ElevatedBorder,
        animationSpec = tween(160),
        label = "drawerSearchBorder"
    )

    Column(
        modifier = Modifier.fillMaxSize().imePadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.zuno_robot_mark),
                contentDescription = null,
                modifier = Modifier.size(24.dp).clip(CircleShape),
                contentScale = ContentScale.Fit
            )
            Text(
                text = "ZUNO",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier,
                shape = ZunoDesignTokens.PillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
            ) {
                Text(
                    text = formatConversationCountLabel(conversations.size),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        ZunoPrimaryButton(
            text = "New chat",
            icon = Icons.Rounded.Add,
            onClick = onNewChat,
            modifier = Modifier.fillMaxWidth()
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(if (searchFocused) 1.25.dp else 1.dp, searchBorderColor)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    .onFocusChanged { searchFocused = it.isFocused },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (searchFocused) ZunoDesignTokens.ChatAccent
                        else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search chats & messages",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            textDirection = TextDirection.Content
                        ),
                        cursorBrush = SolidColor(ZunoDesignTokens.ChatAccent)
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(20.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (searchQuery.isBlank()) {
                    if (conversations.isEmpty()) {
                        item(key = "empty-history") {
                            Box(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                DrawerEmptyState(
                                    icon = Icons.Rounded.ChatBubbleOutline,
                                    title = "No conversations yet",
                                    subtitle = "Start a new chat above to begin."
                                )
                            }
                        }
                    } else {
                        recencyGroups.forEachIndexed { groupIndex, group ->
                            item(key = "header-${group.bucket.name}") {
                                Text(
                                    text = group.bucket.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    modifier = Modifier.padding(
                                        top = if (groupIndex == 0) 4.dp else 12.dp,
                                        bottom = 4.dp,
                                        start = 6.dp
                                    )
                                )
                            }
                            items(group.conversations, key = { it.id }) { conversation ->
                                ConversationDrawerRow(
                                    conversation = conversation,
                                    selected = conversation.id == selectedConversationId,
                                    onSelect = { onSelect(conversation.id) },
                                    onRename = { onRename(conversation.id) },
                                    onExport = { onExport(conversation.id) },
                                    onExportMarkdown = { onExportMarkdown(conversation.id) },
                                    onDelete = { onDelete(conversation.id) },
                                    backupActionsEnabled = backupActionsEnabled,
                                    nowMillis = nowMillis
                                )
                            }
                        }
                    }
                } else {
                    if (filtered.isNotEmpty()) {
                        item(key = "header-conversations") {
                            DrawerSectionHeader("CONVERSATIONS")
                        }
                        items(filtered, key = { it.id }) { conversation ->
                            ConversationDrawerRow(
                                conversation = conversation,
                                selected = conversation.id == selectedConversationId,
                                onSelect = { onSelect(conversation.id) },
                                onRename = { onRename(conversation.id) },
                                onExport = { onExport(conversation.id) },
                                onExportMarkdown = { onExportMarkdown(conversation.id) },
                                onDelete = { onDelete(conversation.id) },
                                backupActionsEnabled = backupActionsEnabled,
                                nowMillis = nowMillis,
                                highlightQuery = searchQuery
                            )
                        }
                    }
                    item(key = "header-messages") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp, start = 6.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "MESSAGES",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            )
                            if (isSearchingMessages) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.6.dp)
                            } else if (messageSearchHits.isNotEmpty()) {
                                Surface(
                                    modifier = Modifier,
                                    shape = ZunoDesignTokens.PillShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = messageSearchHits.size.toString(),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    items(messageSearchHits, key = { "hit-${it.messageId}" }) { hit ->
                        val highlightedTitle = remember(hit.messageId, searchQuery) {
                            buildDrawerHighlightedText(
                                hit.conversationTitle,
                                searchQuery,
                                ZunoMarkdownTokens.SearchHighlightContainer
                            )
                        }
                        val highlightedSnippet = remember(hit.messageId, searchQuery) {
                            buildDrawerHighlightedText(
                                hit.snippet,
                                searchQuery,
                                ZunoMarkdownTokens.SearchHighlightContainer
                            )
                        }
                        Surface(
                            onClick = { onSelectMessageHit(hit.conversationId, hit.messageId) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = highlightedTitle,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Content),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        modifier = Modifier,
                                        shape = ZunoDesignTokens.PillShape,
                                        color = if (hit.role == "user") MaterialTheme.colorScheme.surfaceContainerHighest
                                            else ZunoDesignTokens.ChatAccentContainer,
                                        border = if (hit.role == "user") null
                                            else BorderStroke(1.dp, ZunoDesignTokens.ChatAccentBorder)
                                    ) {
                                        Text(
                                            text = if (hit.role == "user") "You" else "ZUNO",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hit.role == "user") MaterialTheme.colorScheme.onSurfaceVariant
                                                else ZunoDesignTokens.ChatAccent
                                        )
                                    }
                                }
                                Text(
                                    text = highlightedSnippet,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val hitTime = formatDrawerRelativeTimestamp(hit.createdAt, nowMillis)
                                if (hitTime.isNotEmpty()) {
                                    Text(
                                        text = hitTime,
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty() && messageSearchHits.isEmpty() && !isSearchingMessages) {
                        item(key = "empty-search") {
                            Box(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                DrawerEmptyState(
                                    icon = Icons.Rounded.Search,
                                    title = "No matching chats or messages",
                                    subtitle = "Try a different keyword or clear search."
                                )
                            }
                        }
                    }
                }
            }
            if (listState.canScrollBackward) {
                Box(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(16.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(MaterialTheme.colorScheme.surfaceContainerLow, Color.Transparent)
                            )
                        )
                )
            }
            if (listState.canScrollForward) {
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(24.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, MaterialTheme.colorScheme.surfaceContainerLow)
                            )
                        )
                )
            }
        }

        HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZunoSecondaryButton(
                text = "Import",
                icon = Icons.Rounded.Download,
                onClick = onImportBackup,
                enabled = backupActionsEnabled,
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            )
            ZunoSecondaryButton(
                text = "Export all",
                icon = Icons.Rounded.Upload,
                onClick = onExportAll,
                enabled = backupActionsEnabled,
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun DrawerSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp, start = 6.dp)
    )
}

@Composable
private fun DrawerEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConversationDrawerRow(
    conversation: ConversationEntity,
    selected: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onExportMarkdown: () -> Unit,
    onDelete: () -> Unit,
    backupActionsEnabled: Boolean,
    nowMillis: Long,
    highlightQuery: String = ""
) {
    var menuExpanded by remember(conversation.id) { mutableStateOf(false) }
    val displayTitle = normalizeDrawerConversationTitle(conversation.title)
    val highlightedTitle = remember(displayTitle, highlightQuery) {
        buildDrawerHighlightedText(displayTitle, highlightQuery, ZunoMarkdownTokens.SearchHighlightContainer)
    }
    val containerColor by animateColorAsState(
        targetValue = if (selected) ZunoDesignTokens.ChatAccentContainer else Color.Transparent,
        animationSpec = tween(160),
        label = "drawerRowContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) ZunoDesignTokens.ChatAccentBorder else Color.Transparent,
        animationSpec = tween(160),
        label = "drawerRowBorder"
    )
    val titleColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(160),
        label = "drawerRowTitle"
    )
    val accentPillColor by animateColorAsState(
        targetValue = if (selected) ZunoDesignTokens.ChatAccent else Color.Transparent,
        animationSpec = tween(160),
        label = "drawerRowAccent"
    )
    val relativeTime = remember(conversation.updatedAt, nowMillis) {
        formatDrawerRelativeTimestamp(conversation.updatedAt, nowMillis)
    }

    Surface(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 46.dp)
                .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.width(3.dp).height(20.dp).clip(ZunoDesignTokens.PillShape)
                    .background(accentPillColor)
            )
            Text(
                text = highlightedTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    textDirection = TextDirection.Content
                ),
                color = titleColor,
                modifier = Modifier.weight(1f)
            )
            if (relativeTime.isNotEmpty()) {
                Text(
                    text = relativeTime,
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f),
                    maxLines = 1
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Conversation actions",
                        modifier = Modifier.size(18.dp),
                        tint = if (selected) ZunoDesignTokens.ChatAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ZunoElevatedDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Export backup (.zip)") },
                        leadingIcon = { Icon(Icons.Rounded.Upload, contentDescription = null) },
                        enabled = backupActionsEnabled,
                        onClick = { menuExpanded = false; onExport() }
                    )
                    DropdownMenuItem(
                        text = { Text("Export Markdown (.md)") },
                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                        enabled = backupActionsEnabled,
                        onClick = { menuExpanded = false; onExportMarkdown() }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = ZunoDesignTokens.HairlineDivider
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}
