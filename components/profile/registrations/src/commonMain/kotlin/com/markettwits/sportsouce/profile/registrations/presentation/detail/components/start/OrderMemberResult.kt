package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderMemberResult
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.OrderInfoLine
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs.OrderSectionHeading

private val missingValue = Regex("""(?:[+-]?\s*0+(?::0+){0,2}(?:[.,]0+)?|[-–—]|null|n/a)""", RegexOption.IGNORE_CASE)

internal fun String.resultValue(): String? = trim().takeUnless { it.isEmpty() || missingValue.matches(it) }

private val nonFinishStatuses = setOf("DNF", "DNS", "DSQ", "DQ")

internal fun StartOrderMemberResult.rankedPlace(): Int? =
    place.takeIf { it > 0 && result.trim().uppercase() !in nonFinishStatuses }

@Composable
fun MemberResultsCard(result: StartOrderMemberResult, modifier: Modifier = Modifier) {
    val finish = result.result.resultValue()
    val rank = result.rankedPlace()?.toString()
    val status = finish?.uppercase()?.takeIf { it in nonFinishStatuses }
    val bib = result.bodyNumber.resultValue()
    val gap = result.shift.resultValue()?.takeIf { status == null }
    val laps = remember(result.circles) {
        // Arrays are decoded with one-based keys. Older objects may start with a zero key.
        val offset = if (0 in result.circles) 1 else 0
        result.circles.entries.sortedBy { it.key }.mapNotNull { (number, raw) ->
            raw.resultValue()?.let { number + offset to it }
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        val category = remember(result.distance) {
            result.distance.split('_').map(String::trim).filter(String::isNotEmpty).joinToString(" · ")
        }
        OrderSectionHeading(category.ifEmpty { "Результат" })
        if (status != null) {
            SauceStatusBadge(status, tone = if (status == "DSQ" || status == "DQ") SauceStatusTone.Danger else SauceStatusTone.Warning)
        } else if (finish != null || rank != null) {
            BoxWithConstraints(Modifier.fillMaxWidth().background(SauceTheme.colors.surfaceSubtle, SauceShapes.field)
                .padding(SauceSpacing.medium)) {
                if (maxWidth < SauceSizes.touchTarget * 5 * LocalDensity.current.fontScale) {
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                        if (finish != null) ResultMetric("Время", finish)
                        if (rank != null) ResultMetric("Место", rank)
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                        if (finish != null) ResultMetric("Время", finish, Modifier.weight(2f))
                        if (rank != null) ResultMetric("Место", rank, Modifier.weight(1f))
                    }
                }
            }
        }
        if (bib != null) OrderInfoLine("Стартовый номер", bib)
        if (gap != null) OrderInfoLine("Отставание от лидера", gap)
        if (laps.isNotEmpty()) {
            OrderSectionHeading("Круги")
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stacked = maxWidth < SauceSizes.touchTarget * 5 * LocalDensity.current.fontScale
                Column {
                    laps.forEachIndexed { index, (number, time) ->
                        LapRow(number, time, index == 0, index == laps.lastIndex, stacked, finish != null && status == null)
                    }
                }
            }
        } else if (finish == null && rank == null && gap == null) {
            Text("Нет данных о результате", style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun ResultMetric(label: String, value: String, modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = type.bodySmall, color = SauceTheme.colors.textSecondary)
        BoxWithConstraints {
            val measure = rememberTextMeasurer()
            val style = listOf(type.titleLarge, type.titleMedium, type.titleSmall, type.bodyMedium)
                .map { it.copy(fontFeatureSettings = "tnum") }
                .firstOrNull { measure.measure(value, it).size.width <= constraints.maxWidth }
            Text(value, style = style ?: type.bodyMedium, color = SauceTheme.colors.textPrimary)
        }
    }
}

@Composable
private fun LapRow(number: Int, time: String, first: Boolean, last: Boolean, stacked: Boolean, finished: Boolean) {
    val colors = SauceTheme.colors
    val accent = if (last && finished) colors.success.content else colors.action
    val type = MaterialTheme.typography
    val timeStyle = type.titleSmall.copy(fontFeatureSettings = "tnum")
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.drawBehind {
        val radius = SauceSpacing.extraSmall.toPx()
        val point = Offset(SauceSpacing.small.toPx(), center.y)
        if (!first) drawLine(colors.border, point.copy(y = 0f), point, radius / 2)
        if (!last) drawLine(colors.border, point, point.copy(y = size.height), radius / 2)
        drawCircle(accent.copy(alpha = .15f), radius * 2, point)
        drawCircle(accent, radius, point)
    }.padding(start = SauceSpacing.extraLarge, top = SauceSpacing.small, bottom = SauceSpacing.small),
        verticalAlignment = Alignment.CenterVertically) {
        if (stacked) {
            Column {
                Text("Круг $number", style = type.bodyMedium, color = colors.textPrimary)
                Text(time, style = timeStyle, color = accent)
            }
        } else {
            Text("Круг $number", Modifier.weight(1f), style = type.bodyMedium, color = colors.textPrimary)
            Text(time, style = timeStyle, color = accent)
        }
    }
}
