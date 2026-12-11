package com.markettwits.sportsouce.start.register.presentation.registration.distance.components.fields

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.image.AlbumImage
import com.markettwits.core_ui.items.image.AlbumImageSize
import com.markettwits.core_ui.items.screens.SaucePhotoViewer
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun AdditionalFieldImages(title: String, imageUrls: List<String>) {
    var selectedImage by remember(imageUrls) { mutableStateOf<Int?>(null) }
    val colors = SauceTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
    ) {
        imageUrls.forEachIndexed { index, url ->
            val label = if (imageUrls.size == 1) "Фото: $title" else "Фото ${index + 1} из ${imageUrls.size}: $title"
            SauceClickTarget(
                modifier = Modifier.width(SauceSizes.touchTarget * 2).height(SauceSizes.touchTarget * 1.5f)
                    .background(colors.surfaceSubtle, SauceShapes.badge)
                    .semantics { contentDescription = label },
                shape = SauceShapes.badge,
                onClickLabel = "Открыть фото",
                onClick = { selectedImage = index },
            ) {
                AlbumImage(
                    url = url,
                    size = AlbumImageSize.Grid,
                    modifier = Modifier.matchParentSize().clip(SauceShapes.badge),
                    contentScale = ContentScale.Fit,
                )
                Icon(
                    Icons.Outlined.ZoomIn,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(SauceSpacing.extraSmall)
                        .size(SauceSizes.icon).background(colors.surface, SauceShapes.badge)
                        .padding(SauceSpacing.extraSmall),
                    tint = colors.textPrimary,
                )
            }
        }
    }
    selectedImage?.let { index ->
        SaucePhotoViewer(images = imageUrls, initialIndex = index, title = title, onDismiss = { selectedImage = null })
    }
}
