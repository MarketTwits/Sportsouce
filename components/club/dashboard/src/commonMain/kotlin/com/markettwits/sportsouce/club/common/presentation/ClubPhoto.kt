package com.markettwits.sportsouce.club.common.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.memory.MemoryCache
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarBackdrop
import com.markettwits.core_ui.items.components.topbar.rememberSauceTopBarState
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
    open: ((PhotoTransitionAnchor) -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val anchor = if (open != null) remember(url) { PhotoTransitionAnchor() } else null
    val glass = rememberSauceTopBarState(floating = true, containerColor = SauceTheme.colors.surface)
    val content: @Composable () -> Unit = {
        CompositionLocalProvider(LocalSauceTopBar provides glass) {
            Box(Modifier.fillMaxSize().clip(SauceShapes.card).background(SauceTheme.colors.surfaceSubtle)) {
                SauceTopBarBackdrop(Modifier.matchParentSize()) {
                    val request = imageRequestCrossfade(url, fade = LocalSauceEffects.current != SauceEffects.Minimal)
                    // Reuse the current cover during a tab switch without retaining its bitmap.
                    val cover = remember { LastCover() }
                    val model = remember(request) {
                        val key = cover.key
                        if (open == null && key != null) request.newBuilder().placeholderMemoryCacheKey(key).build() else request
                    }
                    SubcomposeAsyncImage(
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
                        error = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Image, null, tint = SauceTheme.colors.textMuted)
                            }
                        },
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
