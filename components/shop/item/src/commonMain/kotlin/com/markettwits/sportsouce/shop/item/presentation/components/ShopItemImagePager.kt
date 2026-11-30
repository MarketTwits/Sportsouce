package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.commerce.SauceProductImage
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.*

@Composable
internal fun ShopItemImagePager(modifier: Modifier, imageUrl: List<String>) {
    var selected by remember(imageUrl) { mutableStateOf(0) }
    var openImageIndex by remember(imageUrl) { mutableStateOf<Int?>(null) }
    val photoAnchors = remember(imageUrl) { List(imageUrl.size) { PhotoTransitionAnchor() } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(onClick = { if (imageUrl.isNotEmpty()) openImageIndex = selected }, shape = SauceShapes.card) {
            // Keep each hero's painter tied to its page, even when different pages share a URL.
            key(selected) {
                SauceProductImage(
                    imageUrl.getOrNull(selected), Modifier.fillMaxWidth().aspectRatio(1f),
                    transitionAnchor = photoAnchors.getOrNull(selected), transitionShape = SauceShapes.card,
                )
            }
        }
        if (imageUrl.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            imageUrl.forEachIndexed { index, url ->
                Surface(onClick = { selected = index }, shape = SauceShapes.field,
                    border = BorderStroke(1.dp, if (index == selected) SauceTheme.colors.action else SauceTheme.colors.border)) {
                    SauceProductImage(url, Modifier.size(80.dp))
                }
            }
        }
    }
    openImageIndex?.let { index ->
        FullImageScreen(
            image = imageUrl,
            selectedImageIndex = index,
            onImageSelected = { selected = it },
            transitionSource = { photoAnchors.getOrNull(it)?.snapshot() },
            prepareReturn = { page ->
                selected = page
                withFrameNanos { }
                withFrameNanos { }
                photoAnchors.getOrNull(page)?.snapshot()
            },
            onDismiss = { openImageIndex = null },
        )
    }
}
