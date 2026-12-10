package com.markettwits.core_ui.items.components.progress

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.Shapes

enum class SauceSkeletonVariant {
    HorizontalItem,
    MediaCard,
    CompactRow,
}

/** Provides one synchronized shimmer phase and accessible loading label for a skeleton region. */
@Composable
fun SauceSkeletonGroup(
    modifier: Modifier = Modifier,
    contentDescription: String = "Загрузка",
    active: Boolean = true,
    content: @Composable () -> Unit,
) {
    val progress = if (active) {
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
    } else null
    CompositionLocalProvider(LocalSauceShimmerProgress provides progress) {
        Box(
            modifier = if (active) modifier.semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            } else modifier,
        ) {
            content()
        }
    }
}

/** Decorative loading placeholder; the section supplies its single accessible loading label. */
@Composable
fun SauceSkeleton(modifier: Modifier = Modifier, shape: Shape = SauceShapes.badge) {
    Box(
        modifier
            .clearAndSetSemantics {}
            .clip(shape)
            .shimmer()
            .background(SauceTheme.colors.textMuted.copy(alpha = 0.12f)),
    )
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
            val titleHeight = with(density) { typography.titleSmall.lineHeight.toDp() }
            val detailsHeight = with(density) { typography.bodySmall.lineHeight.toDp() }
            OnBackgroundCard(modifier = modifier) {
                SauceSkeleton(Modifier.fillMaxWidth().aspectRatio(16f / 11f))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SauceSkeleton(Modifier.fillMaxWidth(0.7f).height(titleHeight * if (showSecondaryLine) 2 else 1))
                    if (showSecondaryLine) {
                        SauceSkeleton(Modifier.fillMaxWidth(0.5f).height(detailsHeight))
                    }
                    SauceSkeleton(Modifier.width(80.dp).height(maxOf(18.dp, detailsHeight)))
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
