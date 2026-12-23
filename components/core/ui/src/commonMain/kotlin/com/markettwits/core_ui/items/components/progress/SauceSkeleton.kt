package com.markettwits.core_ui.items.components.progress

import com.markettwits.core_ui.items.theme.LocalWebRendering
import com.markettwits.core_ui.items.theme.useDirectSkeletonHighlight
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.Shapes

enum class SauceSkeletonVariant {
    HorizontalItem,
    MediaCard,
    CompactRow,
}

private const val SkeletonDelayMillis = 180L
private const val SkeletonFadeMillis = 100

/**
 * One clock per independent load, outside the lazy item lambda. A null modifier means the
 * placeholders should not be composed yet. Never use it to decide when to show data or errors.
 */
@Composable
fun rememberSauceSkeletonModifier(loading: Boolean, requestKey: Any? = Unit): Modifier? {
    if (!loading || !LocalShimmerEnabled.current) return null
    val opacity = remember(requestKey) { Animatable(0f) }
    var ready by remember(requestKey) { mutableStateOf(false) }
    LaunchedEffect(opacity) {
        // Keep the threshold independent of the system animation duration scale.
        val start = withFrameMillis { it }
        do {
            val elapsed = withFrameMillis { it } - start
        } while (elapsed < SkeletonDelayMillis)
        ready = true
        opacity.animateTo(1f, tween(SkeletonFadeMillis, easing = SauceMotion.feedbackEasing))
    }
    return if (ready) Modifier.graphicsLayer { alpha = opacity.value } else null
}

/** Use when the whole content is a placeholder during the initial load. */
@Composable
fun SauceSkeletonGroup(
    modifier: Modifier = Modifier,
    contentDescription: String = "Загрузка",
    active: Boolean = true,
    reserveSpace: Boolean = false,
    content: @Composable () -> Unit,
) {
    SauceSkeletonRegion(active, contentDescription, modifier) { reveal ->
        when {
            !active -> content()
            reveal != null -> Box(reveal) { content() }
            // Keep following controls stationary without announcing or drawing loading content.
            reserveSpace -> Box(Modifier.clearAndSetSemantics {}.graphicsLayer { alpha = 0f }) { content() }
        }
    }
}

/** In mixed lists keep the real header and controls present and apply the modifier only to skeleton rows. */
@Composable
fun SauceSkeletonRegion(
    active: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    requestKey: Any? = Unit,
    content: @Composable (reveal: Modifier?) -> Unit,
) {
    val reveal = rememberSauceSkeletonModifier(active, requestKey)
    val progress = if (reveal != null) {
        val transition = rememberInfiniteTransition(label = "sauce_shimmer_group")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sauce_shimmer_group_progress",
        )
    } else if (active) remember { mutableStateOf(0f) } else null
    CompositionLocalProvider(LocalSauceShimmerProgress provides progress) {
        Box(
            modifier = if (reveal != null) modifier.semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            } else modifier,
        ) {
            content(reveal)
        }
    }
}

/** Decorative loading placeholder; the section supplies its single accessible loading label. */
@Composable
fun SauceSkeleton(modifier: Modifier = Modifier, shape: Shape = SauceShapes.badge) {
    val clipped = modifier.clearAndSetSemantics {}.clip(shape)
    val base = SauceTheme.colors.textMuted.copy(alpha = 0.12f)
    Box(
        if (LocalWebRendering.current || useDirectSkeletonHighlight) {
            clipped.background(base).skeletonHighlight()
        } else {
            clipped.shimmer().background(base)
        },
    )
}

@Composable
fun sauceSkeletonLineHeight(style: TextStyle): Dp {
    val line = rememberTextMeasurer().measure("Аг", style = style, softWrap = false)
    return with(LocalDensity.current) { line.size.height.toDp() }
}

/** Keep the same line box as the final label, including the user's font scale. */
@Composable
fun SauceSkeletonLine(style: TextStyle, modifier: Modifier = Modifier) {
    val height = sauceSkeletonLineHeight(style)
    SauceSkeleton(modifier.height(height).padding(vertical = height * .18f), SauceShapes.button)
}

/** Card-shaped loading placeholder matching horizontal list items, media cards, or compact rows. */
@Composable
fun SauceListPlaceholder(
    variant: SauceSkeletonVariant,
    modifier: Modifier = Modifier,
    showSecondaryLine: Boolean = false,
) {
    val typography = MaterialTheme.typography
    val density = LocalDensity.current
    when (variant) {
        SauceSkeletonVariant.HorizontalItem -> {
            val titleHeight = with(density) { typography.titleMedium.lineHeight.toDp() }
            val metaHeight = with(density) { typography.bodySmall.lineHeight.toDp() }
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .padding(10.dp),
            ) {
                SauceSkeleton(
                    modifier = Modifier.width(130.dp).fillMaxHeight(),
                    shape = Shapes.large,
                )
                Column(
                    modifier = Modifier.weight(1f).padding(start = SauceSpacing.medium, end = SauceSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                ) {
                    SauceSkeleton(Modifier.fillMaxWidth(0.85f).height(titleHeight))
                    SauceSkeleton(Modifier.fillMaxWidth(0.6f).height(titleHeight))
                    SauceSkeleton(Modifier.width(96.dp).height(22.dp), SauceShapes.badge)
                    SauceSkeleton(Modifier.fillMaxWidth(0.55f).height(metaHeight))
                    SauceSkeleton(Modifier.fillMaxWidth(0.75f).height(metaHeight))
                }
            }
        }

        SauceSkeletonVariant.MediaCard -> {
            OnBackgroundCard(modifier = modifier) {
                SauceSkeleton(Modifier.fillMaxWidth().aspectRatio(16f / 11f), RectangleShape)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(SauceSpacing.large),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                ) {
                    Column {
                        SauceSkeletonLine(typography.titleSmall, Modifier.fillMaxWidth(.7f))
                        if (showSecondaryLine) SauceSkeletonLine(typography.titleSmall, Modifier.fillMaxWidth(.5f))
                    }
                    if (showSecondaryLine) SauceSkeletonLine(typography.bodySmall, Modifier.fillMaxWidth(.58f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SauceSkeleton(Modifier.size(18.dp))
                        SauceSkeletonLine(typography.bodySmall, Modifier.width(64.dp))
                    }
                }
            }
        }

        SauceSkeletonVariant.CompactRow -> {
            OnBackgroundCard(modifier = modifier) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SauceSkeleton(Modifier.size(34.dp))
                    SauceSkeleton(Modifier.fillMaxWidth(0.75f).height(18.dp))
                    SauceSkeleton(Modifier.fillMaxWidth().height(44.dp))
                    SauceSkeleton(Modifier.align(Alignment.End).width(120.dp).height(40.dp))
                }
            }
        }
    }
}
