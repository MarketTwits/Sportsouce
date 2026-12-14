package com.markettwits.core_ui.items.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Anchor the header while the content below it changes. Restored sections start at rest. */
@Composable
fun SauceExpansion(expanded: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = expanded,
        modifier = modifier,
        enter = expandVertically(SauceMotion.resize(), expandFrom = Alignment.Top) + fadeIn(SauceMotion.feedback()),
        exit = shrinkVertically(SauceMotion.feedback(), shrinkTowards = Alignment.Top) + fadeOut(SauceMotion.exit()),
    ) { content() }
}
