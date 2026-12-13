package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.image.DefaultImages
import com.markettwits.core_ui.items.image.AlbumImage
import com.markettwits.core_ui.items.image.AlbumImageSize
import com.markettwits.core_ui.items.theme.*

@Composable
internal fun ProfileSectionHeader(
    title: String, action: String?, expanded: Boolean? = null, onClick: () -> Unit,
) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small), itemVerticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium,
            color = SauceTheme.colors.textPrimary)
        if (action != null) SauceClickTarget(
            onClick = onClick, onClickLabel = if (expanded == null) "Открыть все регистрации" else null,
        ) {
            Row(
                Modifier.padding(start = SauceSpacing.small),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
            ) {
                Text(action, style = MaterialTheme.typography.labelLarge, color = SauceTheme.colors.action)
                val icon = Modifier.size(SauceSpacing.large)
                if (expanded == null) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, icon, tint = SauceTheme.colors.action)
                } else {
                    val angle = animateFloatAsState(if (expanded) 180f else 0f,
                        tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing))
                    Icon(Icons.Default.KeyboardArrowDown, null, icon.graphicsLayer { rotationZ = angle.value },
                        tint = SauceTheme.colors.action)
                }
            }
        }
    }
}

private val RegistrationPhotoWidth = SauceSizes.touchTarget + SauceSpacing.extraLarge + SauceSpacing.large
private val RegistrationPhotoHeight = SauceSizes.touchTarget + SauceSizes.fieldMinHeight

@Composable
internal fun ProfilePreviewCard(
    title: String, image: String, date: String, modifier: Modifier = Modifier,
    onClick: () -> Unit, status: @Composable () -> Unit,
) {
    OnBackgroundCard(modifier, onClick = onClick) {
        RegistrationCardLayout(photo = { ProfileStartPhoto(image, it) }) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (date.isNotBlank()) Text(date, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
                status()
            }
        }
    }
}

@Composable
internal fun RegistrationCardLayout(
    photo: @Composable (Modifier) -> Unit,
    details: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(SauceSpacing.medium)) {
        val textWidth = maxWidth - RegistrationPhotoWidth - SauceSpacing.medium
        val minimum = (SauceSizes.fieldMinHeight * 2 + SauceSpacing.large) * LocalDensity.current.fontScale
        if (textWidth < minimum) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                photo(Modifier.fillMaxWidth().height(RegistrationPhotoHeight))
                details()
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                photo(Modifier.size(RegistrationPhotoWidth, RegistrationPhotoHeight))
                Box(Modifier.weight(1f)) { details() }
            }
        }
    }
}

@Composable
internal fun ProfileStartPhoto(image: String, modifier: Modifier) {
    val frame = modifier.clip(SauceShapes.field).background(SauceTheme.colors.surfaceSubtle)
    if (image.isBlank()) {
        Image(DefaultImages.EmptyImageStart(), null, frame, contentScale = ContentScale.Crop)
        return
    }
    AlbumImage(
        url = image,
        size = AlbumImageSize.Grid,
        modifier = frame,
        loading = { SauceSkeleton(Modifier.matchParentSize(), SauceShapes.field) },
        error = { hasPreview, _ ->
            if (!hasPreview) Image(DefaultImages.EmptyImageStart(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        },
    )
}
