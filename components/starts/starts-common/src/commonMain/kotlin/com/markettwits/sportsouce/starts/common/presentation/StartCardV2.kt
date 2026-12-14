package com.markettwits.sportsouce.starts.common.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.progress.sauceSkeletonLineHeight
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.screens.PosterOrigin
import com.markettwits.core_ui.items.screens.rememberPosterOrigin
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.coroutines.launch

class StartCardPreview internal constructor(
    val start: StartsListItem,
    val isAttached: () -> Boolean,
    val open: () -> Unit,
    val restoreFocus: () -> Unit,
)

val LocalOpenStartCardDetails = staticCompositionLocalOf<((StartCardPreview) -> Unit)?> { null }

@Composable
fun StartCardV2(
    modifier: Modifier = Modifier,
    start: StartsListItem,
    posterList: String? = null,
    onItemClick: (StartsListItem) -> Unit,
) {
    val origin = posterList?.let { rememberPosterOrigin(it, start.id, start.image) }
    val openDetails = LocalOpenStartCardDetails.current
    val menuFocus = remember { FocusRequester() }
    val cardFocus = remember { FocusRequester() }
    val inputMode = LocalInputModeManager.current
    val currentClick by rememberUpdatedState(onItemClick)
    var attached by remember(start.id, posterList, origin) { mutableStateOf(true) }
    DisposableEffect(start.id, posterList, origin) {
        onDispose { attached = false }
    }
    val openStart = {
        if (attached) origin?.open { currentClick(start) } ?: currentClick(start)
    }
    fun showPreview(focus: FocusRequester) {
        if (!attached || openDetails == null) return
        openDetails(StartCardPreview(start, { attached }, openStart) {
            if (attached && inputMode.inputMode == InputMode.Keyboard) focus.requestFocus()
        })
    }
    val onMoreClick = openDetails?.let { { showPreview(menuFocus) } }
    val scope = rememberCoroutineScope()
    val lift = remember(start.id) { Animatable(0f) }
    fun onHold() {
        showPreview(cardFocus)
        scope.launch {
            lift.animateTo(1f, SauceMotion.press())
            lift.animateTo(0f, SauceMotion.feedback())
        }
    }
    val supportsPreview = openDetails != null && posterList != null
    val interactions = remember { MutableInteractionSource() }
    StartCardLayout(
        modifier = modifier.fillMaxWidth().padding(10.dp)
            .graphicsLayer { translationY = -SauceSpacing.extraSmall.toPx() * lift.value }
            .clip(SauceShapes.field)
            .focusRequester(cardFocus)
            .sauceFocusOutline(interactions, SauceShapes.field, SauceTheme.colors.action)
            .combinedClickable(
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClickLabel = if (supportsPreview) "Подробнее о старте" else null,
                onLongClick = if (supportsPreview) ::onHold else null,
                onClick = openStart,
            ),
        poster = { large, menuOnPoster ->
            StartPoster(origin, start.image, start.statusCode.id, large, menuFocus, onMoreClick.takeIf { menuOnPoster })
        },
        title = { large, menuOnPoster ->
            if (large) StartTitle(start.name, Modifier, maxLines = 3)
            else Box(Modifier.fillMaxWidth()) {
                val showMenu = !menuOnPoster && onMoreClick != null
                StartTitle(start.name, Modifier.padding(end = if (showMenu) SauceSizes.touchTarget else SauceSpacing.small))
                if (onMoreClick != null && !menuOnPoster) {
                    StartCardMoreButton(onMoreClick, Modifier.align(Alignment.TopEnd).focusRequester(menuFocus))
                }
            }
        },
        metadata = { StartMetadata(start, showStatus = it) },
        location = { StartLocationAndDistance(start) },
    )
}

@Composable
fun StartCardSkeleton(modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    val hasMenu = LocalOpenStartCardDetails.current != null
    StartCardLayout(
        modifier = modifier.fillMaxWidth().padding(10.dp),
        poster = { large, _ -> SauceSkeleton(startPosterFrame(large), SauceShapes.card) },
        title = { _, menuOnPoster ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                Column(Modifier.weight(1f)) {
                    SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.94f))
                    SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.61f))
                }
                if (!menuOnPoster && hasMenu) Box(Modifier.size(SauceSizes.touchTarget), contentAlignment = Alignment.Center) {
                    SauceSkeleton(Modifier.size(SauceSizes.icon), SauceShapes.button)
                }
            }
        },
        metadata = { large ->
            val line = sauceSkeletonLineHeight(type.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                if (large) SauceSkeleton(Modifier.width(SauceSizes.fieldMinHeight * 2).height((line + 10.dp).coerceAtLeast(SauceSpacing.section)))
                SauceSkeleton(Modifier.width(SauceSizes.touchTarget * 3).height(line + SauceSpacing.small))
            }
        },
        location = {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.82f))
                SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.5f))
            }
        },
    )
}

private fun startPosterFrame(large: Boolean) = if (large) Modifier.size(88.dp) else Modifier.size(130.dp, 170.dp)

@Composable
private fun StartCardLayout(
    modifier: Modifier,
    poster: @Composable (Boolean, Boolean) -> Unit,
    title: @Composable (Boolean, Boolean) -> Unit,
    metadata: @Composable (Boolean) -> Unit,
    location: @Composable () -> Unit,
) {
    val large = LocalDensity.current.fontScale >= 1.3f
    BoxWithConstraints(modifier) {
        val menuOnPoster = large || maxWidth < 340.dp
        if (large) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    poster(true, true)
                    Box(Modifier.weight(1f).padding(start = SauceSpacing.medium)) { title(true, true) }
                }
                metadata(true)
                location()
            }
        } else {
            Row {
                poster(false, menuOnPoster)
                Column(
                    Modifier.weight(1f).padding(start = SauceSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                ) {
                    title(false, menuOnPoster)
                    metadata(false)
                    location()
                }
            }
        }
    }
}

@Composable
private fun StartTitle(name: String, modifier: Modifier, maxLines: Int = 2) {
    Text(
        text = name,
        modifier = modifier,
        style = MaterialTheme.typography.titleSmall,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        color = SauceTheme.colors.textPrimary,
    )
}

@Composable
private fun StartPoster(
    origin: PosterOrigin?,
    image: String,
    statusCode: Int,
    largeText: Boolean,
    menuFocus: FocusRequester,
    onMoreClick: (() -> Unit)?,
) {
    val colors = SauceTheme.colors
    Box(
        modifier = startPosterFrame(largeText)
            .clip(SauceShapes.card)
            .border(1.dp, colors.border, SauceShapes.card),
    ) {
        SauceCoverImage(
            image,
            Modifier.fillMaxSize().then(origin?.anchor?.modifier(SauceShapes.card) ?: Modifier),
            transitionAnchor = origin?.anchor,
            preview = origin?.preview,
        )
        if (!largeText) {
            StartStatusBadge(
                statusCode = statusCode,
                modifier = Modifier.align(Alignment.BottomCenter).padding(SauceSpacing.extraSmall).heightIn(min = 32.dp),
                compact = true,
            )
        }
        if (onMoreClick != null) {
            StartCardMoreButton(onMoreClick, Modifier.align(Alignment.TopEnd).focusRequester(menuFocus), overPoster = true)
        }
    }
}

@Composable
private fun StartCardMoreButton(onClick: () -> Unit, modifier: Modifier, overPoster: Boolean = false) {
    val colors = SauceTheme.colors
    SauceIconButton(onClick = onClick, label = "Подробнее о старте", modifier = modifier) {
        Box(
            modifier = Modifier.size(32.dp)
                .background(if (overPoster) colors.surface else Color.Transparent, SauceShapes.button),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = colors.textSecondary)
        }
    }
}

@Composable
private fun StartMetadata(start: StartsListItem, showStatus: Boolean) {
    if (!showStatus && start.displayDate.isBlank() && !start.hasAlbums && !start.hasResults) return
    val colors = SauceTheme.colors
    val typography = MaterialTheme.typography
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        if (showStatus) {
            StartStatusBadge(start.statusCode.id, Modifier.heightIn(min = SauceSpacing.section), compact = true)
        }
        if (start.displayDate.isNotBlank()) {
            Text(
                text = start.displayDate,
                modifier = Modifier.width(IntrinsicSize.Max)
                    .background(colors.surfaceSubtle, SauceShapes.badge)
                    .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall),
                style = typography.labelMedium,
                color = colors.textSecondary,
            )
        }
        if (start.hasAlbums) {
            Row(
                modifier = Modifier
                    .background(colors.actionSoft, SauceShapes.badge)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = colors.onActionSoft,
                )
                Text(
                    text = "Фото",
                    style = typography.labelSmall,
                    color = colors.onActionSoft,
                    maxLines = 1,
                )
            }
        }
        if (start.hasResults) {
            Row(
                modifier = Modifier
                    .background(colors.success.container, SauceShapes.badge)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = colors.success.content,
                )
                Text(
                    text = "Протокол",
                    style = typography.labelSmall,
                    color = colors.success.content,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StartLocationAndDistance(start: StartsListItem) {
    val colors = SauceTheme.colors
    val typography = MaterialTheme.typography
    Column(
        modifier = Modifier.padding(end = SauceSpacing.small),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        if (start.place.isNotBlank()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.textMuted,
                )
                Text(
                    text = start.place,
                    style = typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (start.distance.isNotBlank()) {
            HtmlText(
                text = start.distance,
                style = typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = colors.textSecondary,
                showImages = false,
                showLinks = false,
            )
        }
    }
}
