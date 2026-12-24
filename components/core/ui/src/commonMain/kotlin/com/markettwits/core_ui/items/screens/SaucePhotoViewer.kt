package com.markettwits.core_ui.items.screens

import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.image.imageRequestCrossfade

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.unit.*
import com.markettwits.core_ui.items.image.SauceSubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.image.AlbumImage
import com.markettwits.core_ui.items.image.AlbumImageSize
import com.markettwits.core_ui.items.image.albumImageUrl
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.SauceGlassIconButton
import com.markettwits.core_ui.items.components.topbar.rememberSauceTopBarState
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.components.topbar.sauceGlassCluster
import com.markettwits.core_ui.items.theme.*
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.engawapg.lib.zoomable.*
import kotlin.math.abs

/** A read-only photo gallery. The caller owns paging and restores the grid to the returned index. */
@Composable
fun SaucePhotoViewer(
    images: List<String>,
    initialIndex: Int,
    title: String,
    totalCount: Int = images.size,
    appendError: Boolean = false,
    onRetry: () -> Unit = {},
    onPageChanged: (Int) -> Unit = {},
    transitionSource: PhotoTransitionSource? = null,
    prepareReturn: suspend (Int) -> PhotoTransitionSource? = { null },
    onShare: ((Int) -> Unit)? = null,
    onDownload: ((Int) -> Unit)? = null,
    onDismiss: (Int) -> Unit,
) = PhotoViewer(
    images, initialIndex, title, totalCount, appendError, onRetry, onPageChanged, onDismiss,
    transitionSource, prepareReturn, onShare, onDownload,
)

@Composable
internal fun PhotoViewer(
    images: List<String>,
    initialIndex: Int,
    title: String?,
    totalCount: Int,
    appendError: Boolean,
    onRetry: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onDismiss: (Int) -> Unit,
    transitionSource: PhotoTransitionSource?,
    prepareReturn: suspend (Int) -> PhotoTransitionSource?,
    onShare: ((Int) -> Unit)? = null,
    onDownload: ((Int) -> Unit)? = null,
    painter: Painter? = null,
) {
    if (images.isEmpty()) return
    var closeRequest by remember { mutableIntStateOf(0) }
    var gestureProgress by remember { mutableFloatStateOf(0f) }
    var gestureDirection by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    var resetGesture by remember { mutableStateOf<Job?>(null) }
    val backdrop = photoViewerBackdropState()
    val palette = if (SauceTheme.colors == DeepBlackSauceColors) DeepBlackSauceColors else DarkSauceColors
    SauceTheme(colors = palette, darkTheme = true) {
        PhotoViewerOverlay(
            onDismissRequest = {
                resetGesture?.cancel()
                closeRequest++
            },
            onBackProgress = { progress, direction ->
                resetGesture?.cancel()
                gestureProgress = progress.coerceIn(0f, 1f)
                gestureDirection = direction
            },
            onBackCancelled = {
                resetGesture?.cancel()
                resetGesture = scope.launch {
                    Animatable(gestureProgress).animateTo(0f, tween(SauceMotion.backGestureSettleMillis, easing = SauceMotion.feedbackEasing)) {
                        gestureProgress = value
                    }
                }
            },
        ) { awaitHostFrame ->
            PhotoViewerContent(images, initialIndex, title, totalCount, appendError, onRetry,
                onPageChanged = onPageChanged, onDismiss = onDismiss, transitionSource = transitionSource,
                prepareReturn = prepareReturn, closeRequest = closeRequest, backdrop = backdrop, onShare = onShare, onDownload = onDownload,
                painter = painter, gestureProgress = gestureProgress, gestureDirection = gestureDirection, awaitHostFrame = awaitHostFrame)
        }
    }
}

@Composable
internal fun PhotoViewerContent(
    images: List<String>,
    initialIndex: Int,
    title: String?,
    totalCount: Int,
    appendError: Boolean,
    onRetry: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onDismiss: (Int) -> Unit,
    transitionSource: PhotoTransitionSource? = null,
    prepareReturn: suspend (Int) -> PhotoTransitionSource? = { null },
    closeRequest: Int = 0,
    backdrop: HazeState? = null,
    onShare: ((Int) -> Unit)? = null,
    onDownload: ((Int) -> Unit)? = null,
    painter: Painter? = null,
    gestureProgress: Float = 0f,
    gestureDirection: Float = 0f,
    awaitHostFrame: suspend () -> Unit = ::awaitPhotoViewerFrames,
) {
    val colors = SauceTheme.colors
    val scope = rememberCoroutineScope()
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var previewPainter by remember { mutableStateOf<Pair<Int, Painter>?>(null) }
    var navigationJob by remember { mutableStateOf<Job?>(null) }
    val pager = rememberPagerState(initialPage = initialIndex.coerceIn(images.indices), pageCount = { images.size })
    val displayedIndex = (previewIndex ?: pager.currentPage).coerceIn(images.indices)
    val actionsEnabled = previewIndex == null && !pager.isScrollInProgress && !images.getOrNull(pager.settledPage).isNullOrBlank()
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var closing by remember { mutableStateOf(false) }
    var activeZoom by remember { mutableStateOf<ZoomState?>(null) }
    val zoomed by remember { derivedStateOf { (activeZoom?.scale ?: 1f) > 1.01f } }
    val entry = remember { Animatable(0f) }
    val returnOpacity = remember { Animatable(1f) }
    val openingSource = remember { transitionSource }
    var returnSource by remember { mutableStateOf<PhotoTransitionSource?>(null) }
    var returnPrepared by remember { mutableStateOf(false) }
    var currentPainter by remember { mutableStateOf(transitionSource?.painter?.let { initialIndex to it }) }
    var windowOrigin by remember { mutableStateOf(Offset.Zero) }
    var sharedEndOffset by remember { mutableStateOf(Offset.Zero) }
    var sharedEndScale by remember { mutableFloatStateOf(1f) }
    val prepare by rememberUpdatedState(prepareReturn)
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val springBack = remember { Animatable(0f) }
    val density = LocalDensity.current
    val threshold = with(density) { 140.dp.toPx() }
    val gestureOffsetX = with(density) { SauceMotion.backGestureTravel.toPx() } * gestureProgress * gestureDirection
    val dragProgress = (abs(dragOffset) / (threshold * 2)).coerceIn(0f, 1f)
    val photoScale = (1f - dragProgress * .12f) * (1f - gestureProgress * SauceMotion.backGestureScaleReduction)
    val controlsAtRest = controlsVisible && entry.value == 1f && !closing &&
        gestureProgress == 0f && abs(dragOffset) < threshold / 4
    val dismiss by rememberUpdatedState(onDismiss)
    val pageChanged by rememberUpdatedState(onPageChanged)
    val close: () -> Unit = {
        if (!closing) {
            val closingIndex = displayedIndex
            closing = true
            navigationJob?.cancel()
            scope.launch {
                if (pager.isScrollInProgress || pager.currentPage != closingIndex) pager.scrollToPage(closingIndex)
                previewIndex = null
                val source = prepare(closingIndex)
                if (source != null) {
                    activeZoom?.reset()
                    returnSource = source.copy(painter = previewPainter?.takeIf { it.first == closingIndex }?.second
                        ?: currentPainter?.takeIf { it.first == closingIndex }?.second ?: source.painter)
                    sharedEndOffset = Offset(gestureOffsetX, dragOffset)
                    sharedEndScale = photoScale
                }
                returnPrepared = true
                entry.animateTo(0f, tween(if (source != null) 280 else 160))
                if (source != null) {
                    // Keep the parked transition image until the host has redrawn the thumbnail.
                    source.setDrawingInViewer?.let { setDrawingInViewer ->
                        setDrawingInViewer(false)
                        awaitHostFrame()
                    }
                    if (returnSource?.painter !== source.painter) {
                        returnOpacity.animateTo(0f, tween(80, easing = SauceMotion.feedbackEasing))
                    }
                }
                dismiss(closingIndex)
            }
        }
    }
    val sharedSource = when {
        returnSource != null -> returnSource
        entry.value < 1f && !returnPrepared -> openingSource
        else -> null
    }
    LaunchedEffect(Unit) { entry.animateTo(1f, tween(if (openingSource != null) 280 else 180)) }
    LaunchedEffect(closeRequest) { if (closeRequest > 0) close() }
    val haptic = LocalHapticFeedback.current
    var previousIndex by remember { mutableIntStateOf(displayedIndex) }
    LaunchedEffect(displayedIndex) {
        dragOffset = 0f
        pageChanged(displayedIndex)
        if (previousIndex != displayedIndex) {
            previousIndex = displayedIndex
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    // Restore bars while the overlay still covers the album, before revealing its toolbar.
    PhotoViewerSystemBars(controlsVisible || closing)
    Box(Modifier.fillMaxSize().onGloballyPositioned { windowOrigin = it.positionInWindow() }) {
        PhotoViewerBackdropLayer(backdrop, entry.value * (1f - dragProgress) * (1f - gestureProgress * .55f), Modifier.matchParentSize())
        // The album behind the viewer and the image inside it are different glass sources.
        val controls = remember { MutableTransitionState(false) }
        SideEffect { controls.targetState = controlsAtRest }
        val glass = rememberSauceTopBarState(floating = true)
        val capture = (controls.currentState || controls.targetState) &&
            !LocalGlassAccessibilitySettings.current.reduceTransparency
        Box(Modifier.fillMaxSize().then(if (capture) glass.sourceModifier() else Modifier)) {
            HorizontalPager(state = pager, key = { it }, userScrollEnabled = !zoomed && previewIndex == null && !closing && gestureProgress == 0f && entry.value == 1f,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    alpha = if (previewIndex != null || sharedSource != null) 0f else entry.value
                    translationX = gestureOffsetX
                    translationY = dragOffset
                    scaleX = (0.96f + entry.value * .04f) * photoScale
                    scaleY = scaleX
                }.draggable(rememberDraggableState { delta -> dragOffset += delta }, Orientation.Vertical,
                    enabled = !zoomed && previewIndex == null && !pager.isScrollInProgress && !closing && gestureProgress == 0f && entry.value == 1f,
                    onDragStopped = { velocity ->
                        if (abs(dragOffset) > threshold || (abs(velocity) > 1600f && abs(dragOffset) > threshold / 5)) close()
                        else {
                            springBack.snapTo(dragOffset)
                            springBack.animateTo(0f, spring()) { dragOffset = value }
                        }
                    })) { index ->
                val zoom = rememberZoomState(maxScale = if (title == null) 25f else 8f)
                SideEffect { if (index == pager.currentPage) activeZoom = zoom }
                LaunchedEffect(pager.currentPage) { if (index != pager.currentPage) zoom.reset() }
                ViewerImage(images[index], zoom, index == pager.settledPage,
                    previewPainter?.takeIf { it.first == index }?.second ?: openingSource?.painter?.takeIf { index == initialIndex },
                    { controlsVisible = !controlsVisible }, album = title != null, painter = painter) { loaded ->
                    if (index == pager.currentPage) currentPainter = index to loaded
                }
            }
            previewIndex?.takeIf { it in images.indices }?.let { index ->
                AlbumImage(images[index], AlbumImageSize.Grid, Modifier.fillMaxSize().semantics {
                    contentDescription = "Предпросмотр фотографии"
                    stateDescription = "Фото ${index + 1}"
                }, contentScale = ContentScale.Fit, loading = {}, error = { _, _ -> },
                    onPainter = { previewPainter = index to it })
            }
        }
        sharedSource?.let { source ->
            DisposableEffect(source.setDrawingInViewer) {
                source.setDrawingInViewer?.invoke(true)
                onDispose { source.setDrawingInViewer?.invoke(false) }
            }
            PhotoSharedTransition(source, entry.value, windowOrigin,
                Modifier.fillMaxSize().graphicsLayer { alpha = returnOpacity.value }, sharedEndOffset, sharedEndScale)
        }
        CompositionLocalProvider(LocalSauceTopBar provides glass) {
            AnimatedVisibility(visibleState = controls, enter = fadeIn(SauceMotion.feedback()),
                exit = fadeOut(SauceMotion.exit()), modifier = Modifier.align(Alignment.TopCenter)) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(colors.background.copy(alpha = .55f), colors.background.copy(alpha = 0f))))
                        .statusBarsPadding().padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SauceGlassIconButton(close, contentDescription = "Закрыть фото", shadowElevation = 0.dp) {
                        Icon(SauceIcons.Back, null)
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (!zoomed && (title != null || totalCount > 1)) {
                            val actions = (if (onDownload != null) 1 else 0) + (if (onShare != null) 1 else 0)
                            Text("${displayedIndex + 1} / $totalCount",
                                modifier = Modifier
                                    // Center on the photo, clamping between the buttons at large font scales.
                                    .layout { measurable, constraints ->
                                        val counter = measurable.measure(constraints)
                                        val space = constraints.maxWidth - counter.width
                                        val bias = (actions - 1) * SauceSizes.touchTarget.roundToPx()
                                        layout(constraints.maxWidth, counter.height) {
                                            counter.placeRelative(((space + bias) / 2).coerceIn(0, space), 0)
                                        }
                                    }
                                    .sauceLiquidGlassSurface(shadowElevation = 0.dp)
                                    .padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
                                style = MaterialTheme.typography.labelLarge, color = colors.textPrimary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(Modifier.sauceGlassCluster(SauceSpacing.small)) {
                        if (zoomed) SauceGlassIconButton(
                            onClick = { scope.launch { activeZoom?.reset() } },
                            contentDescription = "Сбросить масштаб", shadowElevation = 0.dp,
                        ) { Icon(SauceIcons.ZoomOut, null) }
                        if (onDownload != null) SauceGlassIconButton(
                            onClick = { onDownload(pager.settledPage) }, enabled = actionsEnabled,
                            contentDescription = "Скачать оригинал", shadowElevation = 0.dp,
                        ) { Icon(SauceIcons.Download, null) }
                        if (onShare != null) SauceGlassIconButton(
                            onClick = { onShare(pager.settledPage) }, enabled = actionsEnabled,
                            contentDescription = "Поделиться оригиналом", shadowElevation = 0.dp,
                        ) { Icon(SauceIcons.Share, null) }
                    }
                }
            }
            AnimatedVisibility(visible = title != null && controlsAtRest && !zoomed,
                enter = fadeIn(SauceMotion.feedback()), exit = fadeOut(SauceMotion.exit()),
                modifier = Modifier.align(Alignment.BottomCenter)) {
                Column(
                    Modifier.navigationBarsPadding().padding(SauceSpacing.medium)
                        .widthIn(max = 600.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                ) {
                    if (appendError && pager.currentPage >= images.lastIndex - 5)
                        SauceButton("Повторить загрузку", onRetry, variant = SauceButtonVariant.Soft, fillWidth = false)
                    PhotoFilmstrip(images, displayedIndex,
                        position = { previewIndex?.toFloat() ?: (pager.currentPage + pager.currentPageOffsetFraction) },
                        onPreview = { index ->
                            if (!closing) {
                                navigationJob?.cancel()
                                previewIndex = index
                            }
                        }, onSelect = { index ->
                            if (!closing) {
                                navigationJob?.cancel()
                                previewIndex = index
                                navigationJob = scope.launch {
                                    activeZoom?.reset()
                                    pager.scrollToPage(index)
                                    // Keep the cached preview until the destination page has painted.
                                    withFrameNanos { }; withFrameNanos { }
                                    previewIndex = null
                                }
                            }
                        })
                }
            }
        }
    }
}

@Composable
private fun ViewerImage(
    url: String,
    zoom: ZoomState,
    active: Boolean,
    initialPainter: Painter?,
    onToggleControls: () -> Unit,
    album: Boolean,
    painter: Painter?,
    onPainter: (Painter) -> Unit,
) {
    var opened by remember(url) { mutableStateOf(active) }
    LaunchedEffect(active) { if (active) opened = true }
    val scope = rememberCoroutineScope()
    val imageModifier = Modifier.fillMaxSize().zoomable(zoom,
        scrollGesturePropagation = ScrollGesturePropagation.NotZoomed, onTap = { onToggleControls() })
        .semantics {
            contentDescription = "Просмотр фотографии"
            stateDescription = "Масштаб ${(zoom.scale * 100).toInt()}%"
            onClick(label = "Показать или скрыть панели") { onToggleControls(); true }
            customActions = listOf(CustomAccessibilityAction("Увеличить или уменьшить") {
                scope.launch { zoom.toggleScale(2.5f, Offset.Zero) }; true
            })
        }
    val onImageLoaded: (Painter) -> Unit = {
        onPainter(it)
        zoom.setContentSize(it.intrinsicSize)
    }
    val progressive = remember(url) { albumImageUrl(url, AlbumImageSize.Full) != url }
    if (!album && (!progressive || painter != null)) {
        if (painter != null) {
            SideEffect { onImageLoaded(painter) }
            Image(painter, null, imageModifier, contentScale = ContentScale.Fit)
        } else {
            SauceSubcomposeAsyncImage(model = if (initialPainter == null) imageRequestCrossfade(url) else url,
                contentDescription = null, modifier = imageModifier,
                contentScale = ContentScale.Fit, filterQuality = FilterQuality.High,
                loading = {
                    if (initialPainter != null) {
                        SideEffect { onImageLoaded(initialPainter) }
                        Image(initialPainter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    } else ViewerImageLoading()
                },
                success = {
                    val loaded = it.painter
                    SideEffect { onImageLoaded(loaded) }
                    SubcomposeAsyncImageContent()
                },
                error = {
                    if (initialPainter != null) Image(initialPainter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    ViewerImageError(initialPainter != null, this.painter::restart)
                })
        }
        return
    }
    if (url.isBlank()) {
        Box(imageModifier, contentAlignment = Alignment.Center) {
            if (initialPainter != null) {
                SideEffect { onImageLoaded(initialPainter) }
                Image(initialPainter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                Text("Фото недоступно", style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
            }
        }
        return
    }
    val zoomed by remember(zoom) { derivedStateOf { zoom.scale > 1f } }
    AlbumImage(url, if (active || opened) AlbumImageSize.Full else AlbumImageSize.Grid,
        contentScale = ContentScale.Fit, initialPainter = initialPainter, loadOriginal = active && zoomed,
        modifier = imageModifier,
        loading = { ViewerImageLoading() },
        error = { hasPreview, retry -> ViewerImageError(hasPreview, retry) },
        onPainter = onImageLoaded)
}

@Composable
private fun ViewerImageLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        SauceSkeleton(Modifier.fillMaxWidth(.65f).aspectRatio(1f))
    }
}

@Composable
private fun ViewerImageError(hasPreview: Boolean, retry: () -> Unit) {
    val colors = SauceTheme.colors
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp).clip(SauceShapes.card).background(colors.background.copy(alpha = .88f)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (hasPreview) "Не удалось загрузить фото в высоком качестве" else "Не удалось загрузить фото",
                style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            SauceButton("Повторить", retry, variant = SauceButtonVariant.Outlined, fillWidth = false)
        }
    }
}

@Composable
internal expect fun PhotoViewerSystemBars(controlsVisible: Boolean)

@Composable
internal expect fun PhotoViewerOverlay(
    onDismissRequest: () -> Unit,
    onBackProgress: (progress: Float, direction: Float) -> Unit,
    onBackCancelled: () -> Unit,
    content: @Composable (awaitHostFrame: suspend () -> Unit) -> Unit,
)

internal suspend fun awaitPhotoViewerFrames() {
    // Frame callbacks run before drawing. Cross the first frame before removing the overlay.
    withFrameNanos { }
    withFrameNanos { }
}

internal object PhotoViewerPositionProvider : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) = IntOffset.Zero
}
