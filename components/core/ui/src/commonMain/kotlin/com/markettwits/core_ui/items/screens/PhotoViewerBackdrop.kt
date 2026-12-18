package com.markettwits.core_ui.items.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.*
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

private val LocalPhotoViewerBackdrop = staticCompositionLocalOf<HazeState?> { null }

/** Capture the album, including its toolbar, without capturing the viewer's photo or controls. */
@Composable
fun SaucePhotoViewerBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    if (LocalSauceEffects.current == SauceEffects.Minimal) {
        Box(modifier, content = content)
        return
    }
    val state = rememberHazeState()
    CompositionLocalProvider(LocalPhotoViewerBackdrop provides state) {
        Box(modifier.hazeSource(state), content = content)
    }
}

@Composable
internal fun photoViewerBackdropState(): HazeState? = LocalPhotoViewerBackdrop.current

@Composable
internal fun PhotoViewerBackdropLayer(state: HazeState?, progress: Float, modifier: Modifier = Modifier) {
    val background = SauceTheme.colors.background
    val effects = LocalSauceEffects.current
    val material = if (state != null && effects != SauceEffects.Minimal) {
        val style = remember(background, effects) {
            HazeBlurStyle {
                backgroundColor(background)
                colorEffects(listOf(HazeColorEffect.tint(background.copy(alpha = .84f))))
                blurRadius(if (effects == SauceEffects.Full) 36.dp else 12.dp)
                noiseFactor(.01f)
                fallbackColorEffect(HazeColorEffect.tint(background))
            }
        }
        Modifier.hazeBlur(HazeInput.Sources(state), style)
    } else Modifier.background(background)
    // Animate the entire material so the first frame still shows the untouched album.
    Box(modifier.graphicsLayer { alpha = progress.coerceIn(0f, 1f) }.clipToBounds().then(material))
}
