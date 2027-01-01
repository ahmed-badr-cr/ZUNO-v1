package com.ahmedbadr.myai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.gemini.ModelCapability
import com.ahmedbadr.myai.gemini.ModelUsageSnapshot
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import java.text.NumberFormat
import java.util.Locale

internal fun formatUsageReadyAccountsBadge(readyCount: Int, totalCount: Int): String {
    val safeTotal = totalCount.coerceAtLeast(0)
    val safeReady = readyCount.coerceIn(0, safeTotal)
    return "$safeReady/$safeTotal ready"
}

private fun TextStyle.tabularNums(): TextStyle = copy(fontFeatureSettings = "tnum")

@Composable
internal fun ModelUsagePanel(
    capability: ModelCapability,
    snapshot: ModelUsageSnapshot?,
    hasAccount: Boolean,
    selectedAccountLabel: String? = null,
    smartApiPoolEnabled: Boolean = false,
    poolSummary: PoolAggregateUsageSummary? = null
) {
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }
    ZunoSettingsCard {
        ZunoSectionHeader(
            icon = Icons.Rounded.BarChart,
            title = "Usage for this model",
            subtitle = if (hasAccount && !selectedAccountLabel.isNullOrBlank()) "Account: $selectedAccountLabel" else null
        )
        if (hasAccount && snapshot != null) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val limit = capability.requestsPerDay
                UsageStatTile(
                    modifier = Modifier.weight(1f),
                    label = "Requests today",
                    primaryValue = if (limit != null) "${numberFormat.format(snapshot.requestsToday)} / ${numberFormat.format(limit)}" else numberFormat.format(snapshot.requestsToday),
                    secondaryValue = if (limit != null) "${numberFormat.format((limit - snapshot.requestsToday).coerceAtLeast(0))} left" else "No daily cap",
                    progressFraction = limit?.let { if (it > 0) snapshot.requestsToday.toFloat() / it.toFloat() else 0f }
                )
                val minuteLimit = capability.requestsPerMinute
                UsageStatTile(
                    modifier = Modifier.weight(1f),
                    label = "Requests / 60s",
                    primaryValue = if (minuteLimit != null) "${numberFormat.format(snapshot.requestsLastMinute)} / ${numberFormat.format(minuteLimit)}" else numberFormat.format(snapshot.requestsLastMinute),
                    secondaryValue = if (minuteLimit != null) "${numberFormat.format((minuteLimit - snapshot.requestsLastMinute).coerceAtLeast(0))} left" else "Last minute",
                    progressFraction = minuteLimit?.let { if (it > 0) snapshot.requestsLastMinute.toFloat() / it.toFloat() else 0f }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tokenLimit = capability.tokensPerMinute
                UsageStatTile(
                    modifier = Modifier.weight(1f),
                    label = "Tokens / 60s",
                    primaryValue = if (tokenLimit != null && snapshot.hasTokenUsageData) numberFormat.format(snapshot.tokensLastMinute) else if (snapshot.hasTokenUsageData) numberFormat.format(snapshot.tokensLastMinute) else "Waiting",
                    secondaryValue = if (tokenLimit != null && snapshot.hasTokenUsageData) "of ${numberFormat.format(tokenLimit)}" else if (snapshot.hasTokenUsageData) "Last minute" else "First report",
                    progressFraction = if (tokenLimit != null && snapshot.hasTokenUsageData) {
                        if (tokenLimit > 0) snapshot.tokensLastMinute.toFloat() / tokenLimit.toFloat() else 0f
                    } else null
                )
                UsageStatTile(
                    modifier = Modifier.weight(1f),
                    label = "Tokens today",
                    primaryValue = if (snapshot.hasTokenUsageData) numberFormat.format(snapshot.tokensToday) else "—",
                    secondaryValue = if (snapshot.hasTokenUsageData) "Reported today" else "Not reported yet"
                )
            }
        } else {
            Text("Choose an API account to start tracking this app's usage.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (smartApiPoolEnabled && poolSummary != null && poolSummary.accountCount > 1) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Smart API Pool total", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val readyColor = if (poolSummary.readyAccountCount == poolSummary.accountCount) ZunoDesignTokens.StatusSuccess else ZunoDesignTokens.StatusWarning
                Surface(
                    shape = RoundedCornerShape(50),
                    color = readyColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        formatUsageReadyAccountsBadge(poolSummary.readyAccountCount, poolSummary.accountCount),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        fontWeight = FontWeight.SemiBold,
                        color = readyColor
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val dailyLimit = capability.requestsPerDay
                val combinedLimit = dailyLimit?.toLong()?.times(poolSummary.accountCount)
                UsageStatTile(
                    modifier = Modifier.weight(1f),
                    label = "Combined today",
                    primaryValue = if (combinedLimit != null) "${numberFormat.format(poolSummary.requestsTodayTotal)} / ${numberFormat.format(combinedLimit)}" else numberFormat.format(poolSummary.requestsTodayTotal),
                    secondaryValue = if (combinedLimit != null) "Across ${poolSummary.accountCount} accounts" else "No daily cap",
                    progressFraction = combinedLimit?.let { if (it > 0L) poolSummary.requestsTodayTotal.toFloat() / it.toFloat() else 0f }
                )
                UsageStatTile(
                    modifier = Modifier.weight(1f),
                    label = "Combined / 60s",
                    primaryValue = numberFormat.format(poolSummary.requestsLastMinuteTotal),
                    secondaryValue = "Across all accounts"
                )
            }
            if (poolSummary.hasTokenUsageData) {
                UsageStatTile(
                    modifier = Modifier.fillMaxWidth(),
                    label = "Combined tokens today",
                    primaryValue = numberFormat.format(poolSummary.tokensTodayTotal),
                    secondaryValue = "Reported across the pool"
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "App-only estimate: activity from AI Studio or other apps using the same API project is not included. Quotas are based on your 15 Dec 2026 snapshot and may change. Daily requests reset at midnight Pacific time.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun UsageStatTile(
    modifier: Modifier = Modifier,
    label: String,
    primaryValue: String,
    secondaryValue: String? = null,
    progressFraction: Float? = null
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(primaryValue, style = MaterialTheme.typography.titleMedium.tabularNums(), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            secondaryValue?.let { Text(it, style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            progressFraction?.let { raw ->
                val progressFractionClamped = raw.coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                    targetValue = progressFractionClamped,
                    animationSpec = tween(220),
                    label = "usageStatProgress"
                )
                val barColor = when {
                    progressFractionClamped >= 0.95f -> MaterialTheme.colorScheme.error
                    progressFractionClamped >= 0.80f -> ZunoDesignTokens.StatusWarning
                    else -> MaterialTheme.colorScheme.primary
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp).height(5.dp).clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
    }
}
