package com.markettwits.sportsouce.news.news_event.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.divider.BaseDivider
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.image.CoverBackdrop
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.text.readingHtml
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.news.common.model.NewsItem

@Composable
internal fun NewsEventContent(
    news: NewsItem,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    coverInset: Dp = 0.dp,
    headlineModifier: Modifier = Modifier,
) {
    var isFullImage by remember(news.imageUrl) { mutableStateOf(false) }
    val imageAnchor = remember(news.imageUrl) { PhotoTransitionAnchor() }
    if (isFullImage) {
        FullImageScreen(image = news.imageUrl, transitionAnchor = imageAnchor) { isFullImage = false }
    }
    Column(
        modifier.fillMaxWidth().sauceVerticalScroll(scroll).padding(bottom = SauceSpacing.large),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
    ) {
        val hasCover = news.imageUrl.isNotBlank()
        CoverBackdrop(news.imageUrl) { tint, onColor ->
            val background = SauceTheme.colors.background
            val ambient = if (hasCover) Modifier.drawWithCache {
                val brush = Brush.verticalGradient(
                    0f to tint.value, .45f to tint.value, 1f to background,
                    startY = coverInset.toPx(),
                )
                onDrawBehind { drawRect(brush) }
            } else Modifier
            Column(
                modifier = Modifier.fillMaxWidth().then(ambient)
                    .padding(horizontal = SauceSpacing.large).padding(top = coverInset + SauceSpacing.large),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    Text(
                        text = news.title,
                        modifier = headlineModifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        color = SauceTheme.colors.textPrimary,
                    )
                    NewsEventBadgeTags(news)
                }
                if (hasCover) {
                    NewsEventMainImage(
                        imageUrl = news.imageUrl,
                        transitionAnchor = imageAnchor,
                        onCoverColor = onColor,
                        onClickImage = { isFullImage = true },
                    )
                }
            }
        }
        val body = remember(news) { news.articleBody() }
        if (body.isNotBlank()) {
            if (!hasCover) BaseDivider(Modifier.padding(horizontal = SauceSpacing.large))
            HtmlText(
                modifier = Modifier.padding(horizontal = SauceSpacing.large),
                text = remember(body) { body.readingHtml() },
                style = MaterialTheme.typography.bodyLarge,
                color = SauceTheme.colors.textPrimary,
                selectable = true,
            )
        }
    }
}
