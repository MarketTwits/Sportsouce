package com.markettwits.sportsouce.news.news_event.components

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.sauceClickable
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.SauceShapes

@Composable
internal fun NewsEventMainImage(
    modifier: Modifier = Modifier,
    imageUrl: String,
    transitionAnchor: PhotoTransitionAnchor,
    onCoverColor: (Color) -> Unit,
    onClickImage: () -> Unit
) {
    Card(
        modifier = if (imageUrl.isBlank()) modifier else modifier.sauceClickable { onClickImage() },
        shape = SauceShapes.field,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        SauceCoverImage(
            url = imageUrl,
            onCoverColor = onCoverColor,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(SauceShapes.field)
                .then(transitionAnchor.modifier(SauceShapes.field)),
            transitionAnchor = transitionAnchor,
        )
    }
}
