package com.ahmedbadr.myai

import androidx.compose.runtime.snapshotFlow
import com.ahmedbadr.myai.ui.theme.ZunoMarkdownTokens
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade

import androidx.compose.runtime.rememberUpdatedState

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.animation.core.tween

import androidx.compose.animation.core.rememberInfiniteTransition

import androidx.compose.animation.core.infiniteRepeatable

import androidx.compose.animation.core.animateFloat

import androidx.compose.animation.core.RepeatMode

import kotlinx.coroutines.delay

import com.ahmedbadr.myai.gemini.StoredGeminiDocument

import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description

import androidx.compose.material.icons.rounded.Image

import androidx.compose.material.icons.rounded.BrokenImage


import androidx.compose.ui.unit.LayoutDirection

import androidx.compose.ui.platform.LocalLayoutDirection

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.Brush

import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.runtime.LaunchedEffect

import androidx.compose.foundation.text.selection.SelectionContainer

import androidx.compose.foundation.text.selection.DisableSelection

import androidx.compose.foundation.layout.height

import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.background

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.graphics.BitmapFactory
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.data.local.entity.MessageEntity
import com.ahmedbadr.myai.gemini.GeminiImageAttachmentStore
import com.ahmedbadr.myai.gemini.GeminiGroundingMetadata
import com.ahmedbadr.myai.gemini.GroundingSourceKind
import com.ahmedbadr.myai.gemini.GeminiDocumentAttachmentStore
import com.ahmedbadr.myai.gemini.StoredGeminiImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.graphicsLayer
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.ZunoMotionTokens
import com.ahmedbadr.myai.ui.theme.tabularNums

internal fun calculateResponsiveUserBubbleMaxWidthDp(availableWidthDp: Int): Int {
    if (availableWidthDp <= 0) return 280
    val minBound = minOf(280, availableWidthDp)
    return (availableWidthDp * 0.82f).toInt().coerceIn(minBound, 450)
}

internal fun calculateResponsiveSourceChipMaxWidthDp(availableWidthDp: Int): Int {
    if (availableWidthDp <= 0) return 170
    return (availableWidthDp * 0.40f).toInt().coerceIn(170, 230)
}

internal fun resolveEffectiveCompactExpanded(
    userExpanded: Boolean,
    isActiveSearchMatch: Boolean
): Boolean = userExpanded || isActiveSearchMatch

internal fun shouldOfferCompactUserToggle(content: String, maxLines: Int = 8, longCharThreshold: Int = 360): Boolean {
    return if (content.isBlank()) false
    else content.lines().size > maxLines || content.length > longCharThreshold
}

private sealed class ThumbnailState {
    data object Loading : ThumbnailState()
    data class Ready(val bitmap: android.graphics.Bitmap) : ThumbnailState()
    data object Failed : ThumbnailState()
}

@Composable
private fun LoadingThumbnailPlaceholder() {
    val transition = rememberInfiniteTransition(label = "thumbnailLoadingPulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "thumbnailLoadingAlpha"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .graphicsLayer { alpha = pulseAlpha },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.Image,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        )
    }
}

@Composable
internal fun ImageAttachmentThumbnail(
    image: StoredGeminiImage,
    store: GeminiImageAttachmentStore,
    size: Dp = 104.dp,
    cornerRadius: Dp = 12.dp,
    onClick: (() -> Unit)? = null
) {
    val targetSizePx = (size.value * LocalDensity.current.density).toInt().coerceAtLeast(1)
    val state by produceState<ThumbnailState>(
        initialValue = ThumbnailState.Loading,
        image.fileName,
        targetSizePx
    ) {
        value = withContext(Dispatchers.IO) {
            var bytes: ByteArray? = null
            try {
                bytes = store.read(image)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    ThumbnailState.Failed
                } else {
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = calculateThumbnailInSampleSize(
                            bounds.outWidth,
                            bounds.outHeight,
                            targetSizePx,
                            targetSizePx
                        )
                    }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                        ?.let(ThumbnailState::Ready) ?: ThumbnailState.Failed
                }
            } catch (error: Exception) {
                ThumbnailState.Failed
            } finally {
                bytes?.fill(0)
            }
        }
    }
    val thumbnailShape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier.size(size)
            .clip(thumbnailShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder),
                thumbnailShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        when (val current = state) {
            ThumbnailState.Loading -> LoadingThumbnailPlaceholder()
            is ThumbnailState.Ready -> Image(
                bitmap = current.bitmap.asImageBitmap(),
                contentDescription = image.displayName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            ThumbnailState.Failed -> Icon(
                Icons.Rounded.BrokenImage,
                contentDescription = image.displayName,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun GroundingSourcesSection(grounding: GeminiGroundingMetadata, onOpenUrl: (String) -> Unit) {
    if (grounding.sources.isEmpty()) return
    Column(
        Modifier.padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                "Sources (${grounding.sources.size})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (grounding.searchQueries.isNotEmpty()) {
            Text(
                grounding.searchQueries.take(2).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DisableSelection {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val chipMaxWidth = calculateResponsiveSourceChipMaxWidthDp(maxWidth.value.toInt()).dp
                val sourcesScrollState = rememberScrollState()
                val sourceFades = resolveHorizontalEdgeFadeState(
                    sourcesScrollState.value,
                    sourcesScrollState.maxValue
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.horizontalScroll(sourcesScrollState),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        grounding.sources.forEach { source ->
                            Surface(
                                modifier = Modifier
                                    .clip(ZunoDesignTokens.PillShape)
                                    .clickable(onClick = { onOpenUrl(source.uri) })
                                    .defaultMinSize(minHeight = 32.dp),
                                shape = ZunoDesignTokens.PillShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        if (source.kind == GroundingSourceKind.URL_CONTEXT) Icons.Rounded.Link else Icons.Rounded.Public,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = ZunoDesignTokens.ChatAccent
                                    )
                                    Text(
                                        source.title,
                                        modifier = Modifier.widthIn(max = chipMaxWidth),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }
                    if (sourceFades.showStart) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .width(16.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.background,
                                            MaterialTheme.colorScheme.background.copy(alpha = 0f)
                                        )
                                    )
                                )
                        )
                    }
                    if (sourceFades.showEnd) {
                        Box(
                            Modifier
                                .align(Alignment.CenterEnd)
                                .width(16.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.background.copy(alpha = 0f),
                                            MaterialTheme.colorScheme.background
                                        )
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}
@Composable
internal fun MessageBubble(
    message: MessageEntity,
    imageStore: GeminiImageAttachmentStore,
    canSpeak: Boolean,
    isGeneratingSpeech: Boolean,
    isPlayingSpeech: Boolean,
    canEdit: Boolean,
    canRegenerate: Boolean,
    onCopy: (String) -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onShare: (String) -> Unit,
    onReadAloud: () -> Unit,
    onStopSpeech: () -> Unit,
    compactUserMessages: Boolean = true,
    canFork: Boolean = false,
    onFork: () -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    isSearchMatch: Boolean = false,
    isActiveSearchMatch: Boolean = false,
    documentStore: GeminiDocumentAttachmentStore? = null,
    highlightQuery: String = "",
    hasSwarmTrace: Boolean = false,
    onInspectSwarm: () -> Unit = {},
    canEscalateToAgent: Boolean = false,
    onEscalateToAgent: () -> Unit = {},
    onExportMarkdown: () -> Unit = {}
) {
    val isUser = message.role == "user"
    val escalationMetadata = if (isUser) remember(message.generationSettingsJson) {
        decodeUserEscalationMetadata(message.generationSettingsJson)
    } else null
    val grounding = if (isUser) null else remember(message.generationSettingsJson) {
        GeminiGroundingMetadata.decodeFromMessageMetadata(message.generationSettingsJson)
    }
    var previewImage by remember { mutableStateOf<StoredGeminiImage?>(null) }
    var previewDocument by remember { mutableStateOf<StoredGeminiDocument?>(null) }
    val images = remember(message.attachmentsJson) {
        if (message.attachmentsJson.isNullOrBlank()) {
            emptyList<StoredGeminiImage>()
        } else {
            runCatching { imageStore.decodeMetadata(message.attachmentsJson) }
                .getOrDefault(emptyList<StoredGeminiImage>())
        }
    }
    val documents = remember(message.attachmentsJson) {
        if (message.attachmentsJson.isNullOrBlank()) {
            emptyList<StoredGeminiDocument>()
        } else {
            runCatching { GeminiDocumentAttachmentStore.decodeDocumentMetadata(message.attachmentsJson) }
                .getOrDefault(emptyList<StoredGeminiDocument>())
        }
    }
    val activeHighlightQuery = if (isSearchMatch || isActiveSearchMatch) highlightQuery else ""
    var copiedMessage by remember(message.id, message.content) { mutableStateOf(false) }
    LaunchedEffect(copiedMessage) {
        if (copiedMessage) {
            delay(1500)
            copiedMessage = false
        }
    }

    @Composable
    fun MessageAttachments() {
        BoxWithConstraints {
            val maxUserBubbleWidth = calculateResponsiveUserBubbleMaxWidthDp(maxWidth.value.toInt()).dp
            Column(
                modifier = Modifier.widthIn(max = if (isUser) maxUserBubbleWidth else maxWidth),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (images.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        images.forEach { image ->
                            ImageAttachmentThumbnail(
                                image = image,
                                store = imageStore,
                                onClick = { previewImage = image }
                            )
                        }
                    }
                }
                if (documents.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        documents.forEach { doc ->
                            Surface(
                                modifier = if (documentStore != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = { previewDocument = doc })
                                } else Modifier,
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            doc.category.badgeLabel,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        doc.displayName,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        formatBytes(doc.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }    @Composable
    fun MessageBody(modifier: Modifier, includeAttachments: Boolean = true) {
        Column(modifier = modifier.animateContentSize(tween(180)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!isUser && hasSwarmTrace) DisableSelection {
                Surface(shape = ZunoDesignTokens.PillShape, color = ZunoDesignTokens.AgentAccentContainer, border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(12.dp), tint = ZunoDesignTokens.AgentAccent)
                        Text("Agent Swarm", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = ZunoDesignTokens.AgentAccent)
                    }
                }
            }
            if (includeAttachments) MessageAttachments()

            if (isUser && escalationMetadata != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.28f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            formatEscalationBadgeText(escalationMetadata),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (message.content.isNotBlank()) {
                if (!isUser || !compactUserMessages) {
                    SelectionContainer {
                        MarkdownMessage(
                            markdown = message.content,
                            textColor = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                            secondaryTextColor = if (isUser) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                            } else MaterialTheme.colorScheme.onSurfaceVariant,
                            highlightQuery = activeHighlightQuery,
                            onOpenUrl = onOpenUrl
                        )
                    }
                } else {
                    var expanded by rememberSaveable(message.id) { mutableStateOf(false) }
                    val isExpanded = resolveEffectiveCompactExpanded(expanded, isActiveSearchMatch)
                    var hasVisualOverflow by remember(message.id, message.content) { mutableStateOf(false) }
                    val canToggle = hasVisualOverflow || shouldOfferCompactUserToggle(message.content)
                    val compactPreview = remember(message.content, highlightQuery) {
                        buildAnnotatedString {
                            append(message.content)
                            if (highlightQuery.isNotBlank()) {
                                var from = 0
                                while (from < message.content.length) {
                                    val start = message.content.indexOf(highlightQuery, from, ignoreCase = true)
                                    if (start < 0) break
                                    addStyle(SpanStyle(background = ZunoMarkdownTokens.SearchHighlightContainer), start, start + highlightQuery.length)
                                    from = start + highlightQuery.length.coerceAtLeast(1)
                                }
                            }
                        }
                    }
                    val isRtl = remember(message.content) { isRtlDominantText(message.content) }
                    if (!isExpanded) {
                        SelectionContainer {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Box {
                                    Text(
                                        text = compactPreview,
                                        maxLines = 8,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr
                                        ),
                                        onTextLayout = { result ->
                                            if (result.hasVisualOverflow) hasVisualOverflow = true
                                        }
                                    )
                                    if (canToggle) {
                                        Box(
                                            Modifier.align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(24.dp)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            Color.Transparent,
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        )
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        SelectionContainer {
                            MarkdownMessage(
                                markdown = message.content,
                                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                secondaryTextColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                                highlightQuery = activeHighlightQuery,
                                onOpenUrl = onOpenUrl
                            )
                        }
                    }
                    if (canToggle) {
                        DisableSelection {
                            Surface(onClick = { expanded = !expanded }, modifier = Modifier.minimumInteractiveComponentSize(), shape = ZunoDesignTokens.PillShape, color = ZunoDesignTokens.ChatAccentContainer, border = BorderStroke(1.dp, ZunoDesignTokens.ChatAccentBorder)) {
                                Row(modifier = Modifier.defaultMinSize(minHeight = 30.dp).padding(horizontal = 11.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp
                                        else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = ZunoDesignTokens.ChatAccent
                                )
                                Text(
                                    text = if (isExpanded) "Collapse" else "Show all",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ZunoDesignTokens.ChatAccent
                                )
                                }
                            }
                        }
                    }
                }
            }

            if (grounding != null && grounding.sources.isNotEmpty()) {
                DisableSelection {
                    GroundingSourcesSection(grounding = grounding, onOpenUrl = onOpenUrl)
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (isUser && (images.isNotEmpty() || documents.isNotEmpty())) {
            BoxWithConstraints {
                Column(modifier = Modifier.widthIn(max = calculateResponsiveUserBubbleMaxWidthDp(maxWidth.value.toInt()).dp).padding(bottom = if (message.content.isNotBlank()) 4.dp else 0.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) { MessageAttachments() }
            }
        }
        when {
            isUser && (message.content.isNotBlank() || (images.isEmpty() && documents.isEmpty())) -> BoxWithConstraints {
                Surface(modifier = Modifier.widthIn(max = calculateResponsiveUserBubbleMaxWidthDp(maxWidth.value.toInt()).dp), color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp), border = when {
                    isActiveSearchMatch -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    isSearchMatch -> BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    else -> BorderStroke(1.dp, ZunoDesignTokens.ElevatedBorder)
                }) { MessageBody(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), includeAttachments = false) }
            }
            !isUser && (isActiveSearchMatch || isSearchMatch) -> Surface(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(
                    alpha = if (isActiveSearchMatch) 0.11f else 0.06f
                ),
                border = BorderStroke(
                    if (isActiveSearchMatch) 1.5.dp else 1.dp,
                    MaterialTheme.colorScheme.primary.copy(
                        alpha = if (isActiveSearchMatch) 0.85f else 0.45f
                    )
                )
            ) {
                MessageBody(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), includeAttachments = true)
            }
            else -> if (!isUser) {
                MessageBody(
                    Modifier.widthIn(max = 680.dp).fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    includeAttachments = true
                )
            }
        }

        DisableSelection {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MessageActionIconButton(
                imageVector = if (copiedMessage) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                description = if (copiedMessage) "Copied" else "Copy message",
                enabled = message.content.isNotBlank(),
                tintOverride = if (copiedMessage) ZunoDesignTokens.StatusSuccess else null,
                onClick = {
                    onCopy(message.content)
                    copiedMessage = true
                }
            )
            if (isUser) {
                MessageActionIconButton(
                    imageVector = Icons.Rounded.Edit,
                    description = "Edit message",
                    enabled = canEdit,
                    onClick = onEdit
                )
            }
            if (!isUser) {
                MessageActionIconButton(
                    imageVector = Icons.Rounded.Refresh,
                    description = "Regenerate response",
                    enabled = canRegenerate,
                    onClick = onRegenerate
                )
            }
            if (!isUser) {
                MessageActionIconButton(imageVector = Icons.Rounded.Refresh, description = "Regenerate response", enabled = canRegenerate, onClick = onRegenerate)
                MessageActionIconButton(imageVector = if (isPlayingSpeech || isGeneratingSpeech) Icons.Rounded.Stop else Icons.Rounded.VolumeUp, description = if (isGeneratingSpeech) "Stop speech generation" else if (isPlayingSpeech) "Stop reading" else "Read aloud", enabled = canSpeak || isGeneratingSpeech || isPlayingSpeech, selected = isPlayingSpeech || isGeneratingSpeech, onClick = if (isPlayingSpeech || isGeneratingSpeech) onStopSpeech else onReadAloud)
                Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(18.dp).background(ZunoDesignTokens.HairlineDivider))
                if (hasSwarmTrace) Surface(onClick = onInspectSwarm, modifier = Modifier.minimumInteractiveComponentSize(), enabled = true, shape = ZunoDesignTokens.PillShape, color = ZunoDesignTokens.AgentAccentContainer, border = BorderStroke(1.dp, ZunoDesignTokens.AgentAccentBorder)) {
                    Row(Modifier.defaultMinSize(minHeight = 34.dp).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(15.dp), tint = ZunoDesignTokens.AgentAccent)
                        Text("Inspect Swarm", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = ZunoDesignTokens.AgentAccent, maxLines = 1)
                    }
                }
                MessageActionIconButton(imageVector = Icons.Rounded.Share, description = "Share message", enabled = message.content.isNotBlank(), onClick = { onShare(message.content) })
                MessageActionIconButton(imageVector = Icons.Rounded.CallSplit, description = "Branch from here", enabled = canFork, onClick = onFork)
                MessageActionIconButton(imageVector = Icons.Rounded.AutoAwesome, description = "Escalate to Agent", enabled = canEscalateToAgent && message.content.isNotBlank(), onClick = onEscalateToAgent)
                MessageActionIconButton(imageVector = Icons.Rounded.Description, description = "Export Markdown (.md)", enabled = message.content.isNotBlank(), onClick = onExportMarkdown)
            } else {
                MessageActionIconButton(imageVector = Icons.Rounded.Share, description = "Share message", enabled = message.content.isNotBlank(), onClick = { onShare(message.content) })
                MessageActionIconButton(imageVector = Icons.Rounded.CallSplit, description = "Branch from here", enabled = canFork, onClick = onFork)
            }
        }
        }
    }

    previewImage?.let { image ->
        ImageAttachmentLightboxDialog(
            image = image,
            imageStore = imageStore,
            onDismiss = { previewImage = null }
        )
    }
    previewDocument?.let { doc ->
        documentStore?.let { store ->
            DocumentAttachmentPreviewDialog(
                document = doc,
                documentStore = store,
                onDismiss = { previewDocument = null }
            )
        }
    }
}

@Composable
internal fun StreamingBubble(
    text: String,
    isStreaming: Boolean,
    isSaved: Boolean,
    grounding: GeminiGroundingMetadata? = null,
    onOpenUrl: (String) -> Unit = {}
) {
    val latestText by rememberUpdatedState(text)
    var renderedText by remember { mutableStateOf(text) }

    LaunchedEffect(isStreaming) {
        if (!isStreaming) {
            renderedText = latestText
            return@LaunchedEffect
        }
        var lastEmitAtMs = 0L
        snapshotFlow { latestText }.collect { incoming ->
            if (incoming.isEmpty()) {
                renderedText = ""
                lastEmitAtMs = 0L
            } else {
                val throttleMs = streamingMarkdownThrottleMillis(incoming.length)
                val now = android.os.SystemClock.uptimeMillis()
                val waitMs = throttleMs - (now - lastEmitAtMs)
                if (waitMs > 0L) delay(waitMs)
                renderedText = latestText
                lastEmitAtMs = android.os.SystemClock.uptimeMillis()
            }
        }
    }
    LaunchedEffect(text, isStreaming) {
        if (!isStreaming) renderedText = text
    }

    Column(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DisableSelection {
            val statusColor = if (isStreaming) ZunoDesignTokens.StatusLive else if (isSaved) ZunoDesignTokens.StatusMuted else ZunoDesignTokens.StatusWarning
            val statusBg = if (isStreaming) ZunoDesignTokens.StatusLiveContainer else if (isSaved) ZunoDesignTokens.StatusMutedContainer else ZunoDesignTokens.StatusWarningContainer
            val statusBorder = if (isStreaming) ZunoDesignTokens.StatusLive.copy(alpha = 0.35f) else if (isSaved) ZunoDesignTokens.SubtleBorder else ZunoDesignTokens.StatusWarning.copy(alpha = 0.40f)
            Surface(shape = ZunoDesignTokens.PillShape, color = statusBg, border = BorderStroke(1.dp, statusBorder)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isStreaming) StreamingLiveDot(ZunoDesignTokens.StatusLive)
                    Text(if (isStreaming) "Gemini is responding..." else if (isSaved) "Partial response saved" else "Partial response (not saved)", style = MaterialTheme.typography.labelSmall, color = statusColor)
                }
            }
        }
        if (renderedText.isNotEmpty()) {
            SelectionContainer { MarkdownMessage(renderedText, onOpenUrl = onOpenUrl) }
            if (isStreaming) StreamingCursorPulse(MaterialTheme.colorScheme.primary, isRtlDominantText(renderedText))
        }
        if (grounding != null && grounding.sources.isNotEmpty()) {
            DisableSelection {
                GroundingSourcesSection(grounding, onOpenUrl)
            }
        }
    }
}

@Composable
private fun StreamingLiveDot(color: Color) {
    val t = rememberInfiniteTransition(label = "streamingLiveDot")
    val a by t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "streamingLiveDotAlpha")
    Box(Modifier.size(6.dp).clip(CircleShape).background(color.copy(alpha = a)))
}

@Composable
private fun StreamingCursorPulse(color: Color, isRtl: Boolean) {
    val t = rememberInfiniteTransition(label = "streamingCursorPulse")
    val a by t.animateFloat(0.30f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "streamingCursorAlpha")
    val scale by t.animateFloat(0.9f, 1.15f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "streamingCursorScale")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isRtl) Arrangement.End else Arrangement.Start) {
        Box(Modifier.width(10.dp).height(4.dp).clip(ZunoDesignTokens.PillShape).background(color.copy(alpha = a)).graphicsLayer(scaleX = scale, scaleY = scale))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageActionIconButton(
    imageVector: ImageVector,
    description: String,
    enabled: Boolean = true,
    selected: Boolean = false,
    tintOverride: Color? = null,
    onClick: () -> Unit
) {
    val tint = tintOverride ?: if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val active = selected || tintOverride != null
    val bg by animateColorAsState(if (active) tint.copy(alpha = 0.14f) else Color.Transparent, tween(ZunoMotionTokens.FastMs), label = "msgActionContainer")
    val stroke by animateColorAsState(if (active) tint.copy(alpha = 0.30f) else Color.Transparent, tween(ZunoMotionTokens.FastMs), label = "msgActionBorder")
    TooltipBox(positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(), tooltip = { PlainTooltip { Text(description) } }, state = rememberTooltipState()) {
        Surface(onClick = onClick, modifier = Modifier.minimumInteractiveComponentSize().size(38.dp), enabled = enabled, shape = ZunoDesignTokens.PillShape, color = bg, border = BorderStroke(1.dp, stroke)) {
            Box(contentAlignment = Alignment.Center) {
                Crossfade(targetState = imageVector, animationSpec = tween(ZunoMotionTokens.FastMs), label = "msgActionIcon") { icon ->
                    Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(18.dp), tint = tint.copy(alpha = if (enabled) 1f else 0.32f))
                }
            }
        }
    }
}

internal fun calculateThumbnailInSampleSize(
    width: Int,
    height: Int,
    requestedWidth: Int,
    requestedHeight: Int
): Int {
    if (width <= 0 || height <= 0) return 1
    val targetWidth = requestedWidth.coerceAtLeast(1)
    val targetHeight = requestedHeight.coerceAtLeast(1)
    var sampleSize = 1
    val halfWidth = width / 2
    val halfHeight = height / 2
    while (
        halfWidth / sampleSize >= targetWidth &&
        halfHeight / sampleSize >= targetHeight &&
        sampleSize <= Int.MAX_VALUE / 2
    ) {
        sampleSize *= 2
    }
    return sampleSize
}



/**
 * Builds the preceding-user-turn lookup once in O(n), rather than rescanning
 * every message prefix while LazyColumn composes individual rows.
 */
internal fun previousUserMessagesByMessageId(
    messages: List<MessageEntity>
): Map<String, MessageEntity> {
    val previousUsers = HashMap<String, MessageEntity>()
    var latestUserMessage: MessageEntity? = null

    messages.forEach { message ->
        if (message.role == "user") {
            latestUserMessage = message
        } else {
            latestUserMessage?.let { previousUsers[message.id] = it }
        }
    }
    return previousUsers
}
