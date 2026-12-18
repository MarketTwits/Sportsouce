package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.commerce.SauceProductImage
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.screens.PhotoHeaderSystemBars
import com.markettwits.core_ui.items.theme.*

internal val ShopItemPhotoHeight = 360.dp

@Composable
internal fun ShopItemImageContent(
    imageUrl: List<String>,
    topContentPadding: Dp,
    galleryAtStatusBar: Boolean,
    modifier: Modifier = Modifier,
) {
    var openImageIndex by rememberSaveable(imageUrl) { mutableStateOf<Int?>(null) }
    val photoAnchors = remember(imageUrl) { List(imageUrl.size) { PhotoTransitionAnchor() } }
    val pager = key(imageUrl) { rememberPagerState { imageUrl.size } }
    Box(modifier.fillMaxWidth().height(ShopItemPhotoHeight + topContentPadding)) {
        if (imageUrl.isEmpty()) {
            SauceProductImage(null, Modifier.fillMaxSize(), topContentPadding = topContentPadding)
        } else {
            HorizontalPager(pager, Modifier.fillMaxSize()) { index ->
                SauceProductImage(
                    imageUrl[index],
                    Modifier.fillMaxSize().clickable(role = Role.Button, onClickLabel = "Открыть фото товара") { openImageIndex = index },
                    topContentPadding = topContentPadding,
                    transitionAnchor = photoAnchors[index],
                    loadedContent = {
                        if (galleryAtStatusBar && pager.currentPage == index && openImageIndex == null) {
                            PhotoHeaderSystemBars(lightIcons = false)
                        }
                    },
                )
            }
            if (imageUrl.size > 1) {
                val colors = SauceTheme.colors
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(SauceSpacing.large),
                    shape = SauceShapes.button,
                    color = colors.surfaceRaised.copy(alpha = if (LocalSauceEffects.current == SauceEffects.Minimal) 1f else .90f),
                    contentColor = colors.textPrimary,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Text("${pager.currentPage + 1} / ${imageUrl.size}",
                        Modifier.padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.extraSmall),
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
    openImageIndex?.takeIf { it in imageUrl.indices }?.let { index ->
        FullImageScreen(
            image = imageUrl,
            selectedImageIndex = index,
            onImageSelected = { if (pager.currentPage != it) pager.requestScrollToPage(it) },
            transitionSource = { photoAnchors.getOrNull(it)?.snapshot() },
            prepareReturn = { page ->
                if (pager.currentPage != page) pager.scrollToPage(page)
                withFrameNanos { }
                withFrameNanos { }
                photoAnchors.getOrNull(page)?.snapshot()
            },
            onDismiss = { openImageIndex = null },
        )
    }
}
