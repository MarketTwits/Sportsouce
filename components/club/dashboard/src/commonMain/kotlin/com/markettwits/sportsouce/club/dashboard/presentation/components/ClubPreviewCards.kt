package com.markettwits.sportsouce.club.dashboard.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.club.common.presentation.*
import com.markettwits.sportsouce.club.info.domain.models.Trainer
import com.markettwits.sportsouce.club.info.domain.models.Training

@Composable
private fun previewWidth(trainer: Boolean) = with(LocalDensity.current) {
    (if (trainer) 176.dp else 228.dp) * fontScale.coerceIn(1f, 1.24f)
}

@Composable
private fun previewCaptionHeight(detailLines: Int) = with(LocalDensity.current) {
    val type = MaterialTheme.typography
    type.titleSmall.lineHeight.toDp() * 2 + type.bodySmall.lineHeight.toDp() * detailLines + SauceSpacing.extraSmall
}

@Composable
private fun previewHeight(trainer: Boolean) = if (trainer) previewWidth(true) * 1.30f
else maxOf(previewWidth(false) * .75f, 44.dp + SauceSpacing.section + previewCaptionHeight(1))

@Composable
private fun ClubPhotoPreview(
    title: String,
    url: String,
    trainer: Boolean,
    accent: ClubAccentColors,
    alignment: Alignment,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val colors = SauceTheme.colors
    val dark = LocalDarkOrLightTheme.current
    val opaque = LocalSauceEffects.current == SauceEffects.Minimal
    val tint = if (opaque && !trainer) accent.content else accent.photoTint(colors, trainer, dark)
    // Let the photograph through at the rim. The central band protects both lines of text.
    val shade = remember(tint, opaque) {
        if (opaque) Modifier else Modifier.background(Brush.horizontalGradient(
            0f to tint.copy(alpha = 0f),
            .07f to tint.copy(alpha = PhotoLabelOpacity),
            .5f to tint.copy(alpha = .65f),
            .93f to tint.copy(alpha = PhotoLabelOpacity),
            1f to tint.copy(alpha = 0f),
        ))
    }
    val label = if (trainer) colors.textPrimary else if (dark) colors.background else colors.onAction
    SauceClickTarget(
        onClick = onClick,
        modifier = modifier.size(width = previewWidth(trainer), height = previewHeight(trainer)),
        shape = SauceShapes.card,
        onClickLabel = if (trainer) "Подробнее о тренере" else "Подробнее о направлении",
        interactionSource = interactions,
    ) {
        ClubPhoto(
            url, Modifier.fillMaxSize(), alignment = alignment,
        ) {
            Text(
                text = title,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(SauceSpacing.small)
                    .sauceLiquidGlassSurface(
                        shape = SauceShapes.field,
                        shadowElevation = SauceSpacing.extraSmall,
                        interactionSource = interactions,
                        showSpecularHighlight = false,
                        surfaceColor = if (opaque) tint else tint.copy(alpha = PhotoEdgeOpacity),
                        overPhoto = true,
                    )
                    .then(shade)
                    .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.small),
                style = MaterialTheme.typography.titleSmall,
                color = label,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ClubTrainingPreview(training: Training, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = training.clubAccent.clubColors()
    if (training.imageUrl.isNotBlank()) {
        ClubPhotoPreview(training.type, training.imageUrl, false, accent, training.discipline.coverAlignment, modifier, onClick)
        return
    }
    val colors = SauceTheme.colors
    SauceClickTarget(
        onClick, modifier.width(previewWidth(false)), shape = SauceShapes.card, onClickLabel = "Подробнее о направлении",
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = previewHeight(false)).clip(SauceShapes.card).background(lerp(colors.surface, accent.container, .64f))
                .trackPattern(accent).padding(SauceSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        ) {
            ClubSportIcon(training)
            Column(
                Modifier.fillMaxWidth().heightIn(min = previewCaptionHeight(1)),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall, Alignment.CenterVertically),
            ) {
                Text(
                    training.type, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (training.htmlDescription.isNotBlank()) {
                    HtmlText(
                        text = training.htmlDescription, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, color = colors.textSecondary, showImages = false, showLinks = false,
                    )
                }
            }
        }
    }
}

/** A few lanes in the empty corner, clipped to the card and clear of the caption. */
private fun Modifier.trackPattern(accent: ClubAccentColors) = drawWithCache {
    val center = Offset(size.width, -10.dp.toPx())
    val stroke = Stroke(width = 1.5.dp.toPx())
    val lane = Brush.verticalGradient(
        listOf(accent.content.copy(alpha = .22f), accent.content.copy(alpha = 0f)), endY = 64.dp.toPx(),
    )
    onDrawBehind {
        repeat(5) { drawCircle(lane, (44 + it * 8).dp.toPx(), center, style = stroke) }
    }
}

@Composable
internal fun ClubTrainerPreview(trainer: Trainer, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = trainer.clubAccent.clubColors()
    if (trainer.imageUrl.isNotBlank()) {
        val name = listOf(trainer.name, trainer.surname).map(String::trim).filter(String::isNotEmpty).joinToString("\n")
        ClubPhotoPreview(name, trainer.imageUrl, true, accent, Alignment.TopCenter, modifier, onClick)
        return
    }
    val colors = SauceTheme.colors
    SauceClickTarget(
        onClick, modifier.width(previewWidth(true)), shape = SauceShapes.card, onClickLabel = "Подробнее о тренере",
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            val height = previewHeight(true) - previewCaptionHeight(2) - SauceSpacing.small
            Box(Modifier.fillMaxWidth().height(height).background(accent.container, SauceShapes.card), contentAlignment = Alignment.Center) {
                Text(
                    listOf(trainer.name, trainer.surname).joinToString("") { it.trim().take(1) }.uppercase(),
                    style = MaterialTheme.typography.headlineMedium, color = accent.content,
                )
            }
            Column(
                Modifier.padding(horizontal = SauceSpacing.extraSmall).heightIn(min = previewCaptionHeight(2)),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
            ) {
                Text(
                    trainer.fullName(), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (trainer.kindOfSports.isNotEmpty()) {
                    Text(
                        trainer.kindOfSports.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ClubDashboardLoading() {
    SauceSkeletonGroup(contentDescription = "Загрузка клуба") {
        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
            for (trainer in listOf(false, true)) {
                Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                    Box(
                        Modifier.padding(horizontal = ClubGutter).height(SauceSizes.touchTarget),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        SauceSkeletonLine(MaterialTheme.typography.titleMedium, Modifier.fillMaxWidth(if (trainer) .4f else .65f))
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ClubGutter),
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                        userScrollEnabled = false,
                    ) {
                        items(5) {
                            SauceSkeleton(
                                Modifier.size(width = previewWidth(trainer), height = previewHeight(trainer)),
                                SauceShapes.card,
                            )
                        }
                    }
                }
            }
        }
    }
}
