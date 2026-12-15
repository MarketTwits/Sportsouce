package com.markettwits.sportsouce.starts.starts.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.checkbox.SauceAppliedFilterChip
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.selectedSummary

@Composable
internal fun PersonalFilterSummary(filter: StartFilterUi, onConfigure: () -> Unit) {
    val summary = remember(filter) {
        filter.selectedSummary().ifBlank { filter.item(StartFilterUi.Key.Sort)?.selected?.firstOrNull().orEmpty() }
    }
    SauceAppliedFilterChip(
        label = summary.ifBlank { "Настройки вкладки" },
        onClick = onConfigure,
        modifier = Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.extraSmall),
        leadingIcon = { Icon(Icons.Outlined.Tune, "Изменить фильтры", Modifier.size(SauceSizes.icon)) },
    )
}

@Composable
internal fun PersonalStartsEmpty(
    configured: Boolean,
    onConfigure: () -> Unit,
    modifier: Modifier,
) {
    val colors = SauceTheme.colors
    Box(modifier.padding(SauceSpacing.extraLarge),
        contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = SauceSizes.filterPanelWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StartTrail(searching = configured)
            Spacer(Modifier.height(SauceSpacing.extraLarge))
            Text(
                if (configured) "Подходящих стартов пока нет" else "Старты для вас",
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary,
            )
            Spacer(Modifier.height(SauceSpacing.small))
            Text(
                if (configured) "Попробуйте изменить даты или убрать один из фильтров."
                else "Выберите город, вид спорта или даты. Здесь появятся старты по вашим фильтрам.",
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary,
            )
            Spacer(Modifier.height(SauceSpacing.extraLarge))
            SauceButton(
                title = if (configured) "Изменить фильтры" else "Настроить",
                onClick = onConfigure, fillWidth = false,
                modifier = Modifier.widthIn(min = SauceSizes.touchTarget * 3),
            )
        }
    }
}

@Composable
private fun StartTrail(searching: Boolean) {
    val colors = SauceTheme.colors
    val progress = remember(searching) { Animatable(0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(SauceMotion.progressMillis * 4, easing = SauceMotion.feedbackEasing))
    }
    // A single pass along the trail. The system animation scale also controls this illustration.
    Spacer(Modifier.width(SauceSizes.touchTarget * 4).aspectRatio(1.5f).drawWithCache {
        val unit = size.width / 192f
        fun point(x: Int, y: Int) = Offset(x * unit, y * unit)
        if (searching) {
            fun panel(x: Int, y: Int, rise: Int) = Path().apply {
                moveTo(x * unit, y * unit)
                lineTo((x + 44) * unit, (y + rise) * unit)
                lineTo((x + 36) * unit, (y + rise + 74) * unit)
                lineTo((x - 8) * unit, (y + 74) * unit)
                close()
            }
            val left = panel(31, 35, -13)
            val fold = panel(75, 22, 13)
            val right = panel(119, 35, -13)
            val route = Path().apply {
                moveTo(42 * unit, 87 * unit)
                cubicTo(60 * unit, 87 * unit, 54 * unit, 52 * unit, 81 * unit, 64 * unit)
                cubicTo(96 * unit, 70 * unit, 94 * unit, 80 * unit, 117 * unit, 73 * unit)
            }
            val paper = Brush.verticalGradient(
                listOf(colors.action.copy(alpha = .32f), colors.action.copy(alpha = .08f)),
                startY = 22 * unit, endY = 109 * unit,
            )
            return@drawWithCache onDrawBehind {
                drawCircle(colors.actionSoft, 52 * unit, point(95, 62))
                drawPath(left, paper)
                drawPath(fold, colors.action.copy(alpha = .24f))
                drawPath(right, paper)
                drawPath(route, colors.action, style = Stroke(3 * unit, cap = StrokeCap.Round))
                drawCircle(colors.action, 5 * unit, point(42, 87))

                val t = progress.value
                val center = Offset((88 + 34 * t) * unit, (65 - 14 * kotlin.math.sin(t * kotlin.math.PI.toFloat())) * unit)
                drawLine(colors.action, center + point(19, 19), center + point(39, 39), 8 * unit, StrokeCap.Round)
                drawCircle(colors.actionSoft, 27 * unit, center)
                drawCircle(colors.action, 27 * unit, center, style = Stroke(5 * unit))
                drawCircle(colors.action.copy(alpha = .16f), 13 * unit, center)
                drawCircle(colors.action, 6 * unit, center)
                drawCircle(colors.surface, 3 * unit, center)
            }
        }
        fun ridge(vararg points: Pair<Int, Int>) = Path().apply {
            moveTo(10 * unit, 100 * unit)
            for ((x, y) in points) lineTo(x * unit, y * unit)
            lineTo(182 * unit, 100 * unit)
            close()
        }
        val distant = ridge(51 to 45, 70 to 64, 106 to 21, 148 to 72, 163 to 58)
        val snow = Path().apply {
            moveTo(84 * unit, 47 * unit)
            lineTo(106 * unit, 21 * unit)
            lineTo(128 * unit, 48 * unit)
            lineTo(114 * unit, 42 * unit)
            lineTo(105 * unit, 50 * unit)
            lineTo(98 * unit, 41 * unit)
            close()
        }
        val near = ridge(56 to 65, 87 to 82, 137 to 53)
        val trail = Path().apply {
            moveTo(27 * unit, 104 * unit)
            cubicTo(60 * unit, 65 * unit, 104 * unit, 130 * unit, 147 * unit, 65 * unit)
        }
        val measure = PathMeasure().apply { setPath(trail, false) }
        val segment = Path()
        val stroke = Stroke(width = 4 * unit, cap = StrokeCap.Round)
        val flag = Path().apply {
            moveTo(147 * unit, 29 * unit)
            lineTo(172 * unit, 37 * unit)
            lineTo(147 * unit, 46 * unit)
            close()
        }
        onDrawBehind {
            val t = progress.value
            drawCircle(colors.actionSoft, 52 * unit, point(95, 62))
            drawCircle(colors.warning.content.copy(alpha = .8f), 12 * unit, point(62, 33))
            drawPath(distant, colors.action.copy(alpha = .24f))
            drawPath(snow, colors.surface)
            drawPath(near, Brush.verticalGradient(
                listOf(colors.action.copy(alpha = .48f), colors.background),
                startY = 53 * unit, endY = 100 * unit,
            ))
            drawLine(colors.brand, point(147, 65), point(147, 29), 3 * unit, StrokeCap.Round)
            drawPath(flag, colors.action)
            drawPath(trail, colors.actionSoft, style = stroke)
            segment.reset()
            measure.getSegment(0f, measure.length * t, segment, true)
            drawPath(segment, colors.action, style = stroke)
            drawCircle(colors.action, 6 * unit, point(27, 104))
            val marker = measure.getPosition(measure.length * t)
            drawCircle(colors.action.copy(alpha = .16f), 14 * unit, marker)
            drawCircle(colors.action, 8 * unit, marker)
            drawCircle(colors.surface, 4 * unit, marker)
        }
    })
}
