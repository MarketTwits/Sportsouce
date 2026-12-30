package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.foundation.layout.*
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
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.screens.PosterOrigin
import com.markettwits.core_ui.items.screens.rememberPosterOrigin
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.starts.common.presentation.rememberFavoriteFeedback
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartDateBadge
import com.markettwits.sportsouce.starts.common.presentation.StartDistanceRow
import com.markettwits.sportsouce.starts.common.presentation.StartLocationRow
import com.markettwits.sportsouce.starts.common.presentation.StartStatusBadge
import com.markettwits.sportsouce.starts.common.presentation.startKindOfSportsColor
import com.markettwits.sportsouce.starts.common.presentation.startKindOfSportsIcon
import com.markettwits.sportsouce.starts.common.presentation.startPosterFrame
import com.markettwits.sportsouce.starts.common.presentation.startPosterWidth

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
    val origin = if (isRemoved) null else rememberPosterOrigin("favorites", start.id, start.image)
    val favorite: @Composable () -> Unit = {
        FavoriteAction(isDeleting, isRemoved) {
            if (isRemoved) onAddToFavorites(start) else onFavoriteClick(start)
        }
    }
    FavoriteLayout(
        modifier = modifier, onClick = { origin?.open { onItemClick(start) } ?: onItemClick(start) },
        title = { FavoriteTitle(start.name) }, poster = { FavoritePoster(start.image, it, origin) },
        date = { StartDateBadge(start.displayDate, maxLines = it) }, favorite = favorite,
        status = { StartStatusBadge(statusCode = start.statusCode.id, compact = true) },
    ) {
        StartLocationRow(start.place)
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
            val lines = if (maxLines == 3 && LocalDensity.current.fontScale >= 1.5f) 2 else 1
            SauceSkeleton(
                Modifier.fillMaxWidth(.77f).height(sauceSkeletonLineHeight(type.labelMedium) * lines + SauceSpacing.small),
                SauceShapes.badge,
            )
        },
        favorite = { SauceSkeleton(Modifier.size(SauceSizes.touchTarget), SauceShapes.button) },
        status = {
            val labelHeight = sauceSkeletonLineHeight(type.labelMedium)
            val width = SauceSizes.fieldMinHeight * 2 * LocalDensity.current.fontScale.coerceAtMost(1.6f)
            SauceSkeleton(Modifier.width(width).height(labelHeight + 10.dp))
        },
    ) {
        FavoriteDetailSkeleton(Modifier, .72f)
        FavoriteMetadata(
            sport = {
                Row(it, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SauceSkeleton(Modifier.size(SauceSpacing.large), SauceShapes.button)
                    SauceSkeletonLine(type.bodySmall, Modifier.width(SauceSizes.touchTarget))
                }
            },
            distance = { FavoriteDetailSkeleton(it, .68f) },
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
                val width = startPosterWidth(maxWidth, 120.dp)
                val frame = Modifier.startPosterFrame(width)
                val textWidth = maxWidth - width - SauceSizes.touchTarget - SauceSpacing.small * 2
                if (textWidth < 104.dp * LocalDensity.current.fontScale) {
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { title(true) }
                            favorite()
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small), verticalAlignment = Alignment.CenterVertically) {
                            poster(frame)
                            Box(Modifier.weight(1f)) { date(3) }
                        }
                        status()
                    }
                } else Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    poster(frame)
                    Column(
                        Modifier.weight(1f).align(Alignment.CenterVertically),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                    ) {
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
private fun FavoriteDetailSkeleton(modifier: Modifier, fraction: Float) {
    val height = with(LocalDensity.current) { MaterialTheme.typography.bodySmall.lineHeight.toDp() }
    Row(modifier.heightIn(min = height), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically) {
        SauceSkeleton(Modifier.size(14.dp), SauceShapes.button)
        SauceSkeletonLine(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(fraction))
    }
}

@Composable
private fun FavoriteSportAndDistance(start: StartsListItem) {
    val sport = start.kindOfSports.firstOrNull()
    val description = remember(start.distance) { favoriteDistanceLabel(start.distance) }
    if (sport == null && description.isBlank()) return
    FavoriteMetadata(
        sport = { if (sport != null) FavoriteSport(sport, it) },
        distance = { StartDistanceRow(description, it) },
    )
}

@Composable
private fun FavoriteMetadata(sport: @Composable (Modifier) -> Unit, distance: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sportMaxWidth = maxWidth * 0.45f
        if (maxWidth < 224.dp * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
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
private fun FavoriteAction(isDeleting: Boolean, isRemoved: Boolean, onClick: () -> Unit) {
    val pulse = rememberFavoriteFeedback(if (isRemoved) 0 else 1)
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
        else Icon(if (isRemoved) SauceIcons.Favorite else SauceIcons.FavoriteFilled, null, Modifier.size(22.dp).then(pulse))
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
