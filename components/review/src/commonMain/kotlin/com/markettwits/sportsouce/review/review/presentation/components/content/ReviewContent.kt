package com.markettwits.sportsouce.review.review.presentation.components.content

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.news.common.model.NewsItem
import com.markettwits.sportsouce.news.news_list.components.NewsContent
import com.markettwits.sportsouce.review.review.di.stageFirstReviewFrame
import com.markettwits.sportsouce.review.review.domain.ReviewPhotoAlbum
import com.markettwits.sportsouce.review.review.presentation.ReviewDestination
import com.markettwits.sportsouce.review.review.presentation.components.actual.ActualStartsShimmer
import com.markettwits.sportsouce.review.review.presentation.components.actual.actualColumns
import com.markettwits.sportsouce.review.review.presentation.components.actual.actualGap
import com.markettwits.sportsouce.review.review.presentation.components.actual.actualStarts
import com.markettwits.sportsouce.review.review.presentation.components.albums.ReviewPhotoAlbums
import com.markettwits.sportsouce.review.review.presentation.components.archive.ArchiveStarts
import com.markettwits.sportsouce.review.review.presentation.components.products.SalesProductsContent
import com.markettwits.sportsouce.review.review.presentation.components.review_menu.ReviewMenu
import com.markettwits.sportsouce.review.review.presentation.components.social_network.SocialNetwork
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

@Composable
internal fun ReviewContent(
    scroll: LazyListState,
    modifier: Modifier,
    error: SauceError?,
    onRetry: () -> Unit,
    retryEnabled: Boolean,
    news: List<NewsItem>,
    actual: List<StartsListItem>,
    archive: List<StartsListItem>,
    archiveOffset: Int?,
    archiveFailed: Boolean,
    loadArchive: (Int) -> Unit,
    products: List<ShopItem>,
    merchProducts: List<ShopItem>,
    onClickStart: (StartsListItem) -> Unit,
    onClickNewsInfo: (NewsItem) -> Unit,
    onClickMenu: (ReviewDestination) -> Unit,
    onClickProduct: (ShopItem) -> Unit,
    onClickShowMoreProducts: () -> Unit,
    onClickShowMoreMerchProducts: () -> Unit,
    onClickTelegram: () -> Unit,
    onClickVk: () -> Unit,
    hasLoaded: Boolean,
    coverReady: Boolean,
    isLoading: Boolean = false,
    photoAlbums: List<ReviewPhotoAlbum> = emptyList(),
    photoAlbumsLoading: Boolean = false,
    photoAlbumsFailed: Boolean = false,
    onClickPhotoAlbum: (Int) -> Unit = {},
    onRetryPhotoAlbums: () -> Unit = {},
    newsModifier: Modifier = Modifier,
    newsAutoAdvance: Boolean = true,
    onNewsCoverColorChange: (Color) -> Unit = {},
    notification: @Composable ((Modifier) -> Unit),
) {
    // Keep the existing placeholder for one frame while the first news carousel is laid out.
    // Cached content, errors, refreshes and restored scroll positions bypass this path.
    val empty = news.isEmpty() && actual.isEmpty() && error == null
    val splitFrame = stageFirstReviewFrame && deferActualStarts(
        empty = empty,
        bothReady = news.isNotEmpty() && actual.isNotEmpty() && error == null,
        scroll = scroll,
    )
    val deferReviewTail = stageFirstReviewFrame && shouldDeferReviewTail(
        initialLoading = isLoading && !hasLoaded && empty,
        splitFrame = splitFrame,
        scroll = scroll,
    )
    val ready = reviewReady(hasLoaded, error != null, splitFrame)
    BoxWithConstraints(modifier.reviewStartup(ready, coverReady)) {
        if (error != null && photoAlbums.isEmpty()) {
            // Center in the window like Starts, accounting for the area above the scroll viewport.
            val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
            val minHeight = (maxHeight * 2 - windowHeight).coerceIn(0.dp, maxHeight)
            SauceLazyColumn(Modifier.fillMaxSize(), state = scroll) {
                item(key = "error") {
                    error.SauceErrorNotice(
                        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight),
                        onClickRetry = onRetry,
                        retryEnabled = retryEnabled,
                        showSupportAction = true,
                        retryVariant = SauceButtonVariant.Primary,
                    )
                }
            }
            return@BoxWithConstraints
        }
        val available = (maxWidth - 20.dp).coerceAtLeast(0.dp)
        val columns = actualColumns(available)
        val cardWidth = (available - actualGap * (columns - 1)) / columns
        val rows = remember(actual, columns) { actual.take(12).chunked(columns) }
        SauceLazyColumn(Modifier.fillMaxSize(), state = scroll) {
            section("header", divider = false) {
                if (news.isNotEmpty() || isLoading) {
                    NewsContent(
                        modifier = newsModifier,
                        items = news,
                        isLoading = isLoading,
                        autoAdvance = newsAutoAdvance,
                        scrolling = { scroll.isScrollInProgress },
                        onActiveCoverColorChange = onNewsCoverColorChange,
                        onClickItem = onClickNewsInfo,
                    )
                }
                ReviewMenu(onClick = onClickMenu)
                notification(Modifier)
            }
            if (actual.isNotEmpty() && !splitFrame) {
                actualStarts(rows, cardWidth, onClickStart)
            } else if (isLoading || splitFrame) {
                section("actual") { ActualStartsShimmer() }
            }
            // The one-row skeleton is shorter than the feed. Until starts take their
            // place, a list at the top would compose albums just to discard them.
            if (deferReviewTail) return@SauceLazyColumn
            if (photoAlbums.isNotEmpty() || photoAlbumsLoading || photoAlbumsFailed) {
                section("albums") {
                    ReviewPhotoAlbums(photoAlbums, photoAlbumsLoading, photoAlbumsFailed,
                        onClickPhotoAlbum, { onClickMenu(ReviewDestination.Albums) }, onRetryPhotoAlbums)
                }
            }
            if (actual.isNotEmpty()) {
                if (products.isNotEmpty()) {
                    section("sales", maxWidth = 1920.dp) {
                        SalesProductsContent(
                            title = "Акции",
                            items = products,
                            onClickItem = onClickProduct,
                            onClickShowMoreProducts = onClickShowMoreProducts,
                        )
                    }
                }
                section("social") { SocialNetwork(onClickVk = onClickVk, onClickTelegram = onClickTelegram) }
                if (archive.isNotEmpty() || archiveOffset != null) {
                    section("archive") {
                        ArchiveStarts(
                            starts = archive,
                            nextOffset = archiveOffset,
                            failed = archiveFailed,
                            loadPage = loadArchive,
                            onClick = onClickStart,
                        )
                    }
                }
                if (merchProducts.isNotEmpty()) {
                    section("merch", maxWidth = 1920.dp) {
                        SalesProductsContent(
                            title = "Мерч",
                            items = merchProducts,
                            onClickItem = onClickProduct,
                            onClickShowMoreProducts = onClickShowMoreMerchProducts,
                        )
                    }
                }
            }
            if (error != null) {
                // Albums have an independent cache and remain usable if only the main feed failed.
                item(key = "feed-error", contentType = "error") {
                    error.SauceErrorNotice(
                        modifier = Modifier.padding(top = SauceSpacing.extraLarge),
                        onClickRetry = onRetry,
                        retryEnabled = retryEnabled,
                        showSupportAction = true,
                        compact = true,
                    )
                }
            }
        }
    }
}

internal fun shouldDeferReviewTail(initialLoading: Boolean, splitFrame: Boolean, scroll: LazyListState): Boolean =
    splitFrame || (initialLoading && scroll.firstVisibleItemIndex == 0 && scroll.firstVisibleItemScrollOffset == 0)

// Do not report the frame that still contains the placeholder for the first row of starts.
internal fun reviewReady(hasLoaded: Boolean, failed: Boolean, splitFrame: Boolean): Boolean =
    failed || (hasLoaded && !splitFrame)

@Composable
internal expect fun Modifier.reviewStartup(ready: Boolean, coverReady: Boolean): Modifier

@Composable
internal fun deferActualStarts(empty: Boolean, bothReady: Boolean, scroll: LazyListState): Boolean {
    var waiting by remember { mutableStateOf(empty) }
    if (!waiting || empty) return false
    val defer = bothReady && scroll.firstVisibleItemIndex == 0 && scroll.firstVisibleItemScrollOffset == 0
    LaunchedEffect(defer) {
        if (defer) withFrameNanos { }
        waiting = false
    }
    return defer
}

private fun LazyListScope.section(
    id: String,
    maxWidth: Dp = 1160.dp,
    divider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    item(key = id, contentType = id) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxWidth().widthIn(max = maxWidth)) {
                if (divider) HorizontalDivider(Modifier.padding(10.dp))
                content()
            }
        }
    }
}
