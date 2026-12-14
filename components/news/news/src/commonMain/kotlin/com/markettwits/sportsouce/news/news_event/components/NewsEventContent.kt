package com.markettwits.sportsouce.news.news_event.components

import com.markettwits.core_ui.items.image.CoverBackdrop
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.markettwits.core_ui.items.text.readingHtml
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.news.common.model.NewsItem

@Composable
internal fun NewsEventContent(news: NewsItem, modifier: Modifier = Modifier) {
    var isFullImage by remember(news.imageUrl) { mutableStateOf(false) }
    val imageAnchor = remember(news.imageUrl) { PhotoTransitionAnchor() }
    if (isFullImage) {
        FullImageScreen(image = news.imageUrl, transitionAnchor = imageAnchor) { isFullImage = false }
    }
    Column(
        modifier.fillMaxWidth().sauceVerticalScroll(rememberScrollState()).padding(bottom = SauceSpacing.large),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
    ) {
        if (news.imageUrl.isNotBlank()) {
            CoverBackdrop(news.imageUrl) { tint, onColor ->
                val background = SauceTheme.colors.background
                Box(Modifier.fillMaxWidth().drawWithCache {
                    val brush = Brush.verticalGradient(0f to tint.value, .45f to tint.value, 1f to background)
                    onDrawBehind { drawRect(brush) }
                }.padding(horizontal = SauceSpacing.large).padding(top = SauceSpacing.large)) {
                    NewsEventMainImage(
                        imageUrl = news.imageUrl,
                        transitionAnchor = imageAnchor,
                        onCoverColor = onColor,
                        onClickImage = { isFullImage = true },
                    )
                }
            }
        }
        Column(
            if (news.imageUrl.isBlank()) Modifier.padding(horizontal = SauceSpacing.large).padding(top = SauceSpacing.large)
            else Modifier.padding(horizontal = SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        ) {
            NewsEventBadgeTags(news)
            Text(news.title, style = MaterialTheme.typography.headlineSmall, color = SauceTheme.colors.textPrimary)
        }
        val body = remember(news) { news.articleBody() }
        if (body.isNotBlank()) {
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
