package com.markettwits.sportsouce.club.dashboard.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import com.markettwits.core_ui.items.theme.SauceTheme

/** The scrim travels with the photograph. Content can scroll right up to the status bar. */
@Composable
internal fun Modifier.clubCoverFade(wide: Boolean, phase: () -> Float): Modifier {
    val colors = SauceTheme.colors
    val background = colors.background
    val wash = lerp(background, colors.actionSoft, .45f)
    return drawWithCache {
        val fade = Brush.verticalGradient(
            0f to background.copy(alpha = .92f),
            .30f to wash.copy(alpha = .10f),
            .46f to wash.copy(alpha = .05f),
            .75f to wash.copy(alpha = .88f),
            1f to background,
        )
        val edge = if (wide) Brush.horizontalGradient(
            .52f to background.copy(alpha = 0f), 1f to background,
        ) else null
        val radius = size.width * .72f
        val center = Offset(0f, size.height * .45f)
        val glow = Brush.radialGradient(
            listOf(colors.action.copy(alpha = .17f), colors.action.copy(alpha = 0f)), center, radius,
        )
        onDrawWithContent {
            drawContent()
            translate(left = size.width * phase() * .85f) {
                drawCircle(glow, radius, center)
            }
            drawRect(fade)
            if (edge != null) drawRect(edge)
        }
    }
}
