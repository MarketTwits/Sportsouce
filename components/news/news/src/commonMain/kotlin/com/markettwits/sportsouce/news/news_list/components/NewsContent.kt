package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.progress.SauceSkeletonRegion
import com.markettwits.core_ui.items.seasonal.SeasonalAtmosphere
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.news.common.model.NewsItem
import kotlinx.coroutines.flow.first

@Composable
fun NewsContent(
    modifier: Modifier = Modifier,
    items: List<NewsItem>,
    isLoading: Boolean = false,
    autoAdvance: Boolean = true,
    onActiveCoverColorChange: (Color) -> Unit = {},
    scrolling: () -> Boolean = { false },
    onClickItem: (NewsItem) -> Unit
) {
    val banners = remember(items) { items.asSequence().distinctBy { it.id }.take(10).toList() }
    val loadingPages = isLoading && banners.isEmpty()
    val pager = rememberPagerState { if (loadingPages) 3 else banners.size }
    val coverColors = remember { mutableStateMapOf<String, Color>() }
    val progress = remember { mutableFloatStateOf(0f) }
    NewsPlayback(pager, banners, coverColors, progress, autoAdvance, onActiveCoverColorChange)

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cardWidth = (maxWidth * 0.88f).coerceAtMost(560.dp)
        val sidePadding = 16.dp.coerceAtMost((maxWidth - cardWidth) / 2)
        val pageSpacing = 16.dp
        val coverTop = 12.dp
        if (loadingPages || banners.isNotEmpty()) {
            val colors = SauceTheme.colors
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            // Keep the pager and its layout alive while the placeholder pages are replaced.
            SauceSkeletonRegion(loadingPages, "Загрузка новостей") { reveal ->
                HorizontalPager(
                    state = pager,
                    userScrollEnabled = !loadingPages,
                    modifier = Modifier.fillMaxWidth().then(
                        if (loadingPages) {
                            reveal ?: Modifier.clearAndSetSemantics {}.graphicsLayer { alpha = 0f }
                        } else Modifier
                    ),
                    pageSize = remember(cardWidth) { PageSize.Fixed(cardWidth) },
                    pageSpacing = pageSpacing,
                    contentPadding = PaddingValues(
                        start = sidePadding,
                        end = maxWidth - cardWidth - sidePadding,
                        top = coverTop,
                        bottom = 8.dp,
                    ),
                    key = { if (loadingPages) "loading-news-$it" else banners[it].id },
                ) { page ->
                    if (loadingPages) {
                        NewsItemCardShimmer(cardWidth = cardWidth)
                        return@HorizontalPager
                    }
                    val item = banners[page]
                    NewsItemCard(
                        newsInfo = item,
                        cardWidth = cardWidth,
                        onCoverColor = { coverColors[item.imageUrl] = it },
                        coverOverlay = {
                            if (banners.size > 1) {
                                val cover = (coverColors[item.imageUrl] ?: Color.Unspecified).takeOrElse { colors.action }
                                val track = lerp(cover, Color.Black, 0.58f).copy(alpha = 0.74f)
                                val fill = lerp(cover, Color.White, 0.52f)
                                Box(
                                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).graphicsLayer().drawBehind {
                                        drawRect(track)
                                        if (page == pager.settledPage) {
                                            val width = size.width * progress.floatValue
                                            drawRect(
                                                color = fill,
                                                topLeft = Offset(if (rtl) size.width - width else 0f, 0f),
                                                size = Size(width, size.height),
                                            )
                                        }
                                    },
                                )
                            }
                        },
                        onClick = onClickItem,
                    )
                }
            }
            // One layer across the carousel, independent of pager movement and title height.
            if (!loadingPages && autoAdvance) {
                SeasonalAtmosphere(modifier = Modifier.height(coverTop + cardWidth / NewsCoverRatio)) {
                    scrolling() || pager.isScrollInProgress
                }
            }
        }
    }
}

// Keep timer, gesture and sampled colour changes out of the pager's composition.
@Composable
private fun NewsPlayback(
    pager: PagerState,
    banners: List<NewsItem>,
    coverColors: SnapshotStateMap<String, Color>,
    progress: MutableFloatState,
    autoAdvance: Boolean,
    onActiveCoverColorChange: (Color) -> Unit,
) {
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    val settledPage = pager.settledPage
    val activeBanner = banners.getOrNull(settledPage)
    val activeColor = coverColors[activeBanner?.imageUrl] ?: Color.Unspecified

    LaunchedEffect(banners) {
        val urls = banners.mapTo(mutableSetOf()) { it.imageUrl }
        coverColors.keys.retainAll(urls)
    }
    LaunchedEffect(activeColor) { onActiveCoverColorChange(activeColor) }
    LaunchedEffect(autoAdvance, dragged, settledPage, activeBanner?.id, banners.size) {
        progress.floatValue = 0f
        if (!autoAdvance || dragged || banners.size < 2 || activeBanner == null) return@LaunchedEffect
        snapshotFlow { pager.isScrollInProgress }.first { !it }
        val startedAt = withFrameNanos { it }
        // Only the thin timer needs refreshing. Keep the pager and gestures at display rate.
        var nextTick = ProgressTickNanos
        while (true) {
            val elapsed = withFrameNanos { it - startedAt }
            if (elapsed < nextTick && elapsed < NewsIntervalNanos) continue
            progress.floatValue = (elapsed.toFloat() / NewsIntervalNanos).coerceIn(0f, 1f)
            if (elapsed >= NewsIntervalNanos) break
            nextTick = (elapsed / ProgressTickNanos + 1) * ProgressTickNanos
        }
        snapshotFlow { pager.isScrollInProgress }.first { !it }
        if (pager.settledPage == settledPage) {
            pager.animateScrollToPage((settledPage + 1) % banners.size)
        }
    }
}

private const val NewsIntervalNanos = 6_500_000_000L
private const val ProgressTickNanos = 1_000_000_000L / 30
