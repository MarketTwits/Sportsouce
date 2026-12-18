package com.markettwits.sportsouce.starts.common.presentation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.*

/** Sample only real covers in full mode. The gradient stays behind labels and follows the poster edge. */
@Composable
internal fun rememberPosterTint(url: String): MutableState<Color>? =
    if (url.isBlank() || LocalSauceEffects.current != SauceEffects.Full || !SauceTheme.colors.imageBackdropTintEnabled) null
    else remember(url) { mutableStateOf(Color.Unspecified) }

@Composable
internal fun Modifier.posterGlow(tint: MutableState<Color>?, landscape: Boolean = false): Modifier {
    if (tint == null) return this
    val color = tint.value
    val strength = if (LocalDarkOrLightTheme.current) .14f else .09f
    val alpha by animateFloatAsState(
        if (color.isSpecified) strength else 0f, SauceMotion.resize(), label = "Poster tint",
    )
    return drawWithCache {
        val x = if (layoutDirection == LayoutDirection.Ltr) .27f else .73f
        val glow = if (!color.isSpecified || size.minDimension <= 0f) null else Brush.radialGradient(
            listOf(color, color.copy(alpha = 0f)),
            center = Offset(size.width * x, if (landscape) size.width / 2 else size.height * .38f),
            radius = size.width * .66f,
        )
        onDrawBehind { if (glow != null) drawRect(glow, alpha = alpha) }
    }
}

@Composable
internal fun CardStatus(
    statusCode: Int,
    modifier: Modifier = Modifier,
    compact: Boolean,
    minHeight: Dp = 32.dp,
) {
    if (useLightweightWebEffects()) {
        StartStatusBadge(statusCode = statusCode, modifier = modifier.heightIn(min = minHeight), compact = compact)
        return
    }
    Crossfade(statusCode, modifier, animationSpec = SauceMotion.feedback(), label = "Start status") {
        StartStatusBadge(statusCode = it, modifier = Modifier.heightIn(min = minHeight), compact = compact)
    }
}
