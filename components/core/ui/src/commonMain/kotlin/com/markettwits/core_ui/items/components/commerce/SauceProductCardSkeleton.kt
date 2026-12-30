package com.markettwits.core_ui.items.components.commerce

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing

@Composable
fun SauceProductCardSkeleton(modifier: Modifier = Modifier) {
    OnBackgroundCard(modifier, shape = SauceShapes.field) {
        Column(Modifier.padding(SauceSpacing.small), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            SauceSkeleton(Modifier.padding(bottom = SauceSpacing.extraSmall).fillMaxWidth().aspectRatio(.9f))
            Column {
                repeat(productLabelLines() - 1) {
                    SauceSkeletonLine(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(.96f))
                }
                SauceSkeletonLine(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(.7f))
            }
            SauceSkeletonLine(MaterialTheme.typography.titleSmall, Modifier.fillMaxWidth(.5f))
        }
    }
}
