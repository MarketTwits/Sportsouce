package com.markettwits.sportsouce.club.info.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.markettwits.core_ui.items.components.divider.BaseDivider
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.common.presentation.ClubPhoto

@Composable
internal fun <T> ClubInfoList(
    items: List<T>,
    itemId: (T) -> Int,
    modifier: Modifier = Modifier,
    selectedId: Int? = null,
    emptyContent: @Composable () -> Unit,
    content: @Composable (T, (String, PhotoTransitionAnchor) -> Unit) -> Unit,
) {
    var image by rememberSaveable { mutableStateOf("") }
    var imageAnchor by remember { mutableStateOf<PhotoTransitionAnchor?>(null) }
    val listState = key(selectedId) {
        val start = remember(items, selectedId) {
            if (selectedId == null) 0 else items.indexOfFirst { itemId(it) == selectedId }.coerceAtLeast(0)
        }
        rememberLazyListState(initialFirstVisibleItemIndex = start)
    }
    SauceLazyColumn(
        modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
    ) {
        if (items.isEmpty()) item { emptyContent() }
        itemsIndexed(items, key = { _, item -> itemId(item) }) { index, item ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                content(item) { url, anchor ->
                    imageAnchor = anchor
                    image = url
                }
            }
            if (index < items.lastIndex) BaseDivider(Modifier.padding(vertical = SauceSpacing.large))
        }
    }
    if (image.isNotBlank()) FullImageScreen(image, transitionAnchor = imageAnchor) {
        image = ""
        imageAnchor = null
    }
}

@Composable
internal fun ClubInfoHeader(
    title: String,
    imageUrl: String?,
    openPhoto: (String, PhotoTransitionAnchor) -> Unit,
    highlighted: Boolean = false,
    portrait: Boolean = false,
    placeholder: @Composable () -> Unit = {},
    subtitle: @Composable () -> Unit = {},
) {
    val hasPhoto = !imageUrl.isNullOrBlank()
    if (hasPhoto) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val height = if (portrait) maxWidth.coerceAtMost(460.dp) else (maxWidth * .75f).coerceAtMost(380.dp)
            ClubPhoto(
                url = imageUrl,
                modifier = Modifier.fillMaxWidth().height(height),
                alignment = if (portrait) Alignment.TopCenter else Alignment.Center,
                description = title,
                open = { openPhoto(imageUrl, it) },
            ) {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(SauceSpacing.medium)
                        .sauceLiquidGlassSurface(
                            shape = SauceShapes.button,
                            shadowElevation = SauceSpacing.extraSmall,
                            showSpecularHighlight = false,
                            overPhoto = true,
                        ).padding(SauceSpacing.small),
                ) {
                    Icon(Icons.Outlined.Fullscreen, null, Modifier.size(SauceSizes.icon), tint = SauceTheme.colors.textPrimary)
                }
            }
        }
    }
    if (title.isNotBlank() || !hasPhoto) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            if (!hasPhoto) placeholder()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                if (title.isNotBlank()) {
                    Text(
                        title,
                        modifier = Modifier.semantics {
                            heading()
                            if (highlighted) selected = true
                        },
                        style = if (hasPhoto) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        color = if (highlighted && !hasPhoto) SauceTheme.colors.action else SauceTheme.colors.textPrimary,
                    )
                }
                subtitle()
            }
        }
    }
}

@Composable
internal fun ClubInfoDescription(text: String, modifier: Modifier = Modifier) {
    if (text.isNotBlank()) {
        HtmlText(
            modifier = modifier,
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = SauceTheme.colors.textSecondary,
            showImages = false,
        )
    }
}
