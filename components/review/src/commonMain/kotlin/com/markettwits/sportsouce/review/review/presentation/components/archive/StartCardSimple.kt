package com.markettwits.sportsouce.review.review.presentation.components.archive

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

@Composable
fun StartCardSimple(
    modifier: Modifier = Modifier,
    cardWidth: Dp = 136.dp,
    start: StartsListItem,
    onItemClick: (StartsListItem) -> Unit,
) {
    OnBackgroundCard(modifier.width(cardWidth), onClick = { onItemClick(start) }) {
        SauceCoverImage(start.image, Modifier.fillMaxWidth().aspectRatio(4f / 5f))
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(start.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = SauceTheme.colors.textPrimary, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(start.displayDate, style = MaterialTheme.typography.bodySmall,
                color = SauceTheme.colors.textMuted, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
