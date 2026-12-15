package com.markettwits.sportsouce.club.common.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.markettwits.core.errors.api.composable.SauceErrorMessage
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun ClubPhoto(url: String, description: String?, modifier: Modifier = Modifier, open: ((PhotoTransitionAnchor) -> Unit)? = null,
    shape: Shape = SauceShapes.card) {
    val anchor = if (open != null) remember(url) { PhotoTransitionAnchor() } else null
    SubcomposeAsyncImage(model = imageRequestCrossfade(url), contentDescription = description,
        alignment = Alignment.TopCenter, contentScale = ContentScale.Crop, modifier = modifier.clip(shape).background(SauceTheme.colors.surfaceSubtle)
            .then(if (anchor != null && url.isNotBlank()) {
                anchor.modifier(shape, alignment = Alignment.TopCenter)
                    .clickable(onClickLabel = "Открыть фото") { open?.invoke(anchor) }
            } else Modifier),
        onSuccess = { anchor?.updatePainter(it.painter) },
        loading = {},
        onError = { anchor?.updatePainter(null) },
        success = { SubcomposeAsyncImageContent() },
        error = { Box(Modifier.fillMaxSize().background(SauceTheme.colors.surfaceSubtle), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Image, null, Modifier.size(32.dp), tint = SauceTheme.colors.textMuted)
        } })
}

@Composable
internal fun ClubLoading(label: String = "Загрузка клуба") {
    SauceSkeletonGroup(contentDescription = label) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { OnBackgroundCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SauceSkeleton(Modifier.fillMaxWidth(0.55f).height(20.dp))
                    SauceSkeleton(Modifier.fillMaxWidth().height(16.dp))
                    SauceSkeleton(Modifier.fillMaxWidth(0.8f).height(16.dp))
                }
            } }
        }
    }
}

@Composable
internal fun ClubNotice(
    title: String,
    description: String,
    retry: (() -> Unit)? = null,
    illustration: SauceEmptyIllustration = SauceEmptyIllustration.Trail,
) {
    if (retry != null) {
        SauceErrorMessage(
            title = title,
            description = description,
            retryLabel = "Повторить попытку",
            onClickRetry = retry,
        )
        return
    }
    SauceEmptyState(
        title = title,
        description = description,
        illustration = illustration,
        compact = true,
    )
}
