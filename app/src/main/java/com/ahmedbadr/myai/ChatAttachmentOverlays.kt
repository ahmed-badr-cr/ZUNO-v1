package com.ahmedbadr.myai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ahmedbadr.myai.gemini.DocumentAttachmentCategory
import com.ahmedbadr.myai.gemini.GeminiDocumentAttachmentStore
import com.ahmedbadr.myai.gemini.GeminiImageAttachmentStore
import com.ahmedbadr.myai.gemini.StoredGeminiDocument
import com.ahmedbadr.myai.gemini.StoredGeminiImage
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.ZunoMarkdownTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max

private fun TextStyle.tabularNums(): TextStyle = copy(fontFeatureSettings = "tnum")

internal fun clampLightboxOffset(
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    containerWidthPx: Float,
    containerHeightPx: Float
): Pair<Float, Float> {
    if (scale <= 1f || containerWidthPx <= 0f || containerHeightPx <= 0f) return 0f to 0f
    val maxX = ((containerWidthPx * (scale - 1f)) / 2f).coerceAtLeast(0f)
    val maxY = ((containerHeightPx * (scale - 1f)) / 2f).coerceAtLeast(0f)
    return offsetX.coerceIn(-maxX, maxX) to offsetY.coerceIn(-maxY, maxY)
}

internal fun formatLightboxZoomLabel(scale: Float): String {
    val safeScale = scale.coerceAtLeast(1f)
    return String.format(Locale.US, "%.1fx · Reset", safeScale)
}

internal fun formatDocumentPreviewMeta(sizeFormatted: String, lineCount: Int): String {
    val safeLines = lineCount.coerceAtLeast(0)
    return if (safeLines <= 0) sizeFormatted else "$sizeFormatted · $safeLines ${if (safeLines == 1) "line" else "lines"}"
}

@Composable
internal fun ImageAttachmentLightboxDialog(
    image: StoredGeminiImage,
    imageStore: GeminiImageAttachmentStore,
    onDismiss: () -> Unit
) {
    val decodedResult by produceState<Result<Bitmap>?>(initialValue = null, image, imageStore) {
        value = withContext(Dispatchers.IO) {
            var bytes: ByteArray? = null
            try {
                bytes = imageStore.read(image)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid image dimensions" }
                val longestEdge = max(bounds.outWidth, bounds.outHeight).toLong()
                val targetWidth = (bounds.outWidth.toLong() * 1024L / longestEdge).toInt().coerceAtLeast(1)
                val targetHeight = (bounds.outHeight.toLong() * 1024L / longestEdge).toInt().coerceAtLeast(1)
                val options = BitmapFactory.Options().apply {
                    inSampleSize = calculateThumbnailInSampleSize(
                        bounds.outWidth, bounds.outHeight, targetWidth, targetHeight
                    )
                }
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    ?: throw IllegalStateException("Unable to decode image")
                Result.success(bitmap)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            } finally {
                bytes?.fill(0)
            }
        }
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var chromeVisible by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val scaleAnim = remember(image.fileName) { Animatable(1f) }
    val offsetXAnim = remember(image.fileName) { Animatable(0f) }
    val offsetYAnim = remember(image.fileName) { Animatable(0f) }

    fun resetTransform() {
        scope.launch { scaleAnim.animateTo(1f, tween(200)) }
        scope.launch { offsetXAnim.animateTo(0f, tween(200)) }
        scope.launch { offsetYAnim.animateTo(0f, tween(200)) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black)
                .onSizeChanged { containerSize = it }
        ) {
            when {
                decodedResult == null -> CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
                decodedResult?.isSuccess == true -> {
                    val bitmap = decodedResult!!.getOrThrow()
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = image.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                            .pointerInput(image.fileName) {
                                detectTapGestures(
                                    onTap = { chromeVisible = !chromeVisible },
                                    onDoubleTap = {
                                        if (scaleAnim.value > 1.05f) {
                                            resetTransform()
                                        } else {
                                            scope.launch { scaleAnim.animateTo(2.5f, tween(200)) }
                                            scope.launch { offsetXAnim.animateTo(0f, tween(200)) }
                                            scope.launch { offsetYAnim.animateTo(0f, tween(200)) }
                                        }
                                    }
                                )
                            }
                            .pointerInput(image.fileName) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scaleAnim.value * zoom).coerceIn(1f, 5f)
                                    val (nextX, nextY) = clampLightboxOffset(
                                        offsetXAnim.value + pan.x,
                                        offsetYAnim.value + pan.y,
                                        nextScale,
                                        containerSize.width.toFloat(),
                                        containerSize.height.toFloat()
                                    )
                                    scope.launch { scaleAnim.snapTo(nextScale) }
                                    scope.launch { offsetXAnim.snapTo(nextX) }
                                    scope.launch { offsetYAnim.snapTo(nextY) }
                                }
                            }
                            .graphicsLayer(
                                scaleX = scaleAnim.value,
                                scaleY = scaleAnim.value,
                                translationX = offsetXAnim.value,
                                translationY = offsetYAnim.value
                            )
                    )
                }
                else -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(42.dp))
                    Text("Unable to load image", color = Color.White.copy(alpha = 0.85f))
                }
            }

            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)))
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            image.displayName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            formatBytes(image.sizeBytes),
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall.tabularNums()
                        )
                    }
                    if (scaleAnim.value > 1.05f) {
                        Surface(
                            onClick = { resetTransform() },
                            shape = ZunoDesignTokens.PillShape,
                            color = Color.Black.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                                Text(formatLightboxZoomLabel(scaleAnim.value), color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"))
                            }
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close image preview", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DocumentAttachmentPreviewDialog(
    document: StoredGeminiDocument,
    documentStore: GeminiDocumentAttachmentStore,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val textResult by produceState<Result<String>?>(initialValue = null, document, documentStore) {
        value = if (document.category == DocumentAttachmentCategory.TEXT) {
            withContext(Dispatchers.IO) {
                try {
                    Result.success(documentStore.readTextContent(document))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Result.failure(error)
                }
            }
        } else null
    }
    var copied by remember(document) { mutableStateOf(false) }
    var wrapCodeLines by remember(document.fileName) { mutableStateOf(true) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    val content = textResult?.getOrNull().orEmpty()
    val loadedLineCount = if (content.isEmpty()) 0 else content.count { it == '\n' } + 1
    val extension = document.displayName.substringAfterLast('.', "").lowercase(Locale.US)
    val isCode = extension in CODE_FILE_EXTENSIONS
    val highlightedCode = remember(content, extension) {
        val rawTokens = ChatCodeHighlighter.tokenize(content, extension)
        val isolated = ChatCodeHighlighter.isolateRtlRunsForLtrDisplay(content, rawTokens)
        buildAnnotatedString {
            append(isolated.text)
            isolated.tokens.forEach { token ->
                val start = token.start.coerceIn(0, isolated.text.length)
                val end = token.end.coerceIn(start, isolated.text.length)
                if (start < end) {
                    val style = when (token.type) {
                        CodeTokenType.KEYWORD -> SpanStyle(color = ZunoMarkdownTokens.SyntaxKeyword, fontWeight = FontWeight.Medium)
                        CodeTokenType.STRING -> SpanStyle(color = ZunoMarkdownTokens.SyntaxString)
                        CodeTokenType.COMMENT -> SpanStyle(color = ZunoMarkdownTokens.SyntaxComment, fontStyle = FontStyle.Italic)
                        CodeTokenType.NUMBER -> SpanStyle(color = ZunoMarkdownTokens.SyntaxNumber)
                        CodeTokenType.TYPE_OR_ANNOTATION -> SpanStyle(color = ZunoMarkdownTokens.SyntaxTypeOrAnnotation)
                    }
                    addStyle(style, start, end)
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            onClick = {},
            modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 560.dp).fillMaxHeight(0.84f),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(shape = RoundedCornerShape(7.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(document.category.badgeLabel, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            document.displayName,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (textResult?.isSuccess == true) formatDocumentPreviewMeta(formatBytes(document.sizeBytes), loadedLineCount) else formatBytes(document.sizeBytes),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    if (document.category == DocumentAttachmentCategory.TEXT && textResult?.isSuccess == true) {
                        Surface(
                            onClick = {
                                clipboard.setText(AnnotatedString(content))
                                copied = true
                            },
                            shape = ZunoDesignTokens.PillShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder),
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp).padding(vertical = 1.dp)
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, contentDescription = null, tint = if (copied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (copied) "Copied" else "Copy", color = if (copied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (isCode && textResult?.isSuccess == true) {
                        Surface(
                            onClick = { wrapCodeLines = !wrapCodeLines },
                            shape = ZunoDesignTokens.PillShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder),
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(if (wrapCodeLines) "Wrap" else "No-Wrap", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close document preview")
                    }
                }
                HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = if (document.category == DocumentAttachmentCategory.TEXT && textResult?.isSuccess == true) Alignment.TopStart else Alignment.Center
                ) {
                    if (document.category == DocumentAttachmentCategory.TEXT) {
                        when {
                            textResult == null -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            textResult?.isFailure == true -> Text(
                                textResult?.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unable to load document text.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            else -> {
                                if (isCode) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        SelectionContainer {
                                            Text(
                                                text = highlightedCode,
                                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                                                    .then(if (wrapCodeLines) Modifier else Modifier.horizontalScroll(rememberScrollState())),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontFamily = FontFamily.Monospace,
                                                softWrap = wrapCodeLines,
                                                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr, lineHeight = 21.sp)
                                            )
                                        }
                                    }
                                } else {
                                    val isRtl = isRtlDominantText(content)
                                    val direction = if (isRtl) TextDirection.Rtl else TextDirection.Ltr
                                    CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                        SelectionContainer {
                                            Text(
                                                text = content,
                                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = direction, lineHeight = 21.sp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = CircleShape, color = ZunoDesignTokens.ChatAccentContainer) {
                                    Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, tint = ZunoDesignTokens.ChatAccent, modifier = Modifier.size(30.dp))
                                    }
                                }
                                Text(document.displayName, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                        Text(document.mimeType, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Surface(shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                        Text(formatBytes(document.sizeBytes), modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"))
                                    }
                                }
                                Text(
                                    "Inline text preview is currently available for text and code attachments. This ${document.category.badgeLabel} file is attached for Gemini analysis.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val CODE_FILE_EXTENSIONS = setOf(
    "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx", "json", "xml",
    "html", "css", "sql", "sh", "gradle", "yaml", "yml", "c", "cpp", "go", "rs"
)
