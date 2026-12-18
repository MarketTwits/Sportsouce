package com.markettwits.sportsouce.start.presentation.album.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState

@Composable
internal fun AlbumEmptyCard(modifier: Modifier = Modifier) {
    SauceEmptyState(
        modifier = modifier,
        title = "Альбом пуст",
        description = "В этом альбоме пока нет изображений",
        illustration = SauceEmptyIllustration.Photos,
    )
}
