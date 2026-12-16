package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.ButtonContentBase
import com.markettwits.core_ui.items.components.progress.shimmer
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.domain.StartItem

@Composable
internal fun StartRegistrationButton(
    modifier: Modifier = Modifier,
    startStatus: StartItem.StartStatus,
    isLoading: Boolean = false,
    isPartialData: Boolean = false,
    hasError: Boolean = false,
    isInteractive: Boolean = true,
    floating: Boolean = false,
    onClickRegistration: () -> Unit,
) {
    if (startStatus.code != 3) return
    val ready = !isLoading && !isPartialData && !hasError
    val waitingForData = (isLoading || isPartialData) && !hasError
    val colors = SauceTheme.colors
    val haptics = rememberSauceHaptics()
    val interactions = remember { MutableInteractionSource() }
    val frame = if (!floating) {
        Modifier
    } else if (LocalSauceEffects.current == SauceEffects.Minimal) {
        Modifier.shadow(SauceSpacing.extraSmall, SauceShapes.button)
            .background(colors.surfaceRaised)
            .padding(SauceSpacing.extraSmall)
    } else {
        val pressed by interactions.collectIsPressedAsState()
        val pressure = animateFloatAsState(if (pressed) 1f else 0f, SauceMotion.press(), label = "Registration press")
        // The opaque action covers all but a 4 dp rim. Avoid sampling the entire scrolling page.
        val light = if (LocalDarkOrLightTheme.current) colors.textPrimary else colors.surfaceRaised
        val rim = remember(colors, light) {
            Brush.linearGradient(listOf(
                light.copy(alpha = .86f),
                colors.action.copy(alpha = .22f),
                colors.border,
                light.copy(alpha = .7f),
            ))
        }
        Modifier.graphicsLayer {
            scaleX = 1f - .023f * pressure.value
            scaleY = 1f - .045f * pressure.value
        }.shadow(SauceSpacing.extraSmall, SauceShapes.button)
            .background(colors.surfaceRaised.copy(alpha = .83f))
            .border(1.dp, rim, SauceShapes.button)
            .padding(SauceSpacing.extraSmall)
            .clip(SauceShapes.button)
            .drawWithCache {
                val reflection = Brush.linearGradient(listOf(
                    colors.onAction.copy(alpha = .32f), colors.onAction.copy(alpha = 0f),
                    colors.onAction.copy(alpha = .14f),
                ))
                onDrawWithContent {
                    drawContent()
                    if (ready) drawRect(reflection, alpha = .23f + .56f * pressure.value)
                }
            }
    }
    val interactionModifier = if (isInteractive) Modifier else Modifier
        .focusProperties { canFocus = false }
        .clearAndSetSemantics { hideFromAccessibility() }
    ButtonContentBase(
        modifier = modifier.then(interactionModifier).then(frame).clip(SauceShapes.button)
            .shimmer(showShimmer = waitingForData && isInteractive, durationMillis = 1400)
            .semantics { if (waitingForData) stateDescription = "Загрузка данных старта" },
        isEnabled = ready,
        interactionSource = interactions,
        containerColor = colors.action,
        textColor = colors.onAction,
        onClick = {
            if (ready && isInteractive) {
                if (floating) haptics.selection()
                onClickRegistration()
            }
        },
        showContent = true,
        content = {
            Text(
                "Зарегистрироваться", Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
        },
    )
}
