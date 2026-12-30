package com.markettwits.sportsouce.review.review.presentation.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffold
import com.markettwits.core_ui.items.components.toolbar.ScrollStrategy
import com.markettwits.core_ui.items.components.toolbar.rememberCollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.image.rememberImageBackdropTint
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.LocalWebRendering
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.review.review.di.shareReviewBackdrop
import com.markettwits.sportsouce.review.review.presentation.component.ReviewComponent
import com.markettwits.sportsouce.review.review.presentation.components.content.ReviewContent
import com.markettwits.sportsouce.review.review.presentation.store.ReviewStore
import com.markettwits.sportsouce.start.search.search.presentation.components.publish.StartsSearchBarPublic

@Composable
fun ReviewScreen(
    component: ReviewComponent,
    notification: @Composable ((Modifier) -> Unit),
    toolbarActions: @Composable () -> Unit = {},
) {
    val state by component.value.collectAsState()
    val lifecycle = component.lifecycle
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.state == Lifecycle.State.RESUMED) }
    DisposableEffect(lifecycle) {
        val callbacks = object : Lifecycle.Callbacks {
            override fun onResume() { resumed = true }
            override fun onPause() { resumed = false }
        }
        lifecycle.subscribe(callbacks)
        onDispose { lifecycle.unsubscribe(callbacks) }
    }

    val colors = SauceTheme.colors
    val hasContent = state.review.news.isNotEmpty() || state.review.actualStarts.isNotEmpty() ||
        !state.review.products.isNullOrEmpty() || !state.review.merchProducts.isNullOrEmpty()
    // The web tab already slides into place. Avoid a second animated layer over the whole feed.
    val revealModifier = if (LocalWebRendering.current) Modifier else {
        val reveal = remember { Animatable(if (hasContent) 1f else 0f) }
        LaunchedEffect(hasContent) {
            if (hasContent && reveal.value < 1f) {
                reveal.animateTo(1f, tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing))
            }
        }
        remember(hasContent, reveal) {
            Modifier.graphicsLayer { alpha = if (hasContent) .45f + .55f * reveal.value else 1f }
        }
    }
    val scroll = rememberLazyListState()
    val toolbarState = rememberCollapsingToolbarScaffoldState()
    var newsHeight by remember { mutableIntStateOf(0) }
    val newsModifier = remember { Modifier.onSizeChanged { newsHeight = it.height } }
    var coverColor by remember(state.review.news.isEmpty()) { mutableStateOf(Color.Unspecified) }
    val tint by rememberImageBackdropTint(coverColor)
    val carouselVisibility by remember(scroll) {
        derivedStateOf {
            if (newsHeight == 0 || scroll.firstVisibleItemIndex != 0) 0f
            else (1f - scroll.firstVisibleItemScrollOffset.toFloat() / newsHeight).coerceIn(0f, 1f)
        }
    }
    val scrimColor by remember(colors.background, tint) {
        derivedStateOf { lerp(colors.background, tint, carouselVisibility) }
    }
    val carouselActive by remember(scroll) { derivedStateOf { carouselVisibility > 0.5f } }
    val glassFadeDistance = with(LocalDensity.current) { 40.dp.toPx() }

    val glassAlpha by remember(scroll, glassFadeDistance) {
        derivedStateOf {
            if (scroll.firstVisibleItemIndex > 0) 1f
            else (scroll.firstVisibleItemScrollOffset / glassFadeDistance).coerceIn(0f, 1f)
        }
    }

    val statusBars = WindowInsets.statusBars
    CollapsingToolbarScaffold(
        modifier = Modifier.fillMaxSize().drawWithContent {
            drawContent()
            // The search bar scrolls away. Keep the system clock clear of the feed beneath it.
            val statusHeight = statusBars.getTop(this).toFloat()
            if (statusHeight > 0 && glassAlpha > 0f) {
                drawRect(colors.background, size = Size(size.width, statusHeight), alpha = glassAlpha)
            }
        },
        toolbarBackdrop = {
            if (scrimColor != colors.background) {
                val toolbarBottom = (toolbarState.toolbarState.height + toolbarState.offsetY).coerceAtLeast(0)
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(scrimColor, colors.background),
                        endY = toolbarBottom + newsHeight * carouselVisibility,
                    )
                )
            } else {
                drawRect(colors.background)
            }
        },
        state = toolbarState,
        scrollStrategy = ScrollStrategy.EnterAlways,
        toolbarGlassColor = scrimColor,
        toolbarGlassAlpha = glassAlpha,
        toolbarFloatingGlass = true,
        shareToolbarBackdrop = shareReviewBackdrop,
        toolbar = {
            StartsSearchBarPublic(
                onClickSearchPanel = {
                    component.obtainEvent(ReviewStore.Intent.OnClickSearch)
                },
                onClickSettings = {
                    component.obtainEvent(ReviewStore.Intent.OnClickSettings)
                },
                actions = { toolbarActions() },
            )
        }
    ) {
        val refresh = { component.obtainEvent(ReviewStore.Intent.Launch(true)) }
        PullToRefreshScreen(
            isRefreshing = state.isRefreshing,
            onRefresh = refresh,
        ) {
            ReviewContent(
                scroll = scroll,
                modifier = Modifier.fillMaxSize().then(revealModifier),
                error = state.error,
                onRetry = refresh,
                retryEnabled = !state.isLoading && !state.isRefreshing,
                isLoading = state.isLoading && state.error == null,
                hasLoaded = state.hasLoaded,
                coverReady = coverColor != Color.Unspecified,
                photoAlbums = state.visibleAlbums,
                photoAlbumsLoading = state.photoAlbumsLoading && state.error == null,
                // The screen-level retry reloads both requests. Only offer a separate retry after success.
                photoAlbumsFailed = state.photoAlbumsFailed && state.hasLoaded && state.error == null,
                onClickPhotoAlbum = { component.obtainEvent(ReviewStore.Intent.OnClickPhotoAlbum(it)) },
                onRetryPhotoAlbums = { component.obtainEvent(ReviewStore.Intent.OnRetryPhotoAlbums) },
                news = state.review.news,
                newsModifier = newsModifier,
                newsAutoAdvance = resumed && carouselActive,
                onNewsCoverColorChange = { coverColor = it },
                actual = state.review.actualStarts,
                archive = state.review.archiveStarts,
                archiveOffset = state.archiveOffset,
                archiveFailed = state.archiveFailed,
                loadArchive = { component.obtainEvent(ReviewStore.Intent.OnLoadArchive(it)) },
                products = state.review.products ?: emptyList(),
                merchProducts = state.review.merchProducts ?: emptyList(),
                notification = notification,
                onClickStart = {
                    component.obtainEvent(ReviewStore.Intent.OnClickItem(it))
                },
                onClickNewsInfo = {
                    component.obtainEvent(ReviewStore.Intent.OnClickNews(it))
                },
                onClickMenu = {
                    component.obtainEvent(ReviewStore.Intent.OnClickMenu(it))
                },
                onClickProduct = {
                    component.obtainEvent(ReviewStore.Intent.OnClickProduct(it))
                },
                onClickTelegram = {
                    component.obtainEvent(ReviewStore.Intent.OnClickTelegram)
                },
                onClickShowMoreProducts = {
                    component.obtainEvent(ReviewStore.Intent.OnClickShowMoreSalesProducts)
                },
                onClickShowMoreMerchProducts = {
                    component.obtainEvent(ReviewStore.Intent.OnClickShowMoreMerchProducts)
                },
                onClickVk = {
                    component.obtainEvent(ReviewStore.Intent.OnClickVk)
                }
            )
        }
    }
}
