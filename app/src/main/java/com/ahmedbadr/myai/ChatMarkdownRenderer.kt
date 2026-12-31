package com.ahmedbadr.myai

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.ZunoMarkdownTokens
import com.ahmedbadr.myai.ui.theme.ZunoMotionTokens
import com.ahmedbadr.myai.ui.theme.tabularNums
import kotlinx.coroutines.delay




@Composable
private fun MarkdownDisplayMath(formula: String, isClosed: Boolean, highlightQuery: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(formula) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    val highlighted = remember(formula, highlightQuery) {
        buildAnnotatedString {
            append(formula)
            val query = highlightQuery.trim()
            if (query.isNotEmpty()) {
                var from = 0
                while (from <= formula.length - query.length) {
                    val start = formula.indexOf(query, from, ignoreCase = true)
                    if (start < 0) break
                    addStyle(SpanStyle(background = ZunoMarkdownTokens.SearchHighlightContainer, color = Color.White, fontWeight = FontWeight.SemiBold), start, start + query.length)
                    from = start + query.length
                }
            }
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = ZunoMarkdownTokens.DisplayMathContainer,
            border = BorderStroke(1.dp, if (!isClosed) ZunoDesignTokens.ChatAccentBorder else ZunoDesignTokens.SubtleBorder)
        ) {
            Column {
                DisableSelection {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Math", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!isClosed) {
                                Surface(color = ZunoDesignTokens.ChatAccentContainer, shape = ZunoDesignTokens.PillShape) {
                                    Text("Streaming…", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = ZunoDesignTokens.ChatAccent)
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier.clickable(onClick = {
                                clipboard.setText(AnnotatedString(formula))
                                copied = true
                            }),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Crossfade(targetState = copied, animationSpec = tween(ZunoMotionTokens.FastMs), label = "math-copy-icon") { isCopied ->
                                    Icon(
                                        imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.width(14.dp).height(14.dp),
                                        tint = if (isCopied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(if (copied) "Copied" else "Copy", style = MaterialTheme.typography.labelSmall, color = if (copied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val minFormulaWidth = maxWidth
                    val scrollState = rememberScrollState()
                    val fades = resolveHorizontalEdgeFadeState(scrollState.value, scrollState.maxValue)
                    Box(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState)) {
                        Box(
                            modifier = Modifier.widthIn(min = minFormulaWidth).padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = highlighted,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 16.5.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDirection = TextDirection.Ltr,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                ),
                                color = Color(0xFFEAF3FF)
                            )
                        }
                    }
                    if (fades.showStart) {
                        Box(modifier = Modifier.align(Alignment.CenterStart).width(12.dp).fillMaxHeight().background(Brush.horizontalGradient(listOf(ZunoMarkdownTokens.DisplayMathContainer, Color.Transparent))))
                    }
                    if (fades.showEnd) {
                        Box(modifier = Modifier.align(Alignment.CenterEnd).width(12.dp).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color.Transparent, ZunoMarkdownTokens.DisplayMathContainer))))
                    }
                }
            }
        }
    }
}

@Composable
internal fun MarkdownMessage(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    highlightQuery: String = "",
    onOpenUrl: ((String) -> Unit)? = null
) {
    val blocks = remember(markdown) { ChatMarkdownParser.parse(markdown) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is MarkdownBlock.Paragraph -> {
                    val isRtl = remember(block.text) { isRtlDominantText(block.text) }
                    CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Text(
                            text = rememberInlineMarkdown(block.text, highlightQuery, onOpenUrl),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp, textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr),
                            color = textColor
                        )
                    }
                }
                is MarkdownBlock.Heading -> {
                    val isRtl = remember(block.text) { isRtlDominantText(block.text) }
                    val headingStyle = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        3 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Text(
                            text = rememberInlineMarkdown(block.text, highlightQuery, onOpenUrl),
                            modifier = Modifier.padding(top = if (index > 0) { if (block.level <= 2) 8.dp else 6.dp } else 0.dp),
                            style = headingStyle.copy(fontWeight = FontWeight.SemiBold, textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr),
                            color = textColor
                        )
                    }
                }
                is MarkdownBlock.Code -> MarkdownCodeBlock(block.language, block.text, block.isClosed)
                is MarkdownBlock.Math -> MarkdownDisplayMath(block.formatted, block.isClosed, highlightQuery)
                is MarkdownBlock.BulletList -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    block.structuredItems.forEach { item ->
                        val isRtl = remember(item.text) { isRtlDominantText(item.text) }
                        CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = (item.indentLevel * 14).dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = item.markerNumber?.let { "$it." } ?: if (item.indentLevel == 0) "•" else "◦",
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(min = 24.dp),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                                        fontWeight = FontWeight.SemiBold
                                    ).let { markerStyle ->
                                        if (item.markerNumber != null) markerStyle.tabularNums() else markerStyle
                                    }
                                )
                                Text(
                                    text = rememberInlineMarkdown(item.text, highlightQuery, onOpenUrl),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp, textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr),
                                    color = textColor
                                )
                            }
                        }
                    }
                }
                is MarkdownBlock.Quote -> MarkdownQuoteBlock(
                    text = block.text,
                    textColor = secondaryTextColor,
                    highlightQuery = highlightQuery,
                    onOpenUrl = onOpenUrl
                )
                is MarkdownBlock.Table -> MarkdownTable(
                    headers = block.headers,
                    rows = block.rows,
                    textColor = textColor,
                    highlightQuery = highlightQuery,
                    onOpenUrl = onOpenUrl
                )
                MarkdownBlock.Divider -> HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
            }
        }
    }
}

@Composable
private fun MarkdownQuoteBlock(
    text: String,
    textColor: Color,
    highlightQuery: String,
    onOpenUrl: ((String) -> Unit)?
) {
    val isRtl = remember(text) { isRtlDominantText(text) }
    val primaryColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = ZunoMarkdownTokens.QuoteContainer,
        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().drawBehind {
                val verticalInset = 6.dp.toPx()
                val horizontalInset = 4.dp.toPx()
                val barWidth = 3.dp.toPx()
                val capsuleHeight = (size.height - verticalInset * 2f).coerceAtLeast(barWidth)
                val x = if (isRtl) size.width - horizontalInset - barWidth else horizontalInset
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(x, verticalInset),
                    size = Size(barWidth, capsuleHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }.padding(
                start = if (isRtl) 12.dp else 15.dp,
                end = if (isRtl) 15.dp else 12.dp,
                top = 8.dp,
                bottom = 8.dp
            )
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Text(
                    text = rememberInlineMarkdown(text, highlightQuery, onOpenUrl),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp, textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr),
                    color = textColor
                )
            }
        }
    }
}

@Composable
private fun MarkdownCodeBlock(language: String, code: String, isClosed: Boolean) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }
    var wrapLines by remember(code) { mutableStateOf(false) }
    val lineCount = remember(code) { code.count { it == '\n' } + 1 }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    val highlightedCode = remember(code, language) { buildHighlightedCode(code, language) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = ZunoMarkdownTokens.CodeBlockContainer,
            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
        ) {
            Column {
                DisableSelection {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ZunoMarkdownTokens.CodeBlockHeaderContainer
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 11.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        language.ifBlank { "Code" }.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (lineCount >= 4) {
                                        Text(
                                            "$lineCount lines",
                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                        )
                                    }
                                    if (!isClosed) {
                                        Surface(
                                            shape = ZunoDesignTokens.PillShape,
                                            color = ZunoDesignTokens.ChatAccentContainer
                                        ) {
                                            Text(
                                                "Streaming…",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ZunoDesignTokens.ChatAccent
                                            )
                                        }
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = { wrapLines = !wrapLines })
                                            .defaultMinSize(minHeight = 28.dp)
                                            .then(
                                                if (wrapLines) Modifier
                                                    .background(ZunoDesignTokens.ChatAccentContainer, RoundedCornerShape(8.dp))
                                                    .border(BorderStroke(1.dp, ZunoDesignTokens.ChatAccentBorder), RoundedCornerShape(8.dp))
                                                else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                            )
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Wrap",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (wrapLines) ZunoDesignTokens.ChatAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = {
                                                clipboard.setText(AnnotatedString(code))
                                                copied = true
                                            })
                                            .defaultMinSize(minHeight = 28.dp)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Crossfade(
                                            targetState = copied,
                                            animationSpec = tween(ZunoMotionTokens.FastMs),
                                            label = "codeCopyIcon"
                                        ) { isCopied ->
                                            Icon(
                                                imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.width(14.dp).height(14.dp),
                                                tint = if (isCopied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            if (copied) "Copied" else "Copy",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (copied) ZunoDesignTokens.StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                        }
                    }
                }
                if (wrapLines) {
                    Text(
                        text = highlightedCode,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp, textDirection = TextDirection.Ltr),
                        softWrap = true,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val scrollState = rememberScrollState()
                        val fades = resolveHorizontalEdgeFadeState(scrollState.value, scrollState.maxValue)
                        Box(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState)) {
                            Text(
                                text = highlightedCode,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp, textDirection = TextDirection.Ltr),
                                softWrap = false,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        if (fades.showStart) {
                            Box(
                                modifier = Modifier.align(Alignment.CenterStart).width(16.dp).fillMaxHeight()
                                    .background(Brush.horizontalGradient(listOf(ZunoMarkdownTokens.CodeBlockContainer, Color.Transparent)))
                            )
                        }
                        if (fades.showEnd) {
                            Box(
                                modifier = Modifier.align(Alignment.CenterEnd).width(16.dp).fillMaxHeight()
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, ZunoMarkdownTokens.CodeBlockContainer)))
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildHighlightedCode(code: String, language: String): AnnotatedString {
    val rawTokens = ChatCodeHighlighter.tokenize(code, language)
    val isolated = ChatCodeHighlighter.isolateRtlRunsForLtrDisplay(code, rawTokens)
    return buildAnnotatedString {
        append(isolated.text)
        isolated.tokens.forEach { token ->
            val style = when (token.type) {
                CodeTokenType.KEYWORD -> SpanStyle(color = ZunoMarkdownTokens.SyntaxKeyword, fontWeight = FontWeight.Medium)
                CodeTokenType.STRING -> SpanStyle(color = ZunoMarkdownTokens.SyntaxString)
                CodeTokenType.COMMENT -> SpanStyle(color = ZunoMarkdownTokens.SyntaxComment, fontStyle = FontStyle.Italic)
                CodeTokenType.NUMBER -> SpanStyle(color = ZunoMarkdownTokens.SyntaxNumber)
                CodeTokenType.TYPE_OR_ANNOTATION -> SpanStyle(color = ZunoMarkdownTokens.SyntaxTypeOrAnnotation)
            }
            addStyle(style, token.start, token.end)
        }
    }
}

internal fun calculateResponsiveTableColumnWidthsDp(
    naturalWidthsDp: List<Int>,
    availableWidthDp: Int
): List<Int> {
    if (naturalWidthsDp.isEmpty()) return emptyList()
    val maxColCap = if (availableWidthDp >= 480) 256 else 200
    val clamped = naturalWidthsDp.map { it.coerceIn(104, maxColCap) }
    val totalNatural = clamped.sum()
    if (availableWidthDp > 0 && totalNatural < availableWidthDp) {
        val scale = availableWidthDp.toDouble() / totalNatural.toDouble()
        val expanded = clamped.map { (it * scale).toInt().coerceAtLeast(104) }.toMutableList()
        val diff = availableWidthDp - expanded.sum()
        if (diff > 0) {
            val widestIndex = expanded.indices.maxByOrNull { expanded[it] } ?: expanded.lastIndex
            expanded[widestIndex] += diff
        }
        return expanded
    }
    return clamped
}

@Composable
private fun MarkdownTable(
    headers: List<String>,
    rows: List<List<String>>,
    textColor: Color,
    highlightQuery: String,
    onOpenUrl: ((String) -> Unit)?
) {
    val naturalWidthsDp = remember(headers, rows) {
        headers.indices.map { colIndex ->
            val maxChars = (listOf(headers[colIndex]) + rows.map { it.getOrElse(colIndex) { "" } })
                .maxOfOrNull { it.length } ?: 0
            maxChars * 7 + 28
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ZunoMarkdownTokens.TableContainer,
        border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columnWidths = remember(naturalWidthsDp, maxWidth) {
                calculateResponsiveTableColumnWidthsDp(naturalWidthsDp, maxWidth.value.toInt()).map { it.dp }
            }
            val tableScrollState = rememberScrollState()
            val fades = resolveHorizontalEdgeFadeState(tableScrollState.value, tableScrollState.maxValue)
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.horizontalScroll(tableScrollState)) {
                    Row(
                        modifier = Modifier.height(IntrinsicSize.Min).background(ZunoMarkdownTokens.TableHeaderContainer),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        headers.forEachIndexed { colIndex, cellText ->
                            MarkdownTableCell(
                                cellText = cellText,
                                width = columnWidths[colIndex],
                                textColor = textColor,
                                highlightQuery = highlightQuery,
                                onOpenUrl = onOpenUrl,
                                header = true
                            )
                            if (colIndex != headers.lastIndex) VerticalDivider(color = ZunoDesignTokens.HairlineDivider)
                        }
                    }
                    HorizontalDivider(color = ZunoDesignTokens.ElevatedBorder, thickness = 1.dp)
                    rows.forEachIndexed { rowIndex, row ->
                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min).background(
                                if (rowIndex % 2 == 0) ZunoMarkdownTokens.TableContainer
                                else ZunoMarkdownTokens.TableStripedRowContainer
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            headers.indices.forEach { colIndex ->
                                MarkdownTableCell(
                                    cellText = row.getOrElse(colIndex) { "" },
                                    width = columnWidths[colIndex],
                                    textColor = textColor,
                                    highlightQuery = highlightQuery,
                                    onOpenUrl = onOpenUrl,
                                    header = false
                                )
                                if (colIndex != headers.lastIndex) VerticalDivider(color = ZunoDesignTokens.HairlineDivider)
                            }
                        }
                        if (rowIndex != rows.lastIndex) HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                    }
                }
                if (fades.showStart) {
                    Box(
                        modifier = Modifier.align(Alignment.CenterStart).width(16.dp).fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(ZunoMarkdownTokens.TableContainer, Color.Transparent)))
                    )
                }
                if (fades.showEnd) {
                    Box(
                        modifier = Modifier.align(Alignment.CenterEnd).width(16.dp).fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, ZunoMarkdownTokens.TableContainer)))
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownTableCell(
    cellText: String,
    width: androidx.compose.ui.unit.Dp,
    textColor: Color,
    highlightQuery: String,
    onOpenUrl: ((String) -> Unit)?,
    header: Boolean
) {
    val cellRtl = remember(cellText) { isRtlDominantText(cellText) }
    Box(modifier = Modifier.width(width).fillMaxHeight().padding(horizontal = 10.dp, vertical = 8.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides if (cellRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Text(
                text = rememberInlineMarkdown(cellText, highlightQuery, onOpenUrl),
                style = (if (header) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall)
                    .copy(fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal, textDirection = if (cellRtl) TextDirection.Rtl else TextDirection.Ltr),
                color = textColor
            )
        }
    }
}

@Composable
private fun rememberInlineMarkdown(
    source: String,
    highlightQuery: String,
    onOpenUrl: ((String) -> Unit)?
): AnnotatedString {
    val linkColor = MaterialTheme.colorScheme.primary
    val parsedNodes = remember(source) { parseInlineMarkdown(source) }
    return remember(source, highlightQuery, onOpenUrl, linkColor, parsedNodes) {
        buildAnnotatedString {
            fun appendNodes(nodes: List<InlineMarkdownNode>) {
                nodes.forEach { node ->
                    when (node) {
                        is InlineMarkdownNode.Text -> append(node.text)
                        is InlineMarkdownNode.Math -> withStyle(
                            SpanStyle(
                                color = ZunoMarkdownTokens.InlineMathContent,
                                background = ZunoMarkdownTokens.InlineMathContainer,
                                fontWeight = FontWeight.Medium
                            )
                        ) { append(node.displayText) }
                        is InlineMarkdownNode.Code -> withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 0.92.em,
                                background = ZunoMarkdownTokens.InlineCodeContainer,
                                color = ZunoMarkdownTokens.InlineCodeContent
                            )
                        ) { append(node.text) }
                        is InlineMarkdownNode.Link -> withLink(
                            LinkAnnotation.Url(
                                url = node.url,
                                styles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                                linkInteractionListener = onOpenUrl?.let { open ->
                                    LinkInteractionListener { open(node.url) }
                                }
                            )
                        ) { append(node.label) }
                        is InlineMarkdownNode.Styled -> {
                            val style = when (node.style) {
                                InlineMarkdownStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                                InlineMarkdownStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                                InlineMarkdownStyle.BOLD_ITALIC -> SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
                                InlineMarkdownStyle.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                            }
                            withStyle(style) { appendNodes(node.children) }
                        }
                    }
                }
            }
            appendNodes(parsedNodes)
            val query = highlightQuery.trim()
            if (query.isNotEmpty()) {
                val content = toAnnotatedString().text
                var searchFrom = 0
                while (searchFrom <= content.length - query.length) {
                    val start = content.indexOf(query, searchFrom, ignoreCase = true)
                    if (start < 0) break
                    addStyle(
                        SpanStyle(background = ZunoMarkdownTokens.SearchHighlightContainer, color = Color.White, fontWeight = FontWeight.SemiBold),
                        start,
                        start + query.length
                    )
                    searchFrom = start + query.length
                }
            }
        }
    }
}
