package com.markettwits.core_ui.items.components.status

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion

/** Only the number moves. Intermediate totals would be misleading for filtered results. */
@Composable
fun SauceAnimatedCount(
    count: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
    state: MutableTransitionState<Int> = remember { MutableTransitionState(count) },
) {
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val number: @Composable (Modifier) -> Unit = { numberModifier ->
        if (minimal) {
            Text(count.toString(), numberModifier, style = style, color = color)
        } else {
            state.targetState = count
            val change = rememberTransition(state, label = "count")
            change.AnimatedContent(
                modifier = numberModifier.clipToBounds(),
                contentAlignment = Alignment.CenterStart,
                transitionSpec = {
                    val sign = if (targetState > initialState) 1 else -1
                    val enter = fadeIn(SauceMotion.feedback()) + slideInVertically(SauceMotion.feedback()) { sign * it / 2 }
                    val exit = fadeOut(SauceMotion.exit()) + slideOutVertically(SauceMotion.exit()) { -sign * it / 2 }
                    (enter togetherWith exit).using(SizeTransform { _, _ -> SauceMotion.feedback() })
                },
            ) { value ->
                Text(
                    value.toString(),
                    modifier = if (value == count) Modifier else Modifier.clearAndSetSemantics {},
                    style = style,
                    color = color,
                )
            }
        }
    }
    if (prefix.isEmpty()) number(modifier)
    else FlowRow(modifier.semantics(mergeDescendants = true) {}) {
        Text(prefix, style = style, color = color)
        number(Modifier)
    }
}
