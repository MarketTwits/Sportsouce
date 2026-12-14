package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.progress.SauceLinearProgressIndicator
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.domain.ReviewCriterionScore
import com.markettwits.sportsouce.start.domain.StartItem
import kotlin.math.roundToInt

@Composable
fun StartReviewPanel(modifier: Modifier = Modifier, reviewState: StartItem.ReviewState) {
    val scores = (reviewState as? StartItem.ReviewState.Rated)?.scores ?: return
    StartContentBasePanel(modifier, label = "Рейтинг", icon = Icons.Outlined.StarOutline) {
        RatedReviewContent(scores)
    }
}

@Composable
private fun RatedReviewContent(scores: StartItem.ReviewScores) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val summary: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                scores.review?.let {
                    Text("${it.asRatingText()} из ${scores.scale}", Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = SauceTheme.colors.textPrimary, textAlign = TextAlign.Center)
                    RatingStars((it / scores.scale).toFloat())
                }
                Text(scores.count?.asReviewCount() ?: "Средняя оценка", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall,
                    color = SauceTheme.colors.textMuted, textAlign = TextAlign.Center)
            }
        }
        val metrics: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                scores.criteria.forEach { ReviewMetricRow(it, scores.scale) }
            }
        }
        val hasSummary = scores.review != null || scores.count != null
        if (!hasSummary) {
            metrics(Modifier.fillMaxWidth())
        } else if (scores.criteria.isEmpty()) {
            summary(Modifier.fillMaxWidth())
        } else if (maxWidth >= 440.dp * LocalDensity.current.fontScale) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraLarge)) {
                summary(Modifier.width(148.dp))
                metrics(Modifier.weight(1f))
            }
        } else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
            summary(Modifier.fillMaxWidth())
            HorizontalDivider(color = SauceTheme.colors.border)
            metrics(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ReviewMetricRow(criterion: ReviewCriterionScore, scale: Int) {
    SauceLinearProgressIndicator(
        label = criterion.title,
        progress = (criterion.score / scale).toFloat(),
        valueLabel = "${criterion.score.asRatingText()}/$scale",
    )
}

@Composable
private fun RatingStars(progress: Float) {
    val starSize = SauceSizes.icon - SauceSpacing.extraSmall
    Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        repeat(5) { index ->
            val portion = (progress * 5 - index).coerceIn(0f, 1f)
            Box(Modifier.size(starSize)) {
                Icon(Icons.Filled.Star, null, Modifier.matchParentSize(), tint = SauceTheme.colors.border)
                if (portion > 0f) Icon(Icons.Filled.Star, null,
                    Modifier.matchParentSize().drawWithContent { clipRect(right = size.width * portion) { this@drawWithContent.drawContent() } },
                    tint = SauceTheme.colors.action)
            }
        }
    }
}

internal fun Double.asRatingText(): String {
    val hundredths = (this * 100).roundToInt()
    val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
    return if (fraction.isEmpty()) "${hundredths / 100}" else "${hundredths / 100},$fraction"
}

private fun Int.asReviewCount(): String = "$this " + when {
    this % 100 in 11..14 -> "отзывов"
    this % 10 == 1 -> "отзыв"
    this % 10 in 2..4 -> "отзыва"
    else -> "отзывов"
}
