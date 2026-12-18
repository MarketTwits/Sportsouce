package com.markettwits.core_ui.items.components.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.markettwits.core_ui.items.theme.SauceColors
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.math.PI
import kotlin.math.sin

enum class SauceEmptyIllustration {
    Trail, Search, Announcement, Calendar, Medal, Favorites, Photos, News, Messages, People, Inbox, Orders,
    Offline, ServiceError, RequestError, Missing,
}

private typealias Scene = DrawScope.(Float) -> Unit

// Each detail has a short interval on the same clock. A zero system duration jumps to the final pose.
private fun Float.phase(start: Float, end: Float): Float {
    val t = ((this - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun Float.pulse() = sin(PI.toFloat() * this).coerceAtLeast(0f)

@Composable
internal fun EmptyIllustration(illustration: SauceEmptyIllustration, compact: Boolean) {
    val colors = SauceTheme.colors
    val progress = remember(illustration) { Animatable(0f) }
    val duration = when {
        compact -> SauceMotion.progressMillis + SauceMotion.feedbackMillis
        illustration == SauceEmptyIllustration.Trail -> SauceMotion.progressMillis * 3
        else -> SauceMotion.progressMillis * 2
    }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
    }
    val width = SauceSizes.touchTarget * (if (compact) 1.5f else 4f)
    Spacer(Modifier.width(width).aspectRatio(1.5f).drawWithCache {
        // Cache paths in a shared 192 × 128 viewport. Only drawing reads the animation clock.
        val scene = when (illustration) {
            SauceEmptyIllustration.Trail -> trail(colors)
            SauceEmptyIllustration.Search -> search(colors)
            SauceEmptyIllustration.Announcement -> announcement(colors)
            SauceEmptyIllustration.Medal -> medal(colors)
            SauceEmptyIllustration.Messages -> messages(colors)
            SauceEmptyIllustration.People -> people(colors)
            SauceEmptyIllustration.Offline -> offline(colors)
            SauceEmptyIllustration.ServiceError -> serviceError(colors)
            SauceEmptyIllustration.RequestError -> requestError(colors)
            SauceEmptyIllustration.Missing -> missing(colors)
            SauceEmptyIllustration.Calendar, SauceEmptyIllustration.Favorites,
            SauceEmptyIllustration.Photos, SauceEmptyIllustration.News,
            SauceEmptyIllustration.Inbox, SauceEmptyIllustration.Orders -> stationery(colors, illustration)
        }
        val unit = size.width / 192f
        onDrawBehind {
            scale(unit, pivot = Offset.Zero) {
                val t = progress.value
                val enter = t.phase(0f, .52f)
                val center = Offset(96f, 64f)
                drawCircle(colors.actionSoft, 46f + 6f * enter, center)
                scale(.94f + .06f * enter, pivot = center) { scene(t) }
            }
        }
    })
}

private fun search(colors: SauceColors): Scene {
    fun panel(x: Float, y: Float, rise: Float) = Path().apply {
        moveTo(x, y)
        lineTo(x + 44f, y + rise)
        lineTo(x + 36f, y + rise + 74f)
        lineTo(x - 8f, y + 74f)
        close()
    }
    val left = panel(31f, 35f, -13f)
    val fold = panel(75f, 22f, 13f)
    val right = panel(119f, 35f, -13f)
    val route = Path().apply {
        moveTo(42f, 87f)
        cubicTo(60f, 87f, 54f, 52f, 81f, 64f)
        cubicTo(96f, 70f, 94f, 80f, 117f, 73f)
    }
    val paper = Brush.verticalGradient(
        listOf(colors.action.copy(alpha = .32f), colors.action.copy(alpha = .08f)),
        startY = 22f, endY = 109f,
    )
    return { t ->
        drawPath(left, paper)
        drawPath(fold, colors.action.copy(alpha = .24f))
        drawPath(right, paper)
        drawPath(route, colors.action, style = Stroke(3f, cap = StrokeCap.Round))
        drawCircle(colors.action, 5f, Offset(42f, 87f))

        val scan = t.phase(.04f, .92f)
        val center = Offset(88f + 34f * scan, 65f - 14f * scan.pulse())
        drawLine(colors.action, center + Offset(19f, 19f), center + Offset(39f, 39f), 8f, StrokeCap.Round)
        drawCircle(colors.actionSoft, 27f, center)
        drawCircle(colors.action, 27f, center, style = Stroke(5f))
        drawCircle(colors.action.copy(alpha = .16f), 13f + 4f * t.phase(.62f, 1f).pulse(), center)
        drawCircle(colors.action, 6f, center)
        drawCircle(colors.surface, 3f, center)
    }
}

private fun trail(colors: SauceColors): Scene {
    fun ridge(vararg points: Pair<Float, Float>) = Path().apply {
        moveTo(10f, 100f)
        for ((x, y) in points) lineTo(x, y)
        lineTo(182f, 100f)
        close()
    }
    val distant = ridge(51f to 45f, 70f to 64f, 106f to 21f, 148f to 72f, 163f to 58f)
    val snow = Path().apply {
        moveTo(84f, 47f)
        lineTo(106f, 21f)
        lineTo(128f, 48f)
        lineTo(114f, 42f)
        lineTo(105f, 50f)
        lineTo(98f, 41f)
        close()
    }
    val near = ridge(56f to 65f, 87f to 82f, 137f to 53f)
    val slope = Brush.verticalGradient(
        listOf(colors.action.copy(alpha = .48f), colors.background),
        startY = 53f, endY = 100f,
    )
    val trail = Path().apply {
        moveTo(27f, 104f)
        cubicTo(60f, 65f, 104f, 130f, 147f, 65f)
    }
    val measure = PathMeasure().apply { setPath(trail, false) }
    val segment = Path()
    val stroke = Stroke(width = 4f, cap = StrokeCap.Round)
    val flag = Path().apply {
        moveTo(147f, 29f)
        lineTo(172f, 37f)
        lineTo(147f, 46f)
        close()
    }
    return { t ->
        drawCircle(colors.warning.content.copy(alpha = .8f), 12f, Offset(62f, 33f))
        drawPath(distant, colors.action.copy(alpha = .24f))
        drawPath(snow, colors.surface)
        drawPath(near, slope)
        drawLine(colors.brand, Offset(147f, 65f), Offset(147f, 29f), 3f, StrokeCap.Round)
        val arrival = t.phase(.72f, 1f).pulse()
        scale(1f + .12f * arrival, 1f, pivot = Offset(147f, 29f)) { drawPath(flag, colors.action) }
        val distance = measure.length * t.phase(0f, .9f)
        drawPath(trail, colors.actionSoft, style = stroke)
        segment.reset()
        measure.getSegment(0f, distance, segment, true)
        drawPath(segment, colors.action, style = stroke)
        drawCircle(colors.action, 6f, Offset(27f, 104f))
        val marker = measure.getPosition(distance)
        drawCircle(colors.action.copy(alpha = .16f), 14f + 4f * arrival, marker)
        drawCircle(colors.action, 8f, marker)
        drawCircle(colors.surface, 4f, marker)
    }
}

private fun polygon(vararg points: Pair<Int, Int>) = Path().apply {
    points.forEachIndexed { index, (x, y) ->
        if (index == 0) moveTo(x.toFloat(), y.toFloat()) else lineTo(x.toFloat(), y.toFloat())
    }
    close()
}

private fun announcement(colors: SauceColors): Scene {
    val cone = Path().apply {
        moveTo(69f, 47f)
        quadraticTo(93f, 46f, 121f, 22f)
        lineTo(121f, 98f)
        quadraticTo(93f, 74f, 69f, 73f)
        close()
    }
    val enamel = Brush.horizontalGradient(
        listOf(colors.action.copy(alpha = .52f), colors.action.copy(alpha = .16f)), 69f, 121f,
    )
    return { t ->
        rotate(-14f * t.phase(0f, .65f) - 2f * t.phase(.4f, 1f).pulse(), Offset(90f, 64f)) {
            drawLine(colors.brand, Offset(58f, 71f), Offset(64f, 94f), 14f, StrokeCap.Round)
            drawRoundRect(colors.action, Offset(36f, 44f), Size(41f, 32f), CornerRadius(12f))
            drawPath(cone, colors.surface)
            drawPath(cone, enamel)
            drawLine(colors.action, Offset(121f, 23f), Offset(121f, 97f), 8f, StrokeCap.Round)
            drawLine(colors.surface, Offset(50f, 54f), Offset(58f, 54f), 4f, StrokeCap.Round)
            for (i in -1..1) {
                val wave = t.phase(.22f + (i + 1) * .1f, .72f + (i + 1) * .14f)
                rotate(30f * i, Offset(121f, 60f)) {
                    drawLine(
                        if (i == 0) colors.warning.content else colors.action,
                        Offset(133f + wave * 7f, 60f), Offset(133f + wave * (if (i == 0) 28f else 21f), 60f),
                        5f, StrokeCap.Round, alpha = wave,
                    )
                }
            }
        }
    }
}

private fun medal(colors: SauceColors): Scene {
    val ribbon = polygon(51 to 21, 79 to 21, 112 to 73, 84 to 73)
    val star = polygon(96 to 62, 101 to 72, 113 to 74, 104 to 82, 106 to 94,
        96 to 88, 86 to 94, 88 to 82, 79 to 74, 91 to 72)
    return { t ->
        rotate(14f * (1f - t.phase(0f, .58f)) - 3f * t.phase(.4f, 1f).pulse(), Offset(96f, 21f)) {
            scale(-1f, 1f, pivot = Offset(96f, 64f)) { drawPath(ribbon, colors.action.copy(.42f)) }
            drawPath(ribbon, colors.action)
            drawCircle(colors.surface, 32f, Offset(96f, 79f))
            drawCircle(colors.warning.content, 31f, Offset(96f, 79f), style = Stroke(5f))
            drawCircle(colors.warning.content.copy(.14f), 25f, Offset(96f, 79f))
            scale(1f + .1f * t.phase(.42f, 1f).pulse(), pivot = Offset(96f, 79f)) {
                drawPath(star, colors.warning.content)
            }
        }
    }
}

private fun messages(colors: SauceColors): Scene {
    val rear = polygon(134 to 70, 145 to 84, 145 to 70)
    val front = polygon(50 to 83, 47 to 113, 79 to 88)
    return { t ->
        val tint = colors.action.copy(.28f)
        translate(top = (1f - t.phase(0f, .6f)) * 15f) {
            drawRoundRect(tint, Offset(81f, 22f), Size(81f, 48f), CornerRadius(18f))
            drawPath(rear, tint)
        }
        drawRoundRect(colors.action, Offset(32f, 44f), Size(97f, 53f), CornerRadius(20f))
        drawPath(front, colors.action)
        repeat(3) { i ->
            val dot = t.phase(.1f + i * .2f, .6f + i * .2f)
            drawCircle(colors.surface, 5f, Offset(60f + 20f * i, 71f - 4f * dot.pulse()), alpha = dot)
        }
    }
}

private fun people(colors: SauceColors): Scene = { t ->
    fun portrait(x: Float, y: Float, color: Color) {
        drawCircle(color, 17f, Offset(x, y))
        drawArc(color, 180f, 180f, true, Offset(x - 33f, y + 22f), Size(66f, 55f))
    }
    portrait(91f + 27f * t.phase(0f, .84f), 40f, colors.action.copy(.3f))
    portrait(73f, 55f + 6f * (1f - t.phase(.1f, .9f)), colors.action)
}

private fun stationery(colors: SauceColors, kind: SauceEmptyIllustration): Scene {
    val art: Scene = when (kind) {
        SauceEmptyIllustration.Favorites -> {
            val heart = Path().apply {
                moveTo(96f, 90f)
                cubicTo(39f, 53f, 82f, 28f, 96f, 51f)
                cubicTo(110f, 28f, 153f, 53f, 96f, 90f)
            }
            val draw: Scene = { t ->
                val beat = t.phase(.18f, .8f).pulse() + .4f * t.phase(.7f, 1f).pulse()
                scale(.86f + .14f * t.phase(0f, .48f) + .1f * beat, pivot = Offset(96f, 65f)) {
                    drawPath(heart, colors.danger.content)
                }
            }
            draw
        }
        SauceEmptyIllustration.Inbox -> {
            val flap = polygon(46 to 35, 96 to 76, 146 to 35)
            val fold = Stroke(4f, join = StrokeJoin.Round)
            val draw: Scene = { t ->
                drawPath(flap, colors.action.copy(.16f))
                drawPath(flap, colors.action, style = fold)
                val seal = t.phase(.16f, .82f)
                val center = Offset(96f, 75f)
                drawCircle(colors.actionSoft, 14f * seal, center)
                drawCircle(colors.warning.content, 8f * seal, center)
            }
            draw
        }
        SauceEmptyIllustration.Orders -> { t ->
            drawArc(colors.action, 180f, 180f, false, Offset(76f, 12f), Size(40f, 44f), style = Stroke(5f))
            val down = t.phase(.18f, .46f)
            val up = t.phase(.46f, .92f)
            if (down > 0f) drawLine(colors.action, Offset(80f, 66f),
                Offset(80f + 12f * down, 66f + 12f * down), 6f, StrokeCap.Round)
            if (up > 0f) drawLine(colors.action, Offset(92f, 78f),
                Offset(92f + 23f * up, 78f - 23f * up), 6f, StrokeCap.Round)
        }
        SauceEmptyIllustration.Calendar -> { t ->
            repeat(2) { i ->
                val x = 70f + 52f * i
                drawLine(colors.action, Offset(x, 23f), Offset(x, 42f), 6f, StrokeCap.Round)
            }
            repeat(8) { i ->
                val center = Offset(66f + (i % 4) * 20f, 60f + (i / 4) * 20f)
                val highlight = if (i == 5) t.phase(.4f, .92f) else 0f
                drawCircle(lerp(colors.action.copy(.45f), colors.warning.content, highlight),
                    4f + 3f * highlight + highlight.pulse(), center)
            }
        }
        SauceEmptyIllustration.Photos, SauceEmptyIllustration.News -> {
            val hills = polygon(57 to 83, 78 to 55, 96 to 72, 115 to 49, 135 to 83)
            val draw: Scene = { t ->
                val news = kind == SauceEmptyIllustration.News
                scale(if (news) .45f else 1f, 1f, pivot = Offset(57f, 65f)) {
                    drawPath(hills, colors.action.copy(.58f))
                }
                drawCircle(colors.warning.content, if (news) 5f else 7f, Offset(if (news) 74f else 94f, 61f - 12f * t.phase(.12f, .9f)))
                if (news) repeat(3) { i ->
                    val y = 52f + i * 13f
                    val length = (if (i == 2) 18f else 31f) * t.phase(.1f + .15f * i, .6f + .18f * i)
                    if (length > 0f) drawLine(colors.action, Offset(103f, y), Offset(103f + length, y), 5f, StrokeCap.Round)
                }
            }
            draw
        }
        else -> error("Expected a paper illustration")
    }
    return { t ->
        val start = Offset(44f, 32f)
        val size = Size(104f, 68f)
        val radius = CornerRadius(10f)
        rotate(-13f * t.phase(0f, .7f), Offset(96f, 66f)) {
            drawRoundRect(colors.action.copy(.25f), start, size, radius)
        }
        rotate(6f * t.phase(.06f, .82f), Offset(96f, 66f)) {
            drawRoundRect(colors.surface, start, size, radius)
            drawRoundRect(colors.action.copy(.68f), start, size, radius, style = Stroke(3f))
            art(t)
        }
    }
}

private fun offline(colors: SauceColors): Scene {
    val hills = polygon(12 to 102, 54 to 59, 81 to 88, 125 to 50, 180 to 102)
    val mist = Brush.verticalGradient(
        listOf(colors.action.copy(.38f), colors.background), startY = 50f, endY = 104f,
    )
    val signal = Stroke(width = 5f, cap = StrokeCap.Round)
    val beacon = Offset(96f, 47f)
    return { t ->
        drawPath(hills, mist)
        drawLine(colors.action, Offset(79f, 99f), beacon, 5f, StrokeCap.Round)
        drawLine(colors.action, beacon, Offset(113f, 99f), 5f, StrokeCap.Round)
        drawLine(colors.action, Offset(85f, 82f), Offset(107f, 82f), 4f, StrokeCap.Round)
        drawCircle(colors.surface, 12f, beacon)
        drawCircle(colors.warning.content, 8f, beacon)
        repeat(2) { i ->
            val signalStrength = t.phase(.08f + .26f * i, .62f + .36f * i)
            val radius = 11f + i * 13f + 9f * signalStrength
            val topLeft = beacon - Offset(radius, radius)
            val bounds = Size(radius * 2, radius * 2)
            val color = colors.action.copy(alpha = (.95f - i * .5f) * signalStrength)
            drawArc(color, 140f, 80f, false, topLeft, bounds, style = signal)
            drawArc(color, -40f, 80f, false, topLeft, bounds, style = signal)
        }
    }
}

private fun DrawScope.warningBadge(colors: SauceColors, center: Offset, t: Float) {
    val appear = t.phase(.28f, .92f)
    scale(.55f + .45f * appear + .1f * appear.pulse(), pivot = center) {
        drawCircle(colors.surface, 24f, center)
        drawCircle(colors.warning.container, 21f, center)
        drawCircle(colors.warning.content, 21f, center, style = Stroke(3f))
        drawLine(colors.warning.content, center - Offset(0f, 10f), center + Offset(0f, 1f), 5f, StrokeCap.Round)
        drawCircle(colors.warning.content, 2.8f, center + Offset(0f, 10f))
    }
}

private fun serviceError(colors: SauceColors): Scene = { t ->
    repeat(2) { i ->
        val y = 28f + i * 38f
        val x = 38f + (1f - t.phase(.12f * i, .56f + .14f * i)) * (if (i == 0) -12f else 12f)
        val corner = CornerRadius(10f)
        val bounds = Size(110f, 32f)
        drawRoundRect(colors.surface, Offset(x, y), bounds, corner)
        drawRoundRect(colors.action.copy(.72f), Offset(x, y), bounds, corner, style = Stroke(3f))
        drawCircle(colors.action, 5f, Offset(x + 17f, y + 16f))
        drawLine(colors.action.copy(.35f), Offset(x + 33f, y + 16f), Offset(x + 68f, y + 16f), 5f, StrokeCap.Round)
    }
    warningBadge(colors, Offset(139f, 88f), t)
}

private fun requestError(colors: SauceColors): Scene {
    val sheet = polygon(57 to 18, 110 to 18, 131 to 39, 131 to 108, 57 to 108)
    val fold = polygon(110 to 18, 110 to 39, 131 to 39)
    val outline = Stroke(3f, join = StrokeJoin.Round)
    return { t ->
        rotate(-7f * t.phase(0f, .65f), Offset(94f, 63f)) {
            drawPath(sheet, colors.surface)
            drawPath(sheet, colors.action.copy(.72f), style = outline)
            drawPath(fold, colors.action.copy(.42f))
            repeat(3) { i ->
                val y = 50f + i * 15f
                val width = (if (i == 2) 21f else 40f) * t.phase(.1f * i, .55f + .11f * i)
                if (width > 0f) drawLine(colors.action.copy(.55f), Offset(73f, y), Offset(73f + width, y), 5f, StrokeCap.Round)
            }
        }
        warningBadge(colors, Offset(130f, 89f), t)
    }
}

private fun missing(colors: SauceColors): Scene {
    val right = polygon(62 to 28, 138 to 28, 154 to 43, 138 to 58, 62 to 58)
    val left = polygon(35 to 78, 50 to 65, 123 to 65, 123 to 91, 50 to 91)
    val stroke = Stroke(3f, join = StrokeJoin.Round)
    val post = Offset(96f, 107f)
    return { t ->
        drawLine(colors.action.copy(.27f), Offset(63f, 108f), Offset(131f, 108f), 5f, StrokeCap.Round)
        rotate(-8f * (1f - t.phase(0f, .68f)), post) {
            drawLine(colors.brand, post, Offset(96f, 20f), 6f, StrokeCap.Round)
            translate(left = 12f * (1f - t.phase(.15f, .72f))) {
                drawPath(left, colors.surface)
                drawPath(left, colors.action.copy(.64f), style = stroke)
                drawLine(colors.action.copy(.45f), Offset(63f, 78f), Offset(107f, 78f), 5f, StrokeCap.Round)
            }
            rotate(7f * t.phase(.36f, 1f).pulse(), Offset(96f, 43f)) {
                drawPath(right, colors.action)
                repeat(3) { drawCircle(colors.surface, 3f, Offset(86f + 12f * it, 43f)) }
            }
        }
    }
}
