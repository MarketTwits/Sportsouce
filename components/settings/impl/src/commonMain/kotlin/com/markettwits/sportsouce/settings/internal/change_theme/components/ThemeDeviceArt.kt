package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme

@Composable
internal fun ThemeDeviceArt(item: ColorThemeUi, device: PreviewDevice, motion: Boolean, modifier: Modifier) {
    val colors = SauceTheme.colors
    val selected by animateFloatAsState(if (item.checked) 1f else 0f, SauceMotion.resize(), label = "deviceOutline")
    val entrance = remember(item.theme, motion) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(entrance) {
        if (motion) entrance.animateTo(1f, tween(SauceMotion.progressMillis, easing = SauceMotion.progressEasing))
    }
    val travel = remember { Animatable(1f) }
    LaunchedEffect(item.checked, motion) {
        if (motion && item.checked) {
            travel.snapTo(0f)
            travel.animateTo(1f, tween(SauceMotion.progressMillis * 2))
        } else travel.snapTo(1f)
    }
    val shape = RoundedCornerShape(when (device.kind) {
        DeviceKind.Phone -> 16
        DeviceKind.Tablet -> 9
        DeviceKind.Desktop -> 6
    })
    val outline = SauceSpacing.extraSmall / 2
    val bezel = SauceSpacing.extraSmall * .5f
    val art = PreviewAssets(
        rememberTextMeasurer().measure("Старты", MaterialTheme.typography.titleMedium),
        rememberVectorPainter(SauceIcons.Search), rememberVectorPainter(SauceIcons.Notifications),
        listOf(SauceIcons.Running, SauceIcons.Trophy, SauceIcons.Calendar).map { rememberVectorPainter(it) },
        listOf(SauceIcons.FlagFilled, SauceIcons.ChartLine, SauceIcons.Ticket, SauceIcons.User).map { rememberVectorPainter(it) },
    )
    Box(
        modifier.graphicsLayer {
            val progress = entrance.value
            alpha = progress
            translationY = size.height * .07f * (1f - progress)
            scaleX = .96f + .04f * progress
            scaleY = scaleX
        },
    ) {
        Box(Modifier.matchParentSize().graphicsLayer { alpha = selected }.border(outline, colors.action, shape))
        Canvas(
            Modifier.fillMaxSize().padding(SauceSpacing.extraSmall * 1.5f).graphicsLayer {
                // Keep the illustration in a separate layer while the selection ring animates.
                shadowElevation = SauceSpacing.extraSmall.toPx()
                this.shape = shape
            }.clip(shape).border(bezel, colors.controlBorder, shape),
        ) {
            drawStarts(item.theme, device.kind, art, entrance.value, travel.value)
        }
    }
}

private class PreviewAssets(
    val title: TextLayoutResult,
    val search: Painter,
    val notifications: Painter,
    val events: List<Painter>,
    val navigation: List<Painter>,
)

private fun DrawScope.drawStarts(
    theme: ColorTheme,
    kind: DeviceKind,
    art: PreviewAssets,
    progress: Float,
    travel: Float,
) {
    val w = size.width
    val h = size.height
    val wide = w > h * 1.08f
    val unit = if (wide) h else minOf(w, h * .72f)
    val desktop = kind == DeviceKind.Desktop
    val rail = wide && kind != DeviceKind.Phone
    val margin = unit * .075f
    val left = if (rail) unit * .21f else margin
    val right = w - margin
    val top = when {
        desktop -> h * .14f
        wide -> h * .075f
        else -> unit * .125f
    }
    val bottom = h - if (wide) margin else unit * .25f
    val titleScale = unit * .30f / art.title.size.width
    val icon = unit * .115f
    val iconTop = top + unit * .02f
    val titleTop = iconTop + (icon - art.title.size.height * titleScale) / 2
    val contentTop = top + unit * .21f
    val available = bottom - contentTop
    val gap = unit * .055f
    val bannerWidth = if (wide) (right - left) * .51f else right - left
    val bannerHeight = if (wide) available else available * .49f

    fun render(p: SauceColors) {
        drawRect(p.background)
        if (desktop) {
            drawRect(p.surfaceSubtle, size = Size(w, h * .094f))
            repeat(3) { drawCircle(p.textMuted, h * .012f, Offset(h * (.069f + it * .044f), h * .05f)) }
        } else if (!wide && kind == DeviceKind.Phone) {
            pill(p.textPrimary.copy(alpha = .8f), w * .41f, w * .05f, w * .18f, w * .038f)
        }
        translate(left, titleTop) {
            scale(titleScale, Offset.Zero) { drawText(art.title, p.textPrimary) }
        }
        glyph(art.search, right - icon * 2.45f, iconTop, icon, p.textPrimary)
        glyph(art.notifications, right - icon, iconTop, icon, p.textPrimary)

        inset(left, contentTop, w - left - bannerWidth, h - contentTop - bannerHeight) {
            trailLandscape(p, progress, travel)
        }
        val listX = if (wide) left + bannerWidth + gap else left
        val listY = if (wide) contentTop else contentTop + bannerHeight + gap
        val count = if (wide && w / h < 1.55f || !wide && h / w > 1.7f) 3 else 2
        val rowHeight = (bottom - listY + gap) / count - gap
        val width = right - listX
        repeat(count) { i ->
            val y = listY + i * (rowHeight + gap)
            val accent = when (i) {
                0 -> p.action
                1 -> p.success.content
                else -> p.warning.content
            }
            val tile = rowHeight * .74f
            val x = listX + rowHeight * .13f
            val textX = x + tile + rowHeight * .22f
            val lineWidth = right - textX - rowHeight * .16f
            drawRoundRect(p.surface, Offset(listX, y), Size(width, rowHeight), CornerRadius(rowHeight * .24f))
            drawRoundRect(accent.copy(alpha = .15f), Offset(x, y + rowHeight * .13f), Size(tile, tile), CornerRadius(tile * .27f))
            glyph(art.events[i], x + tile * .17f, y + rowHeight * .26f, tile * .66f, accent)
            pill(p.textPrimary.copy(alpha = .78f), textX, y + rowHeight * .29f, lineWidth * if (i == 1) .73f else .93f, rowHeight * .14f)
            pill(p.textMuted.copy(alpha = .55f), textX, y + rowHeight * .59f, lineWidth * if (i == 1) .56f else .43f, rowHeight * .11f)
        }
        if (rail || !wide) {
            val step = unit * .195f
            val bar = unit * .16f
            val x = if (rail) unit * .035f else (w - step * 4) / 2
            val y = if (rail) (h - step * 4) * .72f else h - unit * .21f
            pill(p.surfaceRaised, x, y, if (rail) bar else step * 4, if (rail) step * 4 else bar)
            art.navigation.forEachIndexed { index, image ->
                val cx = x + if (rail) bar / 2 else step * (index + .5f)
                val cy = y + if (rail) step * (index + .5f) else bar / 2
                if (index == 0) drawCircle(p.actionSoft, bar * .48f, Offset(cx, cy))
                val side = unit * .093f
                glyph(image, cx - side / 2, cy - side / 2, side, if (index == 0) p.action else p.textSecondary)
            }
        }
    }

    when (theme) {
        ColorTheme.LightTheme -> render(LightSauceColors)
        ColorTheme.DarkTheme -> render(DarkSauceColors)
        ColorTheme.DeepBlack -> render(DeepBlackSauceColors)
        ColorTheme.System -> {
            val split = if (wide) left + bannerWidth + gap / 2 else center.x
            clipRect(right = split) { render(LightSauceColors) }
            clipRect(left = split) { render(DarkSauceColors) }
        }
    }
}

private fun DrawScope.glyph(image: Painter, x: Float, y: Float, side: Float, color: Color) {
    translate(x, y) { with(image) { draw(Size(side, side), colorFilter = ColorFilter.tint(color)) } }
}

private fun DrawScope.pill(color: Color, x: Float, y: Float, width: Float, height: Float) {
    drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(minOf(width, height) / 2))
}
