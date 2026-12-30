package com.markettwits.sportsouce.bottom_bar.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.bottom_bar.model.BottomBarConfiguration
import com.markettwits.sportsouce.bottom_bar.model.BottomNavigationItem
import kotlinx.coroutines.launch
import kotlin.math.hypot

private val revealMotion = tween<Float>(240, easing = SauceMotion.feedbackEasing)

@Composable
internal fun NavigationTab(
    item: BottomNavigationItem,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedReplay: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>? = null,
    content: @Composable BoxScope.(State<Float>) -> Unit,
) {
    val colors = SauceTheme.colors
    val interactions = remember(item.bottomBarConfiguration) { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val selection = animateFloatAsState(if (selected) 1f else 0f, revealMotion, label = "Navigation selection")
    val replay = sharedReplay ?: remember(item.bottomBarConfiguration) { Animatable(1f) }
    val progress = remember(selection, replay) { derivedStateOf { minOf(selection.value, replay.value) } }
    val scope = rememberCoroutineScope()

    val tabModifier = modifier.clip(shape)
        .then(if (sharedReplay != null) Modifier else Modifier.drawWithCache {
            val radius = hypot(size.width, size.height) / 2f
            onDrawBehind {
                val fraction = progress.value
                if (fraction > 0f) drawCircle(colors.actionSoft.copy(alpha = colors.actionSoft.alpha * fraction), radius * fraction)
            }
        })
        .then(if (focused) Modifier.border(1.dp, colors.action, shape) else Modifier)
        .semantics {
            testTag = when (item.bottomBarConfiguration) {
                BottomBarConfiguration.Home -> "nav_starts"
                BottomBarConfiguration.Review -> "nav_review"
                BottomBarConfiguration.MyStarts -> "nav_slots"
                BottomBarConfiguration.Profile -> "nav_profile"
            }
            val count = item.badgeCount?.takeIf { it > 0 }
            if (count != null) stateDescription = "Уведомлений: $count"
            else if (item.hasNews) stateDescription = "Есть обновления"
        }
        .selectable(
            selected = selected,
            role = Role.Tab,
            interactionSource = interactions,
            indication = ripple(bounded = false, color = colors.action),
            onClick = {
                if (selected) scope.launch {
                    replay.animateTo(0.14f, tween(SauceMotion.feedbackMillis / 2, easing = SauceMotion.feedbackEasing))
                    replay.animateTo(1f, revealMotion)
                }
                onClick()
            },
        )
    Box(modifier = tabModifier, contentAlignment = Alignment.Center) { content(progress) }
}

/** Measure both font faces in the same slot and expose a single accessible label. */
@Composable
internal fun NavigationTabLabel(title: String, style: TextStyle, color: Color, progress: State<Float>) {
    Box(Modifier.fillMaxWidth()) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().drawWithCache {
                val paint = Paint()
                val bounds = Rect(Offset.Zero, size)
                onDrawWithContent {
                    // Apply opacity to drawing only, so the real text node stays accessible.
                    val alpha = progress.value
                    when {
                        alpha == 1f -> drawContent()
                        alpha > 0f -> {
                            paint.alpha = alpha
                            drawContext.canvas.withSaveLayer(bounds, paint) { drawContent() }
                        }
                    }
                }
            },
            style = style,
            color = color,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}.graphicsLayer {
                alpha = 1f - progress.value
            },
            style = style,
            color = color,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}
