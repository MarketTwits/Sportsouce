package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.progress.sauceSkeletonLineHeight
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing

@Composable
fun NewsFeedItemShimmer(modifier: Modifier = Modifier) {
    OnBackgroundCard(modifier, shape = SauceShapes.field) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val layout = NewsCardLayout(maxWidth)
            val type = MaterialTheme.typography
            val title = type.bodyMedium.copy(fontSize = layout.titleFontSize, fontWeight = type.headlineSmall.fontWeight)
            val body = type.bodyMedium.copy(fontSize = layout.bodyFontSize, lineHeight = layout.bodyLineHeight)
            val badge = type.bodyMedium.copy(fontSize = layout.badgeFontSize, fontWeight = type.headlineSmall.fontWeight)
            Column {
                Box {
                    SauceSkeleton(Modifier.fillMaxWidth().aspectRatio(layout.imageRatio), RectangleShape)
                    SauceSkeleton(
                        Modifier.padding(layout.badgePadding).fillMaxWidth(.32f)
                            .height(sauceSkeletonLineHeight(badge) + SauceSpacing.large),
                        SauceShapes.field,
                    )
                }
                Column(Modifier.fillMaxWidth().padding(layout.textPadding)) {
                    SauceSkeletonLine(title, Modifier.fillMaxWidth(.95f))
                    SauceSkeletonLine(title, Modifier.fillMaxWidth(.68f))
                    Column(Modifier.padding(top = 6.dp).heightIn(max = 35.dp)) {
                        SauceSkeletonLine(body, Modifier.fillMaxWidth())
                        SauceSkeletonLine(body, Modifier.fillMaxWidth(.8f))
                    }
                    SauceSkeletonLine(type.bodyMedium.copy(fontSize = layout.bodyFontSize),
                        Modifier.padding(top = 10.dp).fillMaxWidth(.34f))
                }
            }
        }
    }
}
