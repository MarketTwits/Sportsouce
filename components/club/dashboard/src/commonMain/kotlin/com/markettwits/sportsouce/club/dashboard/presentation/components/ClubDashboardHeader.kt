package com.markettwits.sportsouce.club.dashboard.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.club.common.presentation.clubActionSurface
import org.jetbrains.compose.resources.painterResource
import sportsouce.components.club.dashboard.generated.resources.Res
import sportsouce.components.club.dashboard.generated.resources.im_club_main_image

internal val ClubGutter = SauceSpacing.large + SauceSpacing.extraSmall

@Composable
internal fun ClubDashboardHeader(
    modifier: Modifier = Modifier,
    imageUrl: String,
    topPadding: Dp,
    scrollFraction: () -> Float,
    onSchedule: () -> Unit,
    onSubscriptions: () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val wide = maxWidth >= 680.dp
        val coverHeight = (maxWidth * .66f).coerceIn(240.dp, 304.dp).coerceAtLeast(topPadding + 132.dp)
        ClubCoverPhoto(
            imageUrl, wide, scrollFraction,
            Modifier.fillMaxWidth(if (wide) .55f else 1f).height(coverHeight),
        )
        Column(
            modifier = Modifier.align(if (wide) Alignment.CenterEnd else Alignment.TopCenter)
                .fillMaxWidth(if (wide) .5f else 1f)
                .padding(horizontal = ClubGutter)
                .padding(top = if (wide) topPadding else coverHeight - 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Клуб «Спорт Союз»",
                Modifier.fillMaxWidth().semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
                color = SauceTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
            ) {
                Icon(Icons.Outlined.Place, null, Modifier.size(16.dp), tint = SauceTheme.colors.textSecondary)
                Text("Новосибирск", style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
            }
            Spacer(Modifier.height(SauceSpacing.large))
            ClubShortcuts(onSchedule, onSubscriptions)
        }
    }
}

@Composable
private fun ClubCoverPhoto(
    imageUrl: String,
    wide: Boolean,
    scrollFraction: () -> Float,
    modifier: Modifier,
) {
    val effects = LocalSauceEffects.current
    var played by rememberSaveable { mutableStateOf(false) }
    val reveal = remember { Animatable(if (played) 1f else 0f) }
    var motion by remember { mutableStateOf(effects != SauceEffects.Minimal) }
    LaunchedEffect(effects) {
        val scale = coroutineContext[MotionDurationScale]
        snapshotFlow { effects != SauceEffects.Minimal && (scale?.scaleFactor ?: 1f) > 0f }.collect { motion = it }
    }
    if (motion) LaunchedEffect(Unit) {
        if (!played) {
            played = true
            reveal.animateTo(1f, tween(if (effects == SauceEffects.Full) 4200 else SauceMotion.progressMillis))
        }
    }
    val alignment = BiasAlignment(0f, -.34f)
    Box(modifier.clipToBounds().clubCoverFade(wide) { if (motion) reveal.value else 1f }) {
        Box(Modifier.matchParentSize().graphicsLayer {
            val scroll = if (motion) scrollFraction().coerceIn(0f, 1f) else 0f
            val intro = if (motion) (1f - 3f * reveal.value).coerceAtLeast(0f) else 0f
            scaleX = 1f + .045f * intro + .09f * scroll
            scaleY = scaleX
            translationY = size.height * .04f * scroll
        }) {
            val placeholder = painterResource(Res.drawable.im_club_main_image)
            if (imageUrl.isBlank()) {
                Image(placeholder, null, Modifier.fillMaxSize(), alignment, ContentScale.Crop)
            } else {
                AsyncImage(
                    model = imageRequestCrossfade(imageUrl, fade = motion),
                    contentDescription = null,
                    placeholder = placeholder,
                    error = placeholder,
                    modifier = Modifier.fillMaxSize(),
                    alignment = alignment,
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
private fun ClubShortcuts(onSchedule: () -> Unit, onSubscriptions: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 284.dp * LocalDensity.current.fontScale
        val buttons: @Composable (Modifier) -> Unit = { modifier ->
            ClubShortcut("Расписание", Icons.Outlined.CalendarMonth, onSchedule, modifier, primary = true)
            ClubShortcut("Абонементы", Icons.Outlined.ConfirmationNumber, onSubscriptions, modifier)
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) { buttons(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) { buttons(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ClubShortcut(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier,
    primary: Boolean = false,
) {
    val colors = SauceTheme.colors
    val content = if (primary) colors.onAction else colors.action
    SauceClickTarget(onClick, modifier, shape = SauceShapes.button) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = SauceSizes.touchTarget)
                .clubActionSurface(primary)
                .padding(SauceSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = content)
            Text(label, style = MaterialTheme.typography.labelLarge, color = content)
        }
    }
}
