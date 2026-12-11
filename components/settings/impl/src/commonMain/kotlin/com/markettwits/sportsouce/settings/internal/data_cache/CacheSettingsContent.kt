package com.markettwits.sportsouce.settings.internal.data_cache

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.settings.api.api.params.ImageCacheSize
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal data class CacheUsage(val images: Long, val data: Long, val temporaryFiles: Long) {
    val total: Long get() = images + data + temporaryFiles
}

@Composable
internal fun CacheSettingsContent(
    usage: CacheUsage,
    limit: ImageCacheSize?,
    busy: Boolean,
    onEditLimit: () -> Unit,
    onClear: () -> Unit,
) {
    CacheUsageCard(usage)
    SauceListGroup {
        item {
            SauceActionRow(
                title = "Лимит кэша изображений",
                icon = Icons.Outlined.Image,
                value = limit?.let { formatCacheBytes(it.bytes) },
                enabled = limit != null && !busy,
                onClick = onEditLimit,
            )
        }
        item {
            SauceActionRow(
                title = "Очистить кэш",
                icon = Icons.Outlined.DeleteOutline,
                enabled = usage.total > 0 && !busy,
                onClick = onClear,
            )
        }
    }
}

@Composable
private fun CacheUsageCard(usage: CacheUsage) {
    val colors = SauceTheme.colors
    val entries = listOf(
        CacheCategory("Изображения", usage.images, colors.action),
        CacheCategory("Данные приложения", usage.data, colors.success.content),
        CacheCategory("Временные файлы", usage.temporaryFiles, colors.warning.content),
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SauceShapes.card,
        color = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier.padding(SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                CacheRing(entries, usage.total)
                Text("Занято кэшем", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            HorizontalDivider(color = colors.border)
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                for (entry in entries) {
                    Row(
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                    ) {
                        Box(Modifier.size(SauceSpacing.small).background(entry.color, SauceShapes.button))
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        ) {
                            Text(entry.label, Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                formatCacheShare(entry.shareOf(usage.total)),
                                modifier = Modifier.align(Alignment.CenterVertically),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Text(formatCacheBytes(entry.bytes), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private data class CacheCategory(val label: String, val bytes: Long, val color: Color) {
    fun shareOf(total: Long): Double = if (total == 0L) 0.0 else bytes.toDouble() / total
}

private fun formatCacheShare(share: Double): String = when {
    share == 0.0 -> "0%"
    share < 0.01 -> "<1%"
    share > 0.99 && share < 1.0 -> ">99%"
    else -> "${(share * 100).roundToInt()}%"
}

private data class CacheSector(val sweep: Float, val color: Color)

@Composable
private fun CacheRing(entries: List<CacheCategory>, total: Long) {
    val colors = SauceTheme.colors
    val track = colors.surfaceSubtle
    val typography = MaterialTheme.typography
    val sectors = remember(entries, total) {
        entries.filter { it.bytes > 0 }.map { entry ->
            CacheSector(
                sweep = (360.0 * entry.shareOf(total)).toFloat(),
                color = entry.color,
            )
        }
    }
    val hasUsage = sectors.isNotEmpty()
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(hasUsage) {
        if (hasUsage) {
            reveal.animateTo(
                1f,
                tween(
                    durationMillis = SauceMotion.progressMillis,
                    delayMillis = SauceMotion.feedbackMillis,
                    easing = SauceMotion.progressEasing,
                ),
            )
        } else {
            reveal.snapTo(0f)
        }
    }

    val diameter = SauceSpacing.section * 4
    val strokeWidth = SauceSpacing.medium
    val centerSize = diameter - strokeWidth * 2 - SauceSpacing.small
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            drawCacheRing(sectors, track, strokeWidth.toPx(), reveal.value)
        }
        BasicText(
            text = formatCacheBytes(total),
            modifier = Modifier.sizeIn(maxWidth = centerSize, maxHeight = centerSize),
            style = typography.titleMedium.copy(
                color = colors.textPrimary,
                lineHeight = TextUnit.Unspecified,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
            autoSize = TextAutoSize.StepBased(
                minFontSize = typography.labelSmall.fontSize,
                maxFontSize = typography.titleMedium.fontSize,
            ),
        )
    }
}

private fun DrawScope.drawCacheRing(
    sectors: List<CacheSector>,
    track: Color,
    width: Float,
    progress: Float,
) {
    val radius = (size.minDimension - width) / 2
    if (radius <= 0f) return
    val stroke = Stroke(width)
    if (sectors.isEmpty() || progress < 1f) drawCircle(track, radius = radius, style = stroke)
    if (sectors.isEmpty()) return
    if (sectors.size == 1 && progress == 1f) {
        drawCircle(sectors.single().color, radius = radius, style = stroke)
        return
    }

    val top = center - Offset(radius, radius)
    val bounds = Size(radius * 2, radius * 2)
    val halfGap = if (sectors.size == 1) 0f else (SauceSpacing.extraSmall.toPx() / 4 / radius * 180 / PI).toFloat()
    val sweepLimit = 360f * progress
    var start = 0f
    // Narrow each shared gap when either adjacent sector is tiny.
    var startGap = minOf(halfGap, sectors.first().sweep / 5, sectors.last().sweep / 5)
    for ((index, sector) in sectors.withIndex()) {
        val end = start + sector.sweep
        val next = sectors[(index + 1) % sectors.size]
        val endGap = minOf(halfGap, sector.sweep / 5, next.sweep / 5)
        val sectorStart = start + startGap
        val visibleSweep = minOf(end - endGap, sweepLimit) - sectorStart
        if (visibleSweep > 0f) {
            drawArc(
                color = sector.color,
                startAngle = -90f + sectorStart,
                sweepAngle = visibleSweep,
                useCenter = false,
                topLeft = top,
                size = bounds,
                style = stroke,
            )
        }
        start = end
        startGap = endGap
    }
}

internal fun formatCacheBytes(bytes: Long): String {
    val units = listOf("Б", "КБ", "МБ", "ГБ", "ТБ", "ПБ", "ЭБ")
    var unit = 0
    var value = bytes.toDouble()
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    val tenths = (value * 10).roundToLong()
    val decimal = tenths % 10
    val number = if (decimal == 0L) "${tenths / 10}" else "${tenths / 10},$decimal"
    return "$number ${units[unit]}"
}
