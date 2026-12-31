package com.ahmedbadr.myai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.ZunoMotionTokens

internal enum class ZunoCardVariant { DEFAULT, ELEVATED, SUBTLE }

@Composable
internal fun ZunoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    verticalSpacing: Dp = 12.dp,
    variant: ZunoCardVariant = ZunoCardVariant.DEFAULT,
    specularTopBorder: Boolean = (variant == ZunoCardVariant.ELEVATED),
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedContainerColor = if (containerColor != Color.Unspecified) {
        containerColor
    } else {
        when (variant) {
            ZunoCardVariant.DEFAULT -> MaterialTheme.colorScheme.surfaceContainer
            ZunoCardVariant.ELEVATED -> MaterialTheme.colorScheme.surfaceContainerHigh
            ZunoCardVariant.SUBTLE -> MaterialTheme.colorScheme.surfaceContainerLow
        }
    }
    val resolvedBorderColor = if (borderColor != Color.Unspecified) {
        borderColor
    } else {
        when (variant) {
            ZunoCardVariant.DEFAULT -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ZunoCardVariant.ELEVATED -> ZunoDesignTokens.ElevatedBorder
            ZunoCardVariant.SUBTLE -> ZunoDesignTokens.SubtleBorder
        }
    }
    val cardShape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier
            .clip(cardShape)
            .then(
                if (specularTopBorder) {
                    Modifier
                        .background(ZunoDesignTokens.ElevatedSurfaceSheen)
                        .drawWithContent {
                            drawContent()
                            drawLine(
                                color = ZunoDesignTokens.SpecularTopBorder,
                                start = Offset(0f, 0.5.dp.toPx()),
                                end = Offset(size.width, 0.5.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                } else {
                    Modifier
                }
            ),
        shape = cardShape,
        color = resolvedContainerColor,
        border = BorderStroke(1.dp, resolvedBorderColor)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content
        )
    }
}

@Composable
internal fun ZunoSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(MaterialTheme.shapes.small)
                .background(iconContainerColor)
                .border(1.dp, iconTint.copy(alpha = 0.22f), MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing?.invoke()
    }
}

@Composable
internal fun ZunoSelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null,
    showStatusDot: Boolean = false
) {
    val targetContainerColor = if (selected) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val targetBorderColor = if (selected) accentColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val targetContentColor = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
    val animatedContainerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(durationMillis = ZunoMotionTokens.FastMs),
        label = "zunoSelectablePillContainer"
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = ZunoMotionTokens.FastMs),
        label = "zunoSelectablePillBorder"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = tween(durationMillis = ZunoMotionTokens.FastMs),
        label = "zunoSelectablePillContent"
    )
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = ZunoDesignTokens.PillShape,
        color = animatedContainerColor,
        contentColor = animatedContentColor,
        border = BorderStroke(1.dp, animatedBorderColor)
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 38.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (leadingIcon != null) {
                androidx.compose.material3.Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = animatedContentColor
                )
            } else if (showStatusDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(animatedContentColor, CircleShape)
                )
            }
            Text(
                text = label,
                color = animatedContentColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
