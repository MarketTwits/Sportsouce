package com.markettwits.core_ui.items.components.buttons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.topbar.SauceGlassIconButton
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlinx.coroutines.delay

@Composable
fun ScrollToTopBabButton(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(SauceMotion.feedbackMillis)) + scaleIn(tween(SauceMotion.feedbackMillis), initialScale = 0.85f),
        exit = fadeOut(tween(SauceMotion.feedbackMillis)) + scaleOut(tween(SauceMotion.feedbackMillis), targetScale = 0.85f),
    ) {
        SauceGlassIconButton(
            onClick = onClick,
            contentDescription = "Прокрутить вверх",
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = SauceTheme.colors.action,
            )
        }
    }
}

/** Shows the scroll-to-top action while scrolling past threshold and auto-hides after idle time. */
@Composable
fun rememberScrollToTopVisibility(
    scrolledPastThreshold: Boolean,
    isScrollInProgress: Boolean,
    idleHideMillis: Long = 2500L,
): Boolean {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(scrolledPastThreshold, isScrollInProgress) {
        if (!scrolledPastThreshold) {
            visible = false
        } else if (isScrollInProgress) {
            visible = true
        } else {
            delay(idleHideMillis)
            visible = false
        }
    }
    return visible
}
