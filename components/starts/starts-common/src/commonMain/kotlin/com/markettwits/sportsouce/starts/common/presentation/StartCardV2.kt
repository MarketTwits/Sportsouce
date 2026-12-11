package com.markettwits.sportsouce.starts.common.presentation

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.image.DefaultImages
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.Shapes
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

val LocalOpenStartCardDetails = staticCompositionLocalOf<((StartsListItem) -> Unit)?> { null }

@Composable
fun StartCardV2(
    modifier: Modifier = Modifier,
    start: StartsListItem,
    onItemClick: (StartsListItem) -> Unit,
) {
    val openDetails = LocalOpenStartCardDetails.current
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val onMoreClick = openDetails?.let { { it(start) } }
    val interactions = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height = 190.dp)
            .padding(10.dp)
            .clip(Shapes.medium)
            .sauceFocusOutline(interactions, Shapes.medium, SauceTheme.colors.action)
            .clickable(
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Button,
            ) {
                onItemClick(start)
            }
    ) {
        StartPoster(
            image = start.image,
            statusCode = start.statusCode.id,
            largeText = largeText,
            onMoreClick = onMoreClick.takeIf { largeText },
        )
        StartCardInfo(
            modifier = Modifier.weight(1f),
            start = start,
            largeText = largeText,
            onMoreClick = onMoreClick.takeUnless { largeText },
        )
    }
}

@Composable
private fun StartPoster(
    image: String,
    statusCode: Int,
    largeText: Boolean,
    onMoreClick: (() -> Unit)?,
) {
    val colors = SauceTheme.colors
    val fallback = DefaultImages.EmptyImageStart()
    Box(
        modifier = Modifier.width(130.dp).fillMaxHeight()
            .clip(Shapes.large)
            .border(1.dp, colors.border, Shapes.large),
    ) {
        AsyncImage(
            model = imageRequestCrossfade(image.takeIf(String::isNotBlank)),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.Medium,
            placeholder = ColorPainter(colors.surfaceRaised),
            fallback = fallback,
            error = fallback,
        )
        StartStatusBadge(
            statusCode = statusCode,
            modifier = Modifier.align(Alignment.BottomCenter).padding(SauceSpacing.extraSmall).heightIn(min = 32.dp),
            compact = true,
            singleLine = largeText,
        )
        if (onMoreClick != null) {
            StartCardMoreButton(onMoreClick, Modifier.align(Alignment.TopEnd), overPoster = true)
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
private fun StartCardInfo(
    modifier: Modifier = Modifier,
    start: StartsListItem,
    largeText: Boolean,
    onMoreClick: (() -> Unit)?,
) {
    val colors = SauceTheme.colors
    val typography = MaterialTheme.typography
    Column(
        modifier = modifier.padding(start = SauceSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(end = if (onMoreClick != null) SauceSizes.touchTarget else SauceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
            ) {
                Text(
                    text = start.name,
                    style = typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.textPrimary,
                )
                if (start.displayDate.isNotBlank() || (!largeText && (start.hasAlbums || start.hasResults))) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                    ) {
                        if (start.displayDate.isNotBlank()) {
                            Text(
                                text = start.displayDate,
                                modifier = Modifier
                                    .background(colors.surfaceSubtle, SauceShapes.badge)
                                    .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall),
                                style = typography.labelMedium,
                                color = colors.textSecondary,
                                maxLines = if (largeText) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!largeText && start.hasAlbums) {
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
                        if (!largeText && start.hasResults) {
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
            }
            if (onMoreClick != null) {
                StartCardMoreButton(onMoreClick, Modifier.align(Alignment.TopEnd))
            }
        }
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (start.distance.isNotBlank() && (!largeText || start.place.isBlank())) {
                HtmlText(
                    text = start.distance,
                    style = typography.bodySmall,
                    maxLines = if (largeText) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.textSecondary,
                    showImages = false,
                    showLinks = false,
                )
            }
        }
    }
}
