package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.topbar.SauceGlassIconButton
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.image.dominantImageColor
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.*
import kotlin.math.roundToInt

internal val ProfileAvatarSize = SauceSizes.touchTarget * 2
internal val ProfileCollapseDistance = SauceSizes.touchTarget + SauceSpacing.large

// Both captions follow the same gesture, including a reversal halfway through a drag.
internal fun compactNameAlpha(progress: Float): Float =
    ((progress - .5f) * 4f).coerceIn(0f, 1f)

private fun avatarTravel(progress: Float): Float {
    // Leave space for the first letter before the compact caption starts to appear.
    val t = (progress * 2f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
internal fun ProfileInfoTopBar(
    imageUrl: String,
    userName: String,
    unreadNotifications: Int,
    collapse: () -> Float,
    onClickNotifications: () -> Unit,
    onClickSettings: () -> Unit,
    onClickEditProfile: () -> Unit,
    onClickImage: () -> Unit,
    onAvatarColor: (Color) -> Unit,
    pull: ProfilePhotoPull,
) {
    val colors = SauceTheme.colors
    val insets = WindowInsets.statusBars
    val showPill by remember(collapse) { derivedStateOf { compactNameAlpha(collapse()) > 0f } }
    val compact by remember(collapse) { derivedStateOf { compactNameAlpha(collapse()) >= .5f } }
    Box(Modifier.fillMaxWidth().drawWithCache {
        val fade = Brush.verticalGradient(
            0f to colors.background, .65f to colors.background, .84f to colors.background.copy(alpha = .82f),
            1f to colors.background.copy(alpha = 0f),
            endY = insets.getTop(this) + (SauceSizes.touchTarget + SauceSpacing.section).toPx(),
        )
        onDrawBehind { drawRect(fade, alpha = collapse()) }
    }.statusBarsPadding()) {
        AdaptivePane(fillHeight = false) {
            BoxWithConstraints(
                Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large).padding(top = SauceSpacing.medium),
                contentAlignment = Alignment.TopCenter,
            ) {
                val nameStyle = MaterialTheme.typography.titleSmall
                val nameWidth = rememberTextMeasurer().measure(userName, style = nameStyle, maxLines = 1).size.width
                val maxPillWidth = maxWidth - (SauceSizes.touchTarget + SauceSpacing.small) * 2
                val textStart = SauceSizes.touchTarget + SauceSpacing.small
                val pillWidth = (with(LocalDensity.current) { nameWidth.toDp() } + textStart + SauceSpacing.large)
                    .coerceAtMost(maxPillWidth).coerceAtLeast(SauceSizes.touchTarget)
                SauceGlassIconButton(
                    onClick = onClickNotifications,
                    modifier = Modifier.align(Alignment.TopStart).semantics {
                        if (unreadNotifications > 0) stateDescription = "Непрочитанных: $unreadNotifications"
                    },
                    contentDescription = "Уведомления",
                    badge = {
                        if (unreadNotifications > 0) Box(
                            Modifier.align(Alignment.TopEnd).padding(SauceSpacing.extraSmall)
                                .size(SauceSpacing.medium).background(colors.action, SauceShapes.button)
                                .border(SauceSpacing.extraSmall / 2, colors.surface, SauceShapes.button)
                        )
                    },
                ) { Icon(Icons.Outlined.Notifications, null) }
                if (showPill) {
                    SauceClickTarget(
                        onClick = onClickEditProfile,
                        enabled = compact,
                        onClickLabel = "Редактировать профиль",
                        shape = SauceShapes.button,
                        modifier = Modifier.width(pillWidth)
                            .semantics { if (!compact) hideFromAccessibility() }
                            .graphicsLayer { alpha = compactNameAlpha(collapse()) }
                            .sauceLiquidGlassSurface(shadowElevation = SauceSpacing.extraSmall),
                    ) {
                        Text(
                            userName, Modifier.padding(start = textStart, end = SauceSpacing.large),
                            color = colors.textPrimary, style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // Move one image between both positions. Its measured bounds also anchor the photo viewer.
                key(imageUrl) {
                    ProfileAvatar(
                        imageUrl, onClickImage, onAvatarColor, pull,
                        Modifier.layout { measurable, constraints ->
                            val fraction = collapse()
                            val remaining = 1f - fraction
                            val size = (SauceSizes.touchTarget + (ProfileAvatarSize - SauceSizes.touchTarget) * remaining * remaining).roundToPx()
                            val avatar = measurable.measure(Constraints.fixed(size, size))
                            val shift = ((pillWidth - SauceSizes.touchTarget).toPx() * avatarTravel(fraction) / 2).roundToInt()
                            layout(constraints.maxWidth, ProfileAvatarSize.roundToPx()) {
                                if (pull.painter == null) avatar.placeRelative((constraints.maxWidth - size) / 2 - shift, 0)
                            }
                        },
                    )
                }
                SauceGlassIconButton(
                    onClick = onClickSettings, modifier = Modifier.align(Alignment.TopEnd),
                    contentDescription = "Настройки",
                ) { Icon(Icons.Outlined.Settings, null) }
            }
        }
    }
}

@Composable
private fun ProfileAvatar(
    imageUrl: String,
    onClick: () -> Unit,
    onAvatarColor: (Color) -> Unit,
    pull: ProfilePhotoPull,
    modifier: Modifier,
) {
    val colors = SauceTheme.colors
    val request = imageRequestCrossfade(imageUrl.takeIf(String::isNotBlank), sampleColors = true)
    // Decode once at cover resolution instead of enlarging the thumbnail on pull.
    val window = LocalWindowInfo.current.containerSize
    val canExpand = with(LocalDensity.current) {
        window.width in 1 until window.height && window.width < ProfileCoverBreakpoint.toPx()
    }
    val model = remember(request, canExpand, window.width) {
        if (canExpand) request.newBuilder().size(window.width.coerceAtMost(1440)).build() else request
    }
    val shape = SauceShapes.button
    Box(modifier) {
        val image: @Composable () -> Unit = {
            SubcomposeAsyncImage(
                model = model, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(shape).background(colors.surfaceSubtle)
                    .then(pull.avatarAnchor.modifier(shape)),
                onSuccess = { pull.updateAvatar(it.painter) },
                onError = { pull.updateAvatar(null) },
                loading = {},
                success = { state ->
                    val density = LocalDensity.current
                    val direction = LocalLayoutDirection.current
                    LaunchedEffect(state.painter, imageUrl) {
                        if (state.result.request.data == imageUrl) {
                            onAvatarColor(state.painter.dominantImageColor(density, direction, sampleHeight = 32))
                        }
                    }
                    SubcomposeAsyncImageContent()
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Person, null, Modifier.fillMaxSize(.55f), tint = colors.textMuted)
                    }
                },
            )
        }
        val ring = Modifier.fillMaxSize().semantics { contentDescription = "Фото профиля" }.clip(shape).background(colors.surface).padding(SauceSpacing.extraSmall)
        if (imageUrl.isBlank()) Box(ring) { image() }
        else SauceClickTarget(onClick, Modifier.fillMaxSize(), shape, onClickLabel = "Открыть фото профиля") {
            Box(ring) { image() }
        }
    }
}
