package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.image.SauceSubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.theme.*
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.core_ui.items.components.status.sauceStatusBadgeWidth
import com.markettwits.sportsouce.start.cloud.model.start.fields.Organizer
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.startStatusMessage
import com.markettwits.sportsouce.starts.common.presentation.startStatusTone
import com.markettwits.sportsouce.starts.common.presentation.startKindOfSportsIcon
import com.markettwits.sportsouce.starts.common.presentation.startKindOfSportsColor

@Composable
internal fun StartStatus(
    modifier: Modifier = Modifier,
    organizers: List<Organizer>,
    kindOfSports: List<StartItem.KindOfSport>,
    startStatus: StartItem.StartStatus,
    isLegacy: Boolean = false,
) {
    val organizer = (organizers.find { it.isMain } ?: organizers.firstOrNull())
        ?.takeUnless { it.photo?.fullPath.isNullOrBlank() }
    val iconCount = kindOfSports.size.coerceAtMost(2) + if (organizer != null) 1 else 0
    val label = if (isLegacy) "Архивный старт" else startStatusMessage(startStatus.code)
    val style = MaterialTheme.typography.labelLarge
    val badge: @Composable (Modifier) -> Unit = { bounds ->
        SauceStatusBadge(
            modifier = bounds.heightIn(min = 40.dp),
            label = label,
            tone = if (isLegacy) SauceStatusTone.Neutral else startStatusTone(startStatus.code),
            centered = true,
            labelStyle = style,
        )
    }
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small)) {
        val available = maxWidth - (40.dp + SauceSpacing.small) * iconCount
        // Measure the widest word with the same font, dot and insets as the badge.
        val wordWidth = sauceStatusBadgeWidth(label.replace(' ', '\n'), labelStyle = style)
        val fullWidth = sauceStatusBadgeWidth(label, labelStyle = style)
        if (iconCount > 0 && (available < wordWidth || available * 2 < fullWidth)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                horizontalAlignment = Alignment.End) {
                badge(Modifier.fillMaxWidth())
                StartStatusIcons(kindOfSports, organizer)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                verticalAlignment = Alignment.CenterVertically) {
                badge(Modifier.weight(1f))
                if (iconCount > 0) StartStatusIcons(kindOfSports, organizer)
            }
        }
    }
}

@Composable
private fun StartStatusIcons(kindOfSports: List<StartItem.KindOfSport>, organizer: Organizer?) {
    Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        kindOfSports.take(2).forEach { sport ->
            val sportItem = StartsListItem.KindOfSport(sport.id, sport.name)
            val sportColor = startKindOfSportsColor(sportItem)
            Box(Modifier.size(40.dp).clip(CircleShape).background(sportColor.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(startKindOfSportsIcon(sportItem), sport.name,
                    Modifier.size(SauceSizes.icon), tint = sportColor)
            }
        }
        val path = organizer?.photo?.fullPath
        if (!path.isNullOrBlank()) Box(Modifier.size(40.dp).clip(CircleShape).background(SauceTheme.colors.surfaceSubtle), contentAlignment = Alignment.Center) {
            SauceSubcomposeAsyncImage(model = imageRequestCrossfade(path), contentDescription = "Логотип организатора ${organizer.name}",
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                error = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(SauceIcons.Building, null, Modifier.size(SauceSizes.icon), tint = SauceTheme.colors.textMuted)
                } }, success = { SubcomposeAsyncImageContent() })
        }
    }
}
