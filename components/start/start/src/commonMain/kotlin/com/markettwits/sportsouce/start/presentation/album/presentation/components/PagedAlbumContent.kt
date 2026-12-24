package com.markettwits.sportsouce.start.presentation.album.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.paging.*
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core.errors.api.composable.SauceErrorMessage
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.navigation.excludeReservedBottomInset
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.rememberSauceSkeletonModifier
import com.markettwits.core_ui.items.components.topbar.*
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.screens.PhotoHeaderSystemBars
import com.markettwits.core_ui.items.image.rememberPosterViewport
import com.markettwits.core_ui.items.screens.SaucePhotoViewer
import com.markettwits.core_ui.items.screens.photoViewerHostInsets
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.presentation.album.domain.AlbumPhoto
import com.markettwits.sportsouce.start.presentation.album.domain.StartAlbumDetails
import com.markettwits.sportsouce.start.presentation.album.presentation.store.StartAlbumStore
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
internal fun AlbumTagFilters(tags: List<String>, selected: Set<String>, onToggle: (String) -> Unit, onClear: () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AlbumTagChip("Все фото", selected.isEmpty(), onClear)
        tags.forEach { tag -> AlbumTagChip(tag, tag in selected) { onToggle(tag) } }
    }
}

@Composable
private fun AlbumTagChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChipBase(
        selected = selected,
        onClick = onClick,
        label = label,
        maxLines = 1,
        leadingIcon = {
            Icon(if (selected) SauceIcons.Check else SauceIcons.Hash, null, Modifier.size(14.dp))
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PagedAlbumContent(
    albumState: StartAlbumStore.State,
    photos: LazyPagingItems<AlbumPhoto>,
    onRetry: () -> Unit,
    onClear: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState(),
    overscroll: AlbumOverscrollEffect = remember { AlbumOverscrollEffect() },
    onEvent: (StartAlbumStore.Intent) -> Unit = {},
) {
    val pageError = listOf(photos.loadState.refresh, photos.loadState.append, photos.loadState.prepend).any { it is LoadState.Error }
    val refreshing = photos.loadState.refresh is LoadState.Loading
    val loading = albumState.isLoading || refreshing
    val endReached = (photos.loadState.append as? LoadState.NotLoading)?.endOfPaginationReached == true
    val bounceReady = !loading && albumState.error == null && photos.loadState.refresh is LoadState.NotLoading &&
        (photos.itemCount > 0 || endReached)
    var selectedIndex by rememberSaveable(albumState.photos) { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val tiles = rememberPosterViewport(gridState)
    val sources = remember { AlbumPhotoSources() }
    val selection = albumState.selectedPhotos
    val selectionMode = selection.isNotEmpty()
    // The viewer can hide system bars in its own window. Their visibility must
    // not resize the album underneath or move the shared-transition destination.
    val systemBarInsets = photoViewerHostInsets()
    val bottomPadding = systemBarInsets.excludeReservedBottomInset().asPaddingValues().calculateBottomPadding() +
        if (selectionMode) 100.dp else 0.dp
    val loadingMetadata = albumState.album == null && albumState.isLoading && albumState.error == null
    val placeholder = rememberSauceSkeletonModifier(
        loading = (loadingMetadata || (loading && photos.itemCount == 0)) &&
            albumState.error == null && photos.loadState.refresh !is LoadState.Error,
        requestKey = albumState.selectedTags,
    )
    val album = albumState.album ?: if (loadingMetadata) StartAlbumDetails(
        "Фотоальбом", "", "", 0, emptyList(), albumState.images.firstOrNull().orEmpty()) else null
    val hasTags = !album?.tags.isNullOrEmpty()
    // Tags change the paging generation, but leave the cover at its current collapse position.
    var previousTags by remember { mutableStateOf(albumState.selectedTags) }
    var filtersHeight by remember(hasTags) { mutableIntStateOf(0) }
    var countHeight by remember { mutableIntStateOf(0) }
    var noticeHeight by remember(albumState.error, photos.itemCount, photos.loadState.refresh, albumState.selectedTags) { mutableIntStateOf(0) }
    LaunchedEffect(albumState.selectedTags) {
        if (previousTags != albumState.selectedTags && gridState.firstVisibleItemIndex > 0) {
            gridState.scrollToItem(if (album != null) 1 else 0)
        }
        previousTags = albumState.selectedTags
    }
    val headerItems = (if (album == null) 0 else if (hasTags) 3 else 2) + if (albumState.error != null) 1 else 0
    val density = LocalDensity.current
    val toolbarHeight = 56.dp + systemBarInsets.asPaddingValues().calculateTopPadding()
    val pinnedHeaderHeight = with(density) { toolbarHeight.roundToPx() } + filtersHeight
    SauceTopBarOverlayHost {
        BoxWithConstraints(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
            val coverHeight = if (album != null) {
                minOf(441.dp + (toolbarHeight - 56.dp), maxHeight * .72f)
                    .coerceAtLeast(toolbarHeight + 240.dp * density.fontScale)
            } else toolbarHeight
            val captionHeight = coverHeight - toolbarHeight - if (hasTags) 25.dp else 0.dp
            val noticeModifier = Modifier.fillMaxWidth().onSizeChanged { noticeHeight = it.height }
            val columns = with(AlbumGridCells) { with(density) { calculateCrossAxisCellSizes(maxWidth.roundToPx(), 1.dp.roundToPx()) } }
            val cells = if (placeholder != null && photos.itemCount == 0) 12 else photos.itemCount
            val rows = (cells + columns.size - 1) / columns.size
            val rowsHeight = with(density) { ((columns.firstOrNull() ?: 0) * rows).toDp() } + (rows - 1).coerceAtLeast(0).dp
            // A short or empty filtered result still leaves enough scroll range to keep the cover collapsed.
            val fillHeight = (maxHeight - toolbarHeight - bottomPadding - with(density) { (filtersHeight + countHeight + noticeHeight).toDp() } - rowsHeight).coerceAtLeast(0.dp)
            val extent = with(density) { captionHeight.toPx() }
            val offset = { albumCoverScrollOffset(gridState, extent) }
            val progress = { if (extent > 0f) offset() / extent else 1f }
            val darkTheme = LocalDarkOrLightTheme.current
            val lightStatusIcons by remember(gridState, extent, darkTheme, album != null) { derivedStateOf {
                darkTheme || (album != null && albumCoverPinnedAlpha(if (extent > 0f) albumCoverScrollOffset(gridState, extent) / extent else 1f) < .5f)
            } }
            if (selectedIndex < 0) PhotoHeaderSystemBars(lightIcons = lightStatusIcons)
            SideEffect {
                overscroll.viewportHeight = with(density) { maxHeight.toPx() }
                overscroll.updateBounds { delta ->
                    bounceReady && if (delta > 0f) !gridState.canScrollBackward
                    else endReached && !gridState.canScrollForward
                }
            }
            val stretch = { overscroll.offset.coerceAtLeast(0f) }
            SauceTopBarBackdrop(Modifier.fillMaxSize().clipToBounds()) {
                if (album != null) AlbumCoverBackground(album.coverImage, coverHeight + with(density) { stretch().toDp() }, offset, progress)
                // The full-bleed source scrolls beneath overlay glass; chrome never captures itself.
                CompositionLocalProvider(LocalSauceTopBar provides null) {
                    SauceLazyVerticalGrid(columns = AlbumGridCells, state = gridState, modifier = Modifier.fillMaxSize()
                        .offset { IntOffset(0, overscroll.offset.roundToInt()) }
                        .albumSelectionGesture(gridState, sources, photos.itemSnapshotList.items, selection, albumState.exportProgress == null,
                        visibleTop = { pinnedHeaderHeight.toFloat() }, photoIndexOffset = photos.itemSnapshotList.placeholdersBefore) { onEvent(StartAlbumStore.Intent.SelectPhotos(it)) },
                        overscrollEffect = overscroll,
                        contentPadding = PaddingValues(top = toolbarHeight, bottom = bottomPadding), horizontalArrangement = Arrangement.spacedBy(1.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        if (album != null) {
                            item(key = "cover", span = { GridItemSpan(maxLineSpan) }, contentType = "cover") {
                                if (loadingMetadata && placeholder == null) {
                                    Spacer(Modifier.height(captionHeight))
                                } else {
                                    Box(if (loadingMetadata) placeholder ?: Modifier else Modifier) {
                                        AlbumCoverCaption(album, captionHeight, offset, progress, loadingMetadata, stretch)
                                    }
                                }
                            }
                            if (hasTags) item(key = "tags", span = { GridItemSpan(maxLineSpan) }, contentType = "tags") {
                                Spacer(Modifier.height(with(density) { filtersHeight.toDp() }))
                            }
                            item(key = "count", span = { GridItemSpan(maxLineSpan) }, contentType = "count") {
                                val count = albumState.filteredCount?.let { "$it фото" }
                                    ?: if (albumState.selectedTags.isEmpty()) "${album.photosCount} фото" else "Поиск фотографий…"
                                Box(Modifier.fillMaxWidth().onSizeChanged { countHeight = it.height }.background(SauceTheme.colors.background).padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    if (loadingMetadata) {
                                        if (placeholder != null) SauceSkeleton(placeholder.width(72.dp).height(18.dp))
                                        else Spacer(Modifier.height(18.dp))
                                    } else Text(count, style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textMuted)
                                }
                            }
                        }
                        when {
                            placeholder != null && photos.itemCount == 0 -> items(12, contentType = { "shimmer" }) {
                                SauceSkeleton(placeholder.fillMaxWidth().aspectRatio(1f), shape = AlbumPhotoShape)
                            }
                            albumState.error != null -> item(span = { GridItemSpan(maxLineSpan) }) {
                                AlbumPhotoNotice("Не удалось открыть альбом", albumState.error, "Повторить", onRetry, noticeModifier)
                            }
                            photos.loadState.refresh is LoadState.Error && photos.itemCount == 0 -> item(span = { GridItemSpan(maxLineSpan) }) {
                                AlbumPhotoNotice("Не удалось загрузить фотографии", "Проверьте соединение и повторите попытку.", "Повторить", photos::retry, noticeModifier)
                            }
                            !loading && photos.itemCount == 0 -> item(span = { GridItemSpan(maxLineSpan) }) {
                                if (albumState.selectedTags.isEmpty()) AlbumEmptyCard(noticeModifier)
                                else SauceEmptyState(
                                    title = "Фото не найдены",
                                    description = "Попробуйте выбрать другие теги.",
                                    modifier = noticeModifier,
                                    illustration = SauceEmptyIllustration.Photos,
                                    primaryAction = SauceStateAction("Сбросить теги", onClear, SauceButtonVariant.Outlined),
                                )
                            }
                        }
                        items(photos.itemCount, key = ::albumTileKey, contentType = { "photo" }) { index ->
                            photos[index]?.let { photo ->
                                AlbumPhotoTile(tiles, index, photo.url, "Фото ${index + 1}", sources, selectionMode, photo.id in selection,
                                    onLongClick = { onEvent(StartAlbumStore.Intent.TogglePhoto(photo)) }) {
                                    if (selectionMode) onEvent(StartAlbumStore.Intent.TogglePhoto(photo)) else selectedIndex = index
                                }
                            } ?: Spacer(Modifier.fillMaxWidth().aspectRatio(1f))
                        }
                        if (album != null && fillHeight > 0.dp) item(key = "fill", span = { GridItemSpan(maxLineSpan) }, contentType = "fill") {
                            Spacer(Modifier.height(fillHeight))
                        }
                    }
                }
            }
            if (album != null && hasTags) SauceTopBarOverlay(
                modifier = Modifier.fillMaxWidth().offset {
                    IntOffset(0, (with(density) { (toolbarHeight + captionHeight).toPx() } - offset() + stretch())
                        .coerceAtLeast(with(density) { toolbarHeight.toPx() }).roundToInt())
                }.onSizeChanged { filtersHeight = it.height }, primary = false,
                glassAlpha = { albumCoverPinnedAlpha(progress()) },
            ) {
                AlbumTagFilters(album.tags, albumState.selectedTags,
                    onToggle = { onEvent(StartAlbumStore.Intent.ToggleTag(it)) }, onClear = onClear)
            }
            AlbumCoverToolbar(album?.let(::albumCoverHeadline) ?: "Фотоальбом", progress, album != null,
                goBack = { onEvent(StartAlbumStore.Intent.GoBack) },
                onShare = if ((albumState.albumId ?: 0) > 0) { { onEvent(StartAlbumStore.Intent.ShareAlbum) } } else null)
            val scrollbarLayout = AlbumScrollLayout(
                headers = if (album == null) emptyList() else buildList {
                    add(with(density) { captionHeight.toPx() })
                    if (hasTags) add(filtersHeight.toFloat())
                    add(countHeight.toFloat())
                    if (albumState.error != null) add(noticeHeight.toFloat())
                },
                photoCount = photos.itemCount, columns = columns.size,
                rowHeight = (columns.firstOrNull() ?: 0).toFloat(), spacing = with(density) { 1.dp.roundToPx().toFloat() },
                beforePadding = with(density) { toolbarHeight.toPx() }, afterPadding = with(density) { bottomPadding.toPx() },
                footers = buildList {
                    if (album != null && fillHeight > 0.dp) add(with(density) { fillHeight.toPx() })
                },
            )
            AlbumScrollbar(gridState, scrollbarLayout, overscroll, with(density) { maxHeight.toPx() },
                topPadding = with(density) { pinnedHeaderHeight.toDp() } + 8.dp, bottomPadding = bottomPadding + 8.dp,
                modifier = Modifier.fillMaxSize(), enabled = photos.itemCount > 0 && !selectionMode && albumState.exportProgress == null,
                canPullAtStart = bounceReady, canPullAtEnd = bounceReady && endReached)
            if (pageError && photos.itemCount > 0) OnBackgroundCard(
                Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = bottomPadding + 12.dp),
            ) {
                Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Не удалось загрузить фото", Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary)
                    SauceButton("Повторить", photos::retry, variant = SauceButtonVariant.Text, fillWidth = false)
                }
            }
            if (selectionMode) AlbumSelectionPanel(selection.size, { onEvent(StartAlbumStore.Intent.ClearSelection) },
                { onEvent(StartAlbumStore.Intent.ShareSelection) }, { onEvent(StartAlbumStore.Intent.DownloadSelection) }, Modifier.align(Alignment.BottomCenter))
        }
    }
    if (selectedIndex in 0 until photos.itemCount) {
        val snapshot = photos.itemSnapshotList
        val viewerImages = remember(snapshot.items, snapshot.placeholdersBefore, snapshot.placeholdersAfter) {
            object : AbstractList<String>() {
                override val size: Int get() = snapshot.size
                override fun get(index: Int): String = snapshot[index]?.url.orEmpty()
            }
        }
        SaucePhotoViewer(images = viewerImages, initialIndex = selectedIndex,
            title = albumState.album?.name ?: "Фотоальбом",
            totalCount = albumState.filteredCount ?: photos.itemCount,
            onShare = { index -> photos.peek(index)?.let { onEvent(StartAlbumStore.Intent.SharePhotos(listOf(it))) } },
            onDownload = { index -> photos.peek(index)?.let { onEvent(StartAlbumStore.Intent.DownloadPhotos(listOf(it))) } },
            transitionSource = sources[selectedIndex],
            prepareReturn = { index ->
                gridState.revealAlbumPhoto(index + headerItems, pinnedHeaderHeight)
                withFrameNanos { }; withFrameNanos { }
                sources[index]
            },
            appendError = photos.loadState.append is LoadState.Error, onRetry = photos::retry,
            onPageChanged = { index ->
                // Prefetch before the viewer reaches the last loaded photo.
                if (index in 0 until photos.itemCount) photos[index]
                if (photos.itemCount > 0) photos[(index + 6).coerceAtMost(photos.itemCount - 1)]
            }, onDismiss = { index ->
                scope.launch {
                    val gridIndex = index + headerItems
                    gridState.revealAlbumPhoto(gridIndex, pinnedHeaderHeight)
                    selectedIndex = -1
                }
            })
    }
}

@Composable
private fun AlbumPhotoNotice(title: String, description: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    SauceErrorMessage(
        modifier = modifier,
        title = title,
        description = description,
        retryLabel = action,
        onClickRetry = onAction,
    )
}
