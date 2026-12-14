package com.markettwits.core.theme.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

fun interface ThemeChangeAnimation {
    fun changeTheme(theme: ColorTheme, originInWindow: Offset?, apply: () -> Boolean)
}

val LocalThemeChangeAnimation = staticCompositionLocalOf<ThemeChangeAnimation?> { null }

private data class Appearance(val theme: ColorTheme, val systemIsDark: Boolean) {
    val colors = resolveSauceColors(theme, systemIsDark)
}

private data class ThemeFrame(val image: ImageBitmap, val windowOrigin: Offset)

private data class ThemeReveal(val frame: ThemeFrame, val center: Offset, val expanding: Boolean)

@Composable
internal fun ThemeChangeAnimationHost(
    theme: ColorTheme,
    systemIsDark: Boolean,
    content: @Composable () -> Unit,
) {
    val appearance by rememberUpdatedState(Appearance(theme, systemIsDark))
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    val progress = remember { Animatable(0f) }
    val mask = remember { Path() }
    var windowOrigin by remember { mutableStateOf(Offset.Zero) }
    var pendingCapture by remember { mutableStateOf<CompletableDeferred<ThemeFrame?>?>(null) }
    var reveal by remember { mutableStateOf<ThemeReveal?>(null) }
    var busy by remember { mutableStateOf(false) }

    val animation = remember(scope) {
        ThemeChangeAnimation { target, origin, apply ->
            if (busy) return@ThemeChangeAnimation
            val before = appearance
            val targetColors = resolveSauceColors(target, before.systemIsDark)
            if (targetColors == before.colors || scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f) {
                apply()
                return@ThemeChangeAnimation
            }

            busy = true
            scope.launch {
                try {
                    progress.snapTo(0f)
                    val request = CompletableDeferred<ThemeFrame?>()
                    pendingCapture = request
                    // Switching still works when the window is hidden or the renderer cannot capture a frame.
                    val frame = withTimeoutOrNull(750) { request.await() }
                    pendingCapture = null
                    if (frame == null) {
                        apply()
                        return@launch
                    }

                    val image = frame.image
                    reveal = ThemeReveal(
                        frame,
                        revealCenter(origin?.minus(frame.windowOrigin), Size(image.width.toFloat(), image.height.toFloat())),
                        expanding = targetColors.background.luminance() <= before.colors.background.luminance(),
                    )
                    if (!apply()) return@launch
                    val updated = withTimeoutOrNull(1_500) {
                        snapshotFlow { appearance }.first { it.theme == target }
                    }
                    if (updated != null && updated.colors != before.colors) {
                        withFrameNanos { }
                        val duration = if (!isDark(before.theme, before.systemIsDark) && isDark(target, updated.systemIsDark)) {
                            SauceMotion.darkThemeRevealMillis
                        } else SauceMotion.progressMillis
                        progress.animateTo(1f, tween(duration, easing = FastOutSlowInEasing))
                    }
                } finally {
                    pendingCapture = null
                    reveal = null
                    busy = false
                }
            }
        }
    }

    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { windowOrigin = it.positionInWindow() }
            .drawWithContent {
                val request = pendingCapture
                if (request != null) {
                    val frameOrigin = windowOrigin
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                    pendingCapture = null
                    scope.launch {
                        try {
                            request.complete(ThemeFrame(layer.toImageBitmap(), frameOrigin))
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            request.complete(null)
                        }
                    }
                } else {
                    drawContent()
                }

                val current = reveal ?: return@drawWithContent
                val old = current.frame.image
                if (old.width != size.width.toInt() || old.height != size.height.toInt() ||
                    current.frame.windowOrigin != windowOrigin
                ) return@drawWithContent
                val fraction = progress.value
                if (fraction <= 0f) {
                    drawImage(old)
                } else if (fraction < 1f) {
                    val radius = revealRadius(current.center, size) * if (current.expanding) fraction else 1f - fraction
                    mask.reset()
                    mask.addOval(Rect(center = current.center, radius = radius))
                    val operation = if (current.expanding) ClipOp.Difference else ClipOp.Intersect
                    clipPath(mask, clipOp = operation) { drawImage(old) }
                }
            },
    ) {
        CompositionLocalProvider(LocalThemeChangeAnimation provides animation, content = content)
    }
}

private fun revealCenter(origin: Offset?, size: Size): Offset =
    if (origin == null || !origin.x.isFinite() || !origin.y.isFinite()) size.center
    else Offset(origin.x.coerceIn(0f, size.width), origin.y.coerceIn(0f, size.height))

private fun revealRadius(origin: Offset, size: Size): Float =
    hypot(maxOf(origin.x, size.width - origin.x), maxOf(origin.y, size.height - origin.y))
