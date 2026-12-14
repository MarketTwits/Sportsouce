package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import com.markettwits.core_ui.items.components.buttons.*
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.profile.results.domain.*
import com.markettwits.sportsouce.start.presentation.common.components.*
import com.markettwits.sportsouce.start.presentation.result.model.*

@Composable
fun MemberResultDetailed(
    memberResult: MemberResult,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    personal: ResultPoster? = null,
    onShare: (() -> Unit)? = null,
) {
    val colors = SauceTheme.colors
    val points = remember(memberResult) { memberResult.timeline() }
    val poster = memberResult.poster(RaceEvent(), personal)
    SauceLazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(SauceSpacing.large)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                    Text(memberResult.name.replace("\\", "\n"), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    val meta = listOfNotNull(memberResult.distance.takeIf(String::isNotBlank),
                        memberResult.bodyNumber.takeIf(String::isNotBlank)?.let { "№ $it" })
                    if (meta.isNotEmpty()) Text(meta.joinToString("  ·  "), Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                Surface(shape = SauceShapes.card, color = colors.actionSoft, contentColor = colors.onActionSoft) {
                    Column(Modifier.fillMaxWidth().padding(SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        Text(if (poster != null) "Время на финише" else "Результат", Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge)
                        FinishTime(memberResult.result.ifBlank { memberResult.status?.uppercase() ?: "—" })
                        if (poster?.isBest == true) Text("Личный рекорд", Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall)
                        val facts = listOfNotNull(
                            (poster?.overall ?: raceRank(memberResult.place, memberResult.finishers))?.let { "Место" to it },
                            poster?.group?.let { "В группе" to it },
                            poster?.pace?.let { "Темп / км" to it },
                        )
                        if (facts.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(vertical = SauceSpacing.small), color = colors.onActionSoft.copy(alpha = .16f))
                            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                                facts.forEach { (label, value) ->
                                    Column(Modifier.width(IntrinsicSize.Max).padding(end = SauceSpacing.small)) {
                                        Text(label, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
                                        Text(value, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"))
                                    }
                                }
                            }
                        }
                    }
                }
                if (onShare != null && poster != null) SauceButton("Поделиться результатом", onShare)
                StartListFacts(listOf("Категория" to memberResult.group.replace("_", " · "), "Команда" to memberResult.team,
                    "Пол" to memberResult.sex, "Отставание" to memberResult.shift))
                if (points.isNotEmpty()) Text(if (memberResult.legacy) "Время по отрезкам" else "Контрольные точки", Modifier.fillMaxWidth().padding(vertical = SauceSpacing.small),
                    style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
        }
        itemsIndexed(points) { i, point -> CheckpointRow(point, i == 0, i == points.lastIndex) }
        item { SauceButton("Закрыть", onBackClick, Modifier.padding(top = SauceSpacing.small), variant = SauceButtonVariant.Text) }
    }
}

@Composable
private fun FinishTime(value: String) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val measure = rememberTextMeasurer()
        val type = MaterialTheme.typography
        val style = listOf(type.headlineLarge, type.headlineMedium, type.titleLarge, type.titleMedium, type.titleSmall)
            .map { it.copy(fontFeatureSettings = "tnum") }.firstOrNull { measure.measure(value, it).size.width <= constraints.maxWidth }
        Text(value, Modifier.fillMaxWidth(), style = style ?: type.bodyMedium)
    }
}

@Composable
private fun CheckpointRow(point: ResultCheckpoint, first: Boolean, last: Boolean) {
    val colors = SauceTheme.colors
    val accent = if (last) colors.success.content else colors.action
    val type = MaterialTheme.typography
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < SauceSizes.touchTarget * 5 * LocalDensity.current.fontScale
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            Box(Modifier.width(SauceSpacing.large).fillMaxHeight().drawBehind {
                val r = SauceSpacing.extraSmall.toPx()
                val p = Offset(center.x, size.height / 2)
                if (!first) drawLine(colors.border, Offset(p.x, 0f), p, r / 2)
                if (!last) drawLine(colors.border, p, Offset(p.x, size.height), r / 2)
                drawCircle(accent.copy(alpha = .15f), r * 2, p)
                drawCircle(accent, r, p)
            })
            Column(Modifier.weight(1f).padding(vertical = SauceSpacing.medium)) {
                val elapsed = point.elapsed.ifBlank { "—" }
                val timeStyle = type.titleSmall.copy(fontFeatureSettings = "tnum")
                if (stacked) {
                    Text(point.label, Modifier.fillMaxWidth(), style = type.bodyMedium, color = colors.textPrimary)
                    Text(elapsed, Modifier.fillMaxWidth(), style = timeStyle, color = accent)
                } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    Text(point.label, Modifier.weight(1f), style = type.bodyMedium, color = colors.textPrimary)
                    Text(elapsed, Modifier.weight(1.3f), style = timeStyle, color = accent, textAlign = TextAlign.End)
                }
                if (point.split.isNotBlank()) Text("Отрезок  " + point.split, Modifier.fillMaxWidth(),
                    style = type.bodySmall.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary,
                    textAlign = if (stacked) TextAlign.Start else TextAlign.End)
            }
        }
    }
}
