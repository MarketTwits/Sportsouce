package com.markettwits.sportsouce.starts.common.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.progress.sauceSkeletonLineHeight
import com.markettwits.core_ui.items.components.status.sauceStatusBadgeWidth
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.screens.PosterOrigin
import com.markettwits.core_ui.items.screens.rememberPosterOrigin
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.coroutines.launch

val StartCardPadding = 10.dp

class StartCardPreview internal constructor(
    val start: StartsListItem,
    val isAttached: () -> Boolean,
    val open: () -> Unit,
    val poster: Painter?,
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
        val poster = origin?.anchor?.snapshot()?.painter ?: origin?.preview
        openDetails(StartCardPreview(start, { attached }, openStart, poster) {
            if (attached && inputMode.inputMode == InputMode.Keyboard) focus.requestFocus()
        })
    }
    val onMoreClick = openDetails?.let { { showPreview(menuFocus) } }
    val scope = rememberCoroutineScope()
    val liftEnabled = LocalSauceEffects.current != SauceEffects.Minimal
    val lift = remember(start.id) { Animatable(0f) }
    fun onHold() {
        showPreview(cardFocus)
        if (!liftEnabled) return
        scope.launch {
            lift.animateTo(1f, SauceMotion.press())
            lift.animateTo(0f, SauceMotion.feedback())
        }
    }
    val supportsPreview = openDetails != null && posterList != null
    val interactions = remember { MutableInteractionSource() }
    val tint = rememberPosterTint(start.image)
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .98f else 1f,
        if (pressed) SauceMotion.press() else SauceMotion.feedback(), label = "Start card press")
    var shortTitle by remember(start.name) { mutableStateOf(false) }
    StartCardLayout(
        modifier = modifier.fillMaxWidth().padding(StartCardPadding)
            .graphicsLayer {
                translationY = -SauceSpacing.extraSmall.toPx() * lift.value
                scaleX = scale
                scaleY = scale
            }
            .clip(SauceShapes.field)
            .posterGlow(tint)
            .focusRequester(cardFocus)
            .sauceFocusOutline(interactions, SauceShapes.field, SauceTheme.colors.action)
            .testTag("start_card_${start.id}")
            .combinedClickable(
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClickLabel = if (supportsPreview) "Подробнее о старте" else null,
                onLongClick = if (supportsPreview) ::onHold else null,
                onClick = openStart,
            ),
        statusLabel = startStatusCompactMessage(start.statusCode.id),
        poster = { frame, statusByDate, menuOnPoster ->
            StartPoster(
                frame, origin, start.image, start.statusCode.id, statusByDate, menuFocus,
                onMoreClick = onMoreClick.takeIf { menuOnPoster },
                onColor = tint?.let { state -> { state.value = it } },
            )
        },
        title = { large, menuOnPoster ->
            val end = if (!menuOnPoster && onMoreClick != null) SauceSizes.touchTarget else SauceSpacing.small
            Text(
                text = start.name.trim(),
                modifier = Modifier.padding(end = end),
                style = MaterialTheme.typography.titleSmall,
                maxLines = if (large) 3 else 2,
                overflow = TextOverflow.Ellipsis,
                color = SauceTheme.colors.textPrimary,
                onTextLayout = { shortTitle = it.lineCount == 1 },
            )
        },
        menu = {
            if (onMoreClick != null) StartCardMoreButton(onMoreClick, Modifier.focusRequester(menuFocus))
        },
        metadata = { statusByDate, menuOnPoster ->
            // Only a short title puts the date beside the menu's 48 dp touch target.
            val besideMenu = shortTitle && !menuOnPoster && onMoreClick != null
            StartMetadata(start, showStatus = statusByDate,
                modifier = if (besideMenu) Modifier.padding(end = SauceSizes.touchTarget) else Modifier)
        },
        location = { StartLocationAndDistance(start) },
    )
}

@Composable
fun StartCardSkeleton(modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    val hasMenu = LocalOpenStartCardDetails.current != null
    StartCardLayout(
        modifier = modifier.fillMaxWidth().padding(StartCardPadding),
        statusLabel = startStatusCompactMessage(3),
        poster = { frame, _, _ -> SauceSkeleton(frame, SauceShapes.card) },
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
        metadata = { statusByDate, _ ->
            val line = sauceSkeletonLineHeight(type.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                if (statusByDate) SauceSkeleton(Modifier.width(SauceSizes.fieldMinHeight * 2).height((line + 10.dp).coerceAtLeast(SauceSpacing.section)))
                SauceSkeleton(Modifier.width(SauceSizes.touchTarget * 3).height(line + SauceSpacing.small))
            }
        },
        location = {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                for (width in listOf(.82f, .5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        SauceSkeleton(Modifier.size(14.dp), SauceShapes.button)
                        SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(width))
                    }
                }
            }
        },
    )
}

// Posters keep their portrait proportions when Dynamic Type changes the text layout.
fun startPosterWidth(contentWidth: Dp, maximum: Dp): Dp = minOf(contentWidth * (130f / 370f), maximum)

fun Modifier.startPosterFrame(width: Dp): Modifier = size(width, width * (170f / 130f))

@Composable
private fun StartCardLayout(
    modifier: Modifier,
    statusLabel: String,
    poster: @Composable (Modifier, Boolean, Boolean) -> Unit,
    title: @Composable (Boolean, Boolean) -> Unit,
    menu: @Composable () -> Unit = {},
    metadata: @Composable (Boolean, Boolean) -> Unit,
    location: @Composable () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier) {
        val posterWidth = startPosterWidth(maxWidth, 144.dp)
        val frame = Modifier.startPosterFrame(posterWidth)
        val large = fontScale >= 1.3f
        // Use the rendered badge width. Dynamic Type does not scale its padding or dot.
        val statusByDate = large || posterWidth < sauceStatusBadgeWidth(statusLabel) + SauceSpacing.extraSmall * 2
        val menuOnPoster = large || maxWidth < 340.dp
        val textWidth = maxWidth - posterWidth - SauceSpacing.medium
        if (large && textWidth < 148.dp * fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    poster(frame, true, true)
                    Box(Modifier.weight(1f).padding(start = SauceSpacing.medium)) { title(true, true) }
                }
                metadata(true, true)
                location()
            }
        } else {
            Row {
                poster(frame, statusByDate, menuOnPoster)
                Column(
                    Modifier.weight(1f).padding(start = SauceSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = SauceSpacing.extraSmall),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        ) {
                            title(large, menuOnPoster)
                            metadata(statusByDate, menuOnPoster)
                        }
                        if (!menuOnPoster) Box(Modifier.align(Alignment.TopEnd)) { menu() }
                    }
                    location()
                }
            }
        }
    }
}

@Composable
private fun StartPoster(
    frame: Modifier,
    origin: PosterOrigin?,
    image: String,
    statusCode: Int,
    statusByDate: Boolean,
    menuFocus: FocusRequester,
    onMoreClick: (() -> Unit)?,
    onColor: ((Color) -> Unit)?,
) {
    val colors = SauceTheme.colors
    Box(
        modifier = frame
            .clip(SauceShapes.card)
            .border(1.dp, colors.border, SauceShapes.card),
    ) {
        SauceCoverImage(
            image,
            Modifier.fillMaxSize().then(origin?.anchor?.modifier(SauceShapes.card) ?: Modifier),
            transitionAnchor = origin?.anchor,
            thumbnail = true,
            preview = origin?.preview,
            onCoverColor = onColor,
        )
        if (!statusByDate) {
            CardStatus(
                statusCode = statusCode,
                modifier = Modifier.align(Alignment.BottomCenter).padding(SauceSpacing.extraSmall),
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
            Icon(SauceIcons.More, contentDescription = null, tint = colors.textSecondary)
        }
    }
}

@Composable
private fun StartMetadata(start: StartsListItem, showStatus: Boolean, modifier: Modifier) {
    if (!showStatus && start.displayDate.isBlank() && !start.hasAlbums && !start.hasResults) return
    val colors = SauceTheme.colors
    val typography = MaterialTheme.typography
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        if (showStatus) {
            CardStatus(start.statusCode.id, compact = true, minHeight = SauceSpacing.section)
        }
        StartDateBadge(start.displayDate)
        if (start.hasAlbums) {
            Row(
                modifier = Modifier
                    .background(colors.actionSoft, SauceShapes.badge)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = SauceIcons.LibraryPhoto,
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
                    imageVector = SauceIcons.Trophy,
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
fun StartDateBadge(date: String, maxLines: Int = Int.MAX_VALUE) {
    if (date.isBlank()) return
    Text(
        text = date,
        modifier = Modifier.width(IntrinsicSize.Max)
            .background(SauceTheme.colors.surfaceSubtle, SauceShapes.badge)
            .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall),
        style = MaterialTheme.typography.labelMedium,
        color = SauceTheme.colors.textSecondary,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun StartLocationAndDistance(start: StartsListItem) {
    Column(
        modifier = Modifier.padding(end = SauceSpacing.small),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        StartLocationRow(start.place)
        StartDistanceRow(start.distance)
    }
}

@Composable
fun StartLocationRow(place: String) {
    if (place.isNotBlank()) StartDetailRow(SauceIcons.Location) {
        Text(
            text = place,
            style = MaterialTheme.typography.bodySmall,
            color = SauceTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StartDistanceRow(distance: String, modifier: Modifier = Modifier) {
    if (distance.isNotBlank()) StartDetailRow(SauceIcons.Navigation, modifier) {
        StartDistanceText(distance, SauceTheme.colors.textSecondary, maxLines = 2, showLinks = false)
    }
}

@Composable
internal fun StartDistanceText(distance: String, color: Color, maxLines: Int, showLinks: Boolean) {
    val value = remember(distance) { distance.trim() }
    val style = MaterialTheme.typography.bodySmall
    // Keep entities, escaped values, whitespace normalization and rich markup in the HTML renderer.
    val plain = remember(value) {
        "  " !in value && value.all { it.isLetterOrDigit() || it in " .,/+-–—():" }
    }
    if (plain) {
        Text(value, Modifier.fillMaxWidth(), color, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    } else {
        HtmlText(
            modifier = Modifier.fillMaxWidth(),
            text = value,
            style = style,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            color = color,
            showImages = false,
            showLinks = showLinks,
        )
    }
}

@Composable
private fun StartDetailRow(icon: ImageVector, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val lineHeight = with(LocalDensity.current) { MaterialTheme.typography.bodySmall.lineHeight.toDp() }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        Box(Modifier.height(lineHeight), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(14.dp), tint = SauceTheme.colors.textMuted)
        }
        Box(Modifier.weight(1f)) { content() }
    }
}
