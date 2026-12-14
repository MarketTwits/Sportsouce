package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.progress.sauceSkeletonLineHeight
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.screens.PosterOrigin
import com.markettwits.core_ui.items.screens.rememberPosterOrigin
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.*
import com.markettwits.core_ui.items.theme.rememberSaucePulse
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartStatusBadge
import com.markettwits.sportsouce.starts.common.presentation.startKindOfSportsColor
import com.markettwits.sportsouce.starts.common.presentation.startKindOfSportsIcon

@Composable
fun FavoriteStartCard(
    modifier: Modifier = Modifier,
    start: StartsListItem,
    isDeleting: Boolean = false,
    isRemoved: Boolean = false,
    onItemClick: (StartsListItem) -> Unit,
    onFavoriteClick: (StartsListItem) -> Unit,
    onAddToFavorites: (StartsListItem) -> Unit,
) {
    val colors = SauceTheme.colors
    val origin = if (isRemoved) null else rememberPosterOrigin("favorites", start.id, start.image)
    val favorite: @Composable () -> Unit = {
        FavoriteAction(isDeleting, isRemoved) {
            if (isRemoved) onAddToFavorites(start) else onFavoriteClick(start)
        }
    }
    FavoriteLayout(
        modifier = modifier, onClick = { origin?.open { onItemClick(start) } ?: onItemClick(start) },
        title = { FavoriteTitle(start.name) }, poster = { FavoritePoster(start.image, it, origin) },
        date = { FavoriteDate(start.displayDate, maxLines = it) }, favorite = favorite,
        status = { StartStatusBadge(statusCode = start.statusCode.id, compact = true) },
    ) {
        if (start.place.isNotBlank()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.LocationOn, null, Modifier.padding(top = 2.dp).size(16.dp), tint = colors.textMuted)
            Text(start.place, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        FavoriteSportAndDistance(start)
    }
}

@Composable
internal fun FavoriteStartSkeleton(modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    FavoriteLayout(
        modifier = modifier, onClick = null,
        title = { stacked ->
            Column {
                SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.88f))
                if (!stacked) SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.63f))
            }
        },
        poster = { SauceSkeleton(it, SauceShapes.badge) },
        date = { maxLines ->
            Column {
                SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.66f))
                if (maxLines == 3 && LocalDensity.current.fontScale >= 1.5f) {
                    SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.4f))
                }
            }
        },
        favorite = { SauceSkeleton(Modifier.size(SauceSizes.touchTarget), SauceShapes.button) },
        status = {
            val labelHeight = sauceSkeletonLineHeight(type.labelMedium)
            val width = SauceSizes.fieldMinHeight * 2 * LocalDensity.current.fontScale.coerceAtMost(1.6f)
            SauceSkeleton(Modifier.width(width).height(labelHeight + 10.dp))
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SauceSkeleton(Modifier.padding(top = 2.dp).size(SauceSpacing.large), SauceShapes.button)
            SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.72f))
        }
        FavoriteMetadata(
            sport = {
                Row(it, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SauceSkeleton(Modifier.size(SauceSpacing.large), SauceShapes.button)
                    SauceSkeletonLine(type.bodySmall, Modifier.width(SauceSizes.touchTarget))
                }
            },
            distance = { Box(it) { SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.4f)) } },
        )
    }
}

@Composable
private fun FavoriteLayout(
    modifier: Modifier,
    onClick: (() -> Unit)?,
    title: @Composable (Boolean) -> Unit,
    poster: @Composable (Modifier) -> Unit,
    date: @Composable (Int) -> Unit,
    favorite: @Composable () -> Unit,
    status: @Composable () -> Unit,
    metadata: @Composable () -> Unit,
) {
    OnBackgroundCard(modifier = modifier, onClick = onClick) {
        Column(Modifier.padding(SauceSpacing.medium), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth < 280.dp * LocalDensity.current.fontScale) {
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                        title(true)
                        Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                            poster(Modifier.size(56.dp, 64.dp))
                            Box(Modifier.weight(1f).align(Alignment.CenterVertically)) { date(3) }
                            favorite()
                        }
                        status()
                    }
                } else Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    poster(Modifier.size(72.dp, 96.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        title(false)
                        date(2)
                        status()
                    }
                    favorite()
                }
            }
            metadata()
        }
    }
}

@Composable
private fun FavoriteTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary,
        maxLines = 3, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun FavoriteDate(date: String, maxLines: Int = 2) {
    if (date.isNotBlank()) Text(date, style = MaterialTheme.typography.bodySmall,
        color = SauceTheme.colors.textSecondary, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun FavoriteSportAndDistance(start: StartsListItem) {
    val sport = start.kindOfSports.firstOrNull()
    val description = remember(start.distance) { favoriteDistanceLabel(start.distance) }
    if (sport == null && description.isBlank()) return
    FavoriteMetadata(
        sport = { if (sport != null) FavoriteSport(sport, it) },
        distance = { FavoriteDistance(description, it) },
    )
}

@Composable
private fun FavoriteMetadata(sport: @Composable (Modifier) -> Unit, distance: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sportMaxWidth = maxWidth * 0.45f
        if (maxWidth < 280.dp * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                sport(Modifier)
                distance(Modifier)
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small), verticalAlignment = Alignment.CenterVertically) {
            sport(Modifier.widthIn(max = sportMaxWidth))
            distance(Modifier.weight(1f))
        }
    }
}

@Composable
private fun FavoriteSport(sport: StartsListItem.KindOfSport, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(startKindOfSportsIcon(sport), null, Modifier.size(16.dp), tint = startKindOfSportsColor(sport))
        Text(sport.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodySmall,
            color = SauceTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val distanceMarkup = Regex("""<[^>]*>|&nbsp;|&#160;""", RegexOption.IGNORE_CASE)
private val distanceHeading = Regex("""^\s*дистанци[яи]\s*:?\s*(?:<br\s*/?>|\r?\n)+""", RegexOption.IGNORE_CASE)
private val emptyDistance = Regex("""дистанци[яи]\s*:?\s*""", RegexOption.IGNORE_CASE)

internal fun favoriteDistanceLabel(html: String): String {
    val visible = html.replace(distanceMarkup, "").trim()
    return if (visible.isBlank() || emptyDistance.matches(visible)) "" else html.replaceFirst(distanceHeading, "")
}

@Composable
private fun FavoriteDistance(distance: String, modifier: Modifier = Modifier) {
    if (distance.isNotBlank()) HtmlText(text = distance, modifier = modifier, style = MaterialTheme.typography.bodySmall,
        color = SauceTheme.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, showImages = false)
}

@Composable
private fun FavoriteAction(isDeleting: Boolean, isRemoved: Boolean, onClick: () -> Unit) {
    val pulse = rememberSaucePulse(if (isRemoved) 0 else 1)
    val colors = SauceTheme.colors
    IconButton(
        onClick = onClick,
        enabled = !isDeleting,
        modifier = Modifier.size(SauceSizes.touchTarget).semantics {
            contentDescription = when {
                isDeleting -> "Обновление избранного"
                isRemoved -> "Добавить в избранное"
                else -> "Убрать из избранного"
            }
            stateDescription = if (isRemoved) "Не в избранном" else "В избранном"
            if (isDeleting) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        },
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = colors.surfaceSubtle,
            contentColor = if (isRemoved) colors.textSecondary else colors.danger.content,
            disabledContainerColor = colors.surfaceSubtle,
        ),
    ) {
        if (isDeleting) CircularProgressIndicator(Modifier.size(20.dp), color = colors.textMuted, strokeWidth = 2.dp)
        else Icon(if (isRemoved) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite, null, Modifier.size(22.dp).then(pulse))
    }
}

@Composable
private fun FavoritePoster(image: String, modifier: Modifier, origin: PosterOrigin?) {
    SauceCoverImage(
        image,
        modifier.clip(SauceShapes.badge).then(origin?.anchor?.modifier(SauceShapes.badge) ?: Modifier),
        transitionAnchor = origin?.anchor,
        preview = origin?.preview,
    )
}
