package com.markettwits.sportsouce.news.news_list.components


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.markettwits.sportsouce.news.news_event.components.articleBody
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.news.common.model.NewsItem

@Composable
fun NewsFeedItemCard(
    modifier: Modifier = Modifier,
    newsInfo: NewsItem,
    badgeText: String,
    onClick: (NewsItem) -> Unit,
) {
    OnBackgroundCard(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = SauceTheme.colors.surface
        ),
        shape = SauceShapes.field,
        onClick = { onClick(newsInfo) },
    ) {
        val badgeColor = resolveNewsCategoryColor(badgeText)
        val badgeTextColor = categoryBadgeTextColor(badgeColor)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val layout = NewsCardLayout(maxWidth)

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    SauceCoverImage(
                        url = newsInfo.imageUrl,
                        contentDescription = newsInfo.title,
                        modifier = Modifier.fillMaxWidth().aspectRatio(layout.imageRatio),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(layout.badgePadding)
                            .clip(RoundedCornerShape(14.dp))
                            .background(badgeColor.copy(alpha = 0.8f))
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            text = badgeText,
                            color = badgeTextColor,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
                            fontSize = layout.badgeFontSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(layout.textPadding)
                ) {
                    Text(
                        text = newsInfo.title,
                        color = SauceTheme.colors.textPrimary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
                        fontSize = layout.titleFontSize,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val preview = remember(newsInfo) { newsInfo.articleBody() }
                    if (preview.isNotBlank()) {
                        HtmlText(
                            modifier = Modifier.padding(top = 6.dp),
                            maxLines = 2,
                            showLinks = false,
                            useHtmlFontWeight = false,
                            text = preview,
                            color = SauceTheme.colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = layout.bodyFontSize,
                            lineHeight = layout.bodyLineHeight,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    NewsCardTags(
                        modifier = Modifier.padding(top = 8.dp),
                        hashtags = newsInfo.hashtags
                    )
                    Text(
                        modifier = Modifier.padding(top = 10.dp),
                        text = newsInfo.createData,
                        color = SauceTheme.colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = layout.bodyFontSize
                    )
                }
            }
        }
    }
}

internal class NewsCardLayout(width: Dp) {
    private val compact = width < 360.dp
    private val tiny = width < 220.dp
    val imageRatio = if (tiny) 1.2f else 1.5f
    val titleFontSize = if (tiny) 13.sp else if (compact) 14.sp else 15.sp
    val bodyFontSize = if (tiny) 11.sp else 12.sp
    val bodyLineHeight = if (tiny) 14.sp else 16.sp
    val badgeFontSize = if (tiny) 12.sp else 13.sp
    val badgePadding = if (compact) 10.dp else 12.dp
    val textPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
}
