package com.markettwits.sportsouce.club.common.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.ButtonContentBase
import com.markettwits.core_ui.items.theme.*

/** Flat backdrops need no blur pass. Leave press feedback and focus to the design system. */
@Composable
internal fun Modifier.clubActionSurface(primary: Boolean = true): Modifier {
    val colors = SauceTheme.colors
    val dark = LocalDarkOrLightTheme.current
    val shape = SauceShapes.button
    val accent = colors.action
    if (LocalSauceEffects.current == SauceEffects.Minimal) {
        return background(if (primary) accent else colors.actionSoft, shape)
    }
    return then(remember(colors, dark, primary) {
        val light = if (dark) colors.textPrimary else colors.surfaceRaised
        val shade = colors.material.scrim.copy(alpha = if (dark) .06f else .14f).compositeOver(accent)
        val fill = if (primary) Brush.linearGradient(
            0f to accent.copy(alpha = .80f),
            .33f to accent.copy(alpha = .97f),
            .65f to shade.copy(alpha = .97f),
            1f to accent.copy(alpha = .84f),
        ) else Brush.linearGradient(
            listOf(accent.copy(alpha = .14f), colors.actionSoft.copy(alpha = .62f), accent.copy(alpha = .09f)),
        )
        val rim = Brush.linearGradient(
            listOf(light.copy(alpha = .60f), accent.copy(alpha = .20f), light.copy(alpha = .38f)),
        )
        Modifier.background(fill, shape).border(1.dp, rim, shape)
    })
}

@Composable
internal fun ClubActionButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    primary: Boolean = true,
) {
    ButtonContentBase(
        title = title,
        onClick = onClick,
        modifier = if (enabled || loading) modifier.clubActionSurface(primary) else modifier,
        textColor = if (primary) SauceTheme.colors.onAction else SauceTheme.colors.action,
        isEnabled = enabled,
        isLoading = loading,
    )
}
