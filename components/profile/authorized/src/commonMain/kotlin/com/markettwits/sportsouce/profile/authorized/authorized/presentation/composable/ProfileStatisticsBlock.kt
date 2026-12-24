package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.profile.authorized.authorized.domain.*
import com.markettwits.sportsouce.profile.results.domain.ResultCategory
import com.markettwits.sportsouce.profile.results.domain.ResultsSummary
import com.markettwits.sportsouce.profile.results.domain.resultTime
import kotlin.math.roundToInt

@Composable
internal fun ProfileStatisticsBlock(
    statistics: ProfileStatistics,
    summary: ResultsSummary?,
    onClickResults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SauceTheme.colors
    val haptics = rememberSauceHaptics()
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val reveal = remember { Animatable(if (minimal) 1f else 0f) }
    LaunchedEffect(minimal) {
        if (minimal) reveal.snapTo(1f)
        else reveal.animateTo(1f, tween(SauceMotion.progressMillis + SauceMotion.resizeMillis, easing = SauceMotion.feedbackEasing))
    }
    val groups = statistics.groups
    var choice by rememberSaveable { mutableStateOf<String?>(null) }
    val active = groups.find { it.sport.name == choice && groups.size > 1 }
    fun select(sport: ProfileSport?) {
        choice = if (sport == active?.sport) null else sport?.name
        haptics.selection()
    }
    val palette = listOf(colors.action, colors.success.content, colors.warning.content,
        colors.danger.content, colors.brand, colors.textMuted)
    val accent = palette[groups.indexOf(active).coerceAtLeast(0)]
    val best = remember(summary, active) { summary?.latestBest(active?.sport) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically) {
            Text("Моя статистика", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary)
            statistics.years.lastOrNull()?.let { year ->
                Text("С $year года", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            }
        }
        OnBackgroundCard {
            Column(Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(accent.copy(alpha = .065f), accent.copy(alpha = 0f))))
                .then(if (minimal) Modifier else Modifier.animateContentSize(SauceMotion.resize()))
                .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small)) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val scale = LocalDensity.current.fontScale
                    val stack = maxWidth < SauceSizes.touchTarget * 6 * scale
                    val chart = @Composable {
                        RegistrationArc(statistics, active, palette, reveal, minimal) { select(null) }
                    }
                    val legend = @Composable {
                        SportLegend(groups, active, palette, ::select)
                    }
                    if (stack) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        chart()
                        legend()
                    } else Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { chart() }
                        Box(Modifier.weight(1f)) { legend() }
                    }
                }
                if (statistics.years.isNotEmpty()) {
                    MonthChart(statistics, active?.sport, accent, reveal, minimal)
                }
                if (best != null) {
                    HorizontalDivider(Modifier.padding(vertical = SauceSpacing.small), color = colors.border)
                    PersonalRecord(best, onClickResults)
                }
            }
        }
    }
}

@Composable
private fun SportLegend(
    groups: List<SportRegistrations>,
    active: SportRegistrations?,
    palette: List<Color>,
    onSelect: (ProfileSport) -> Unit,
) {
    val colors = SauceTheme.colors
    Column(Modifier.fillMaxWidth()) {
        groups.forEachIndexed { index, group ->
            val highlighted = active == group
            val color = palette[index]
            val row = @Composable {
                Row(Modifier.fillMaxWidth().background(color.copy(alpha = if (highlighted) .13f else 0f), SauceShapes.field)
                    .padding(SauceSpacing.small), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    Box(Modifier.size(SauceSpacing.small).background(color, SauceShapes.button))
                    Text(group.sport.title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    if (groups.size > 1) Text(group.dates.size.toString(), style = MaterialTheme.typography.titleSmall,
                        color = if (highlighted) color else colors.textPrimary)
                }
            }
            if (groups.size == 1) row()
            else SauceClickTarget(
                onClick = { onSelect(group.sport) },
                modifier = Modifier.fillMaxWidth().semantics { selected = highlighted },
                onClickLabel = if (highlighted) "Все виды спорта" else "Выбрать вид спорта",
            ) { row() }
        }
    }
}

@Composable
private fun RegistrationArc(
    statistics: ProfileStatistics,
    active: SportRegistrations?,
    palette: List<Color>,
    reveal: Animatable<Float, AnimationVector1D>,
    minimal: Boolean,
    reset: () -> Unit,
) {
    val count = active?.dates?.size ?: statistics.total
    val number = animateIntAsState(count, if (minimal) snap() else SauceMotion.resize())
    val progress = statistics.groups.map {
        animateFloatAsState(if (active == null || it == active) 1f else .2f, if (minimal) snap() else SauceMotion.feedback())
    }
    val scale = LocalDensity.current.fontScale
    val width = SauceSizes.touchTarget * 3.5f * scale.coerceIn(1f, 1.85f)
    val chart = @Composable {
        Box(Modifier.width(width).padding(vertical = SauceSpacing.small), contentAlignment = Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(2f)) {
                val stroke = size.width * .064f
                val diameter = size.width - stroke
                val origin = Offset(stroke / 2, stroke / 2)
                val style = Stroke(stroke, cap = StrokeCap.Round)
                val gap = 11f
                val available = 180f - gap * (statistics.groups.size - 1)
                var angle = 0f
                statistics.groups.forEachIndexed { i, group ->
                    val sweep = available * group.dates.size / statistics.total
                    val shown = (reveal.value * 180f - angle).coerceIn(0f, sweep)
                    if (shown > 0) drawArc(palette[i], 180f + angle, shown, false, origin,
                        Size(diameter, diameter), alpha = progress[i].value, style = style)
                    angle += sweep + gap
                }
            }
            Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                val value by remember { derivedStateOf { (number.value * reveal.value).roundToInt() } }
                Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
                Text(registrationLabel(count), style = MaterialTheme.typography.labelSmall,
                    color = SauceTheme.colors.textSecondary)
            }
        }
    }
    if (active == null) chart()
    else SauceClickTarget(onClick = reset, onClickLabel = "Все виды спорта") { chart() }
}

private fun registrationLabel(count: Int) = when {
    count % 100 in 11..14 -> "регистраций"
    count % 10 == 1 -> "регистрация"
    count % 10 in 2..4 -> "регистрации"
    else -> "регистраций"
}

@Composable
private fun PersonalRecord(best: ResultCategory, onClick: () -> Unit) {
    val colors = SauceTheme.colors
    val sport = best.profileSport().takeUnless { it == ProfileSport.Other }?.title
    SauceClickTarget(onClick, Modifier.fillMaxWidth(), onClickLabel = "Мои результаты") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            Box(Modifier.size(SauceSizes.compactButtonSurface).background(colors.actionSoft, SauceShapes.field),
                contentAlignment = Alignment.Center) {
                Icon(SauceIcons.Stopwatch, null, Modifier.size(SauceSizes.iconSmall), tint = colors.action)
            }
            Column(Modifier.weight(1f)) {
                Text("Личный рекорд", style = MaterialTheme.typography.labelLarge)
                Text(listOfNotNull(sport, best.label.takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Text(resultTime(best.best?.seconds), style = MaterialTheme.typography.titleMedium)
        }
    }
}

private val months = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")

@Composable
private fun MonthChart(
    statistics: ProfileStatistics,
    sport: ProfileSport?,
    accent: Color,
    reveal: Animatable<Float, AnimationVector1D>,
    minimal: Boolean,
) {
    val colors = SauceTheme.colors
    val haptics = rememberSauceHaptics()
    val years = remember(statistics, sport) {
        if (sport == null) statistics.years
        else statistics.groups.first { it.sport == sport }.dates.mapNotNull { it?.year }.distinct().sortedDescending()
    }
    if (years.isEmpty()) return
    var choice by rememberSaveable(sport) { mutableStateOf<Int?>(null) }
    val index = years.indexOf(choice).coerceAtLeast(0)
    val year = years[index]
    val counts = remember(statistics, sport, year) { statistics.monthly(year, sport) }
    val peak = counts.max().coerceAtLeast(1)
    val large = LocalDensity.current.fontScale > 1.4f || peak >= 100
    @Composable fun arrow(step: Int) {
        val target = years.getOrNull(index + step)
        SauceClickTarget(
            onClick = { choice = target; haptics.selection() }, enabled = target != null,
            shape = SauceShapes.button,
        ) {
            Icon(if (step > 0) SauceIcons.Previous else SauceIcons.Next,
                if (step > 0) "Предыдущий год" else "Следующий год",
                Modifier.align(Alignment.Center).size(SauceSizes.iconSmall),
                tint = if (target == null) colors.disabledContent else colors.action)
        }
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically) {
        Text("По дате старта", style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (years.size > 1) arrow(1)
            Text(year.toString(), Modifier.padding(vertical = SauceSpacing.small),
                style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            if (years.size > 1) arrow(-1)
        }
    }
    val track = colors.border
    val description = counts.mapIndexedNotNull { i, value ->
        if (value > 0) "${months[i]} — $value" else null
    }.joinToString(", ").ifEmpty { "Нет регистраций" }
    Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
        counts.indices.chunked(if (large) 6 else 12).forEach { indices ->
            Row(Modifier.fillMaxWidth()) {
                for (i in indices) {
                    val count = counts[i]
                    val ratio = animateFloatAsState(count.toFloat() / peak, if (minimal) snap() else SauceMotion.resize())
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (count > 0) count.toString() else "", style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary)
                        Canvas(Modifier.size(SauceSpacing.small, SauceSizes.icon)) {
                            val fraction = ratio.value * ((reveal.value - .28f - i * .025f) / .44f).coerceIn(0f, 1f)
                            val end = Offset(center.x, size.height - center.x)
                            drawLine(if (fraction > 0) accent else track, end,
                                end.copy(y = end.y - fraction * (size.height - size.width)),
                                strokeWidth = size.width, cap = StrokeCap.Round)
                        }
                        Text(months[i].take(1), Modifier.padding(top = SauceSpacing.extraSmall),
                            style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}
