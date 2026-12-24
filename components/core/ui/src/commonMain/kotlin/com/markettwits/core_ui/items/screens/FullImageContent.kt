package com.markettwits.core_ui.items.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.image.CoverBackdrop
import com.markettwits.core_ui.items.image.ImageViewport
import com.markettwits.core_ui.items.image.LocalImageViewport
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.seasonal.SeasonalPosterSides
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.Shapes

private val DetailViewport = { ImageViewport.Detail }

@Composable
fun FullImageContent(
    modifier: Modifier = Modifier,
    imageUrl: String,
    isPortrait: Boolean = true,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    backdropScrollOffset: () -> Int = { 0 },
    transitionAnchor: PhotoTransitionAnchor? = null,
    posterId: Int? = null,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val posterWidth = (maxWidth * .56f).coerceIn(0.dp, 320.dp)
        val imageModifier = if (isPortrait) Modifier
            .width(posterWidth)
            .aspectRatio(2f / 3f)
            .clip(Shapes.large)
        else Modifier.fillMaxSize().clip(Shapes.large)
        val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val posterTop = statusBarPadding + 52.dp
        val wideInset = 18.dp
        val sideWidth = if (isPortrait) (maxWidth - posterWidth) / 2 else wideInset
        val frameModifier = if (isPortrait) Modifier.fillMaxWidth()
            .height(posterWidth * 1.5f + posterTop + SauceSpacing.small)
        else Modifier.fillMaxSize().height(330.dp)
        CoverBackdrop(imageUrl) { tint, onColor ->
            val ambient = SauceTheme.colors.imageBackdropTintEnabled && LocalSauceEffects.current != SauceEffects.Minimal
            val accent = remember { mutableStateOf(Color.Unspecified) }
            val preview = posterPreview(posterId, imageUrl, transitionAnchor)
            // Share the exact Coil result with the decorative layer, including the list preview.
            val poster = remember { mutableStateOf(preview.takeIf { imageUrl.isNotBlank() }) }
            Box(frameModifier.clip(RectangleShape)) {
                StartPosterBackdrop(
                    modifier = Modifier.matchParentSize(),
                    painter = if (isPortrait) poster.value else null,
                    background = backgroundColor,
                    tint = tint,
                    accent = if (ambient) accent.value else Color.Unspecified,
                    scrollOffset = backdropScrollOffset,
                )
                SeasonalPosterSides(
                    modifier = Modifier.matchParentSize().padding(top = posterTop, bottom = SauceSpacing.small),
                    sideWidth = sideWidth,
                    scrollOffset = backdropScrollOffset,
                )
                Card(
                    modifier = if (isPortrait) Modifier.align(Alignment.TopCenter).padding(top = posterTop)
                        else Modifier.align(Alignment.Center).windowInsetsPadding(WindowInsets.statusBars).padding(wideInset),
                    shape = Shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    val detail = if (posterId != null) DetailViewport else null
                    CompositionLocalProvider(LocalImageViewport provides detail) {
                        SauceCoverImage(
                            url = imageUrl,
                            modifier = imageModifier.then(transitionAnchor?.modifier(Shapes.large) ?: Modifier),
                            transitionAnchor = transitionAnchor,
                            onCoverColor = onColor.takeIf { SauceTheme.colors.imageBackdropTintEnabled },
                            onCoverAccent = if (ambient) { color -> accent.value = color } else null,
                            preview = preview,
                            onCoverPainter = { poster.value = it },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StartPosterBackdrop(
    modifier: Modifier,
    painter: Painter?,
    background: Color,
    tint: State<Color>,
    accent: Color,
    scrollOffset: () -> Int,
) {
    val strength = animateFloatAsState(if (accent.isSpecified) .13f else 0f, SauceMotion.resize(), label = "Poster accent")
    Box(modifier.graphicsLayer {
        alpha = 1f - (scrollOffset() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
    }) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().graphicsLayer {
                    translationY = scrollOffset().coerceAtLeast(0) * .16f
                }.blur(SauceSpacing.extraSmall),
            )
        }
        Box(Modifier.matchParentSize().drawWithCache {
            val color = if (painter == null) tint.value else lerp(background, tint.value, .35f)
            val gradient = if (painter == null) {
                Brush.verticalGradient(0f to color, .42f to color, 1f to background)
            } else {
                Brush.verticalGradient(
                    0f to color.copy(alpha = .68f),
                    .45f to color.copy(alpha = .72f),
                    .77f to background.copy(alpha = .89f),
                    .98f to background,
                )
            }
            val glow = if (accent.isSpecified && size.minDimension > 0f) Brush.radialGradient(
                colors = listOf(accent, accent.copy(alpha = 0f)),
                center = Offset(size.width * .93f, size.height * .18f),
                radius = size.minDimension * .74f,
            ) else null
            onDrawBehind {
                drawRect(gradient)
                if (glow != null) drawRect(glow, alpha = strength.value)
            }
        })
    }
}
