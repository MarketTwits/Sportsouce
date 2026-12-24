package com.markettwits.sportsouce.club.common.presentation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.markettwits.core_ui.items.image.SauceSubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.memory.MemoryCache
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarBackdrop
import com.markettwits.core_ui.items.components.topbar.rememberSauceTopBarState
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.*

// Leave room for the caption below the subject on wide crops of the club covers.
internal val ClubSport.coverAlignment: Alignment
    get() = when (this) {
        ClubSport.Skiing -> Alignment.TopCenter
        ClubSport.Swimming -> Alignment.BottomCenter
        else -> Alignment.Center
    }

/** Only the photograph feeds the glass. Captions and the scrolling sheet stay outside its source. */
@Composable
internal fun ClubPhoto(
    url: String,
    modifier: Modifier,
    alignment: Alignment = Alignment.Center,
    description: String? = null,
    animateChanges: Boolean = false,
    open: ((PhotoTransitionAnchor) -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val anchor = if (open != null) remember(url) { PhotoTransitionAnchor() } else null
    val glass = rememberSauceTopBarState(floating = true, containerColor = SauceTheme.colors.surface)
    val content: @Composable () -> Unit = {
        CompositionLocalProvider(LocalSauceTopBar provides glass) {
            Box(Modifier.fillMaxSize().clip(SauceShapes.card).background(SauceTheme.colors.surfaceSubtle)) {
                SauceTopBarBackdrop(Modifier.matchParentSize()) {
                    if (animateChanges) {
                        ChangingClubCover(url, alignment)
                        return@SauceTopBarBackdrop
                    }
                    val request = imageRequestCrossfade(url, fade = LocalSauceEffects.current != SauceEffects.Minimal)
                    val cover = remember { LastCover() }
                    val model = remember(request) {
                        val key = cover.key
                        if (open == null && key != null) request.newBuilder().placeholderMemoryCacheKey(key).build() else request
                    }
                    SauceSubcomposeAsyncImage(
                        model = model,
                        contentDescription = null,
                        alignment = alignment,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(
                            anchor?.modifier(SauceShapes.card, alignment = alignment) ?: Modifier,
                        ),
                        onSuccess = {
                            cover.key = it.result.memoryCacheKey
                            anchor?.updatePainter(it.painter)
                        },
                        onError = { anchor?.updatePainter(null) },
                        success = { SubcomposeAsyncImageContent() },
                        error = { ClubPhotoFallback() },
                    )
                }
                overlay()
            }
        }
    }
    if (open != null && anchor != null) {
        SauceClickTarget(
            onClick = { open(anchor) },
            modifier = modifier.semantics { if (!description.isNullOrBlank()) contentDescription = description },
            shape = SauceShapes.card,
            onClickLabel = "Открыть фото",
        ) { content() }
    } else {
        Box(modifier) { content() }
    }
}

private class LastCover(var key: MemoryCache.Key? = null)

@Composable
private fun ClubPhotoFallback() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(SauceIcons.Photo, null, tint = SauceTheme.colors.textMuted)
    }
}

internal data class ClubCover(val painter: Painter, val alignment: Alignment)

@Composable
private fun ChangingClubCover(url: String, alignment: Alignment) {
    // Keep the previous crop until the next image is ready, including on memory cache hits.
    var visible by remember { mutableStateOf<ClubCover?>(null) }
    key(url, alignment) {
        SauceSubcomposeAsyncImage(
            model = imageRequestCrossfade(url, fade = false),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            alignment = alignment,
            contentScale = ContentScale.Crop,
            onSuccess = { visible = ClubCover(it.painter, alignment) },
            onError = { visible = null },
            success = {}, // The transition below draws the loaded image.
            error = { ClubPhotoFallback() },
        )
    }
    visible?.let { ClubCoverTransition(it) }
}

@Composable
internal fun ClubCoverTransition(cover: ClubCover) {
    val drawCover: @Composable (ClubCover) -> Unit = {
        Image(it.painter, null, Modifier.fillMaxSize(), alignment = it.alignment, contentScale = ContentScale.Crop)
    }
    if (LocalSauceEffects.current == SauceEffects.Minimal) {
        drawCover(cover)
        return
    }
    AnimatedContent(
        targetState = cover,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val motion = tween<Float>(SauceMotion.progressMillis, easing = SauceMotion.feedbackEasing)
            (fadeIn(motion) + scaleIn(motion, initialScale = 1.035f)) togetherWith
                ExitTransition.KeepUntilTransitionsFinished
        },
        label = "Club sport cover",
    ) { drawCover(it) }
}
