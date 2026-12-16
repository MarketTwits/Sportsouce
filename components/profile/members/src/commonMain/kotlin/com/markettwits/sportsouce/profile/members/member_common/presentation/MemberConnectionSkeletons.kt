package com.markettwits.sportsouce.profile.members.member_common.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.components.progress.sauceSkeletonLineHeight
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing

internal enum class ConnectionLayout { Candidate, Request, Access }

@Composable
internal fun MemberConnectionSkeletons(layout: ConnectionLayout) {
    val type = MaterialTheme.typography
    val isCandidate = layout == ConnectionLayout.Candidate
    SauceSkeletonGroup(contentDescription = if (isCandidate) "Поиск участников" else "Загрузка связей") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            SauceSkeletonLine(type.titleMedium, Modifier.fillMaxWidth(if (isCandidate) .65f else .49f))
            repeat(2) {
                OnBackgroundCard {
                    Column(Modifier.fillMaxWidth().padding(SauceSpacing.large),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                        SauceSkeletonLine(type.titleMedium, Modifier.fillMaxWidth(.7f))
                        if (layout == ConnectionLayout.Request) {
                            SauceSkeletonLine(type.bodyMedium, Modifier.fillMaxWidth(.9f))
                        } else {
                            SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.52f))
                        }
                        SauceSkeleton(Modifier.fillMaxWidth(.58f).height(sauceSkeletonLineHeight(type.labelMedium) + 10.dp))
                        when (layout) {
                            ConnectionLayout.Candidate -> {
                                SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.8f))
                                ActionSkeleton()
                            }
                            ConnectionLayout.Request -> {
                                ActionSkeleton()
                                ActionSkeleton()
                            }
                            ConnectionLayout.Access -> {
                                SauceSkeletonLine(type.bodyMedium, Modifier.fillMaxWidth(.9f))
                                SauceSkeleton(Modifier.fillMaxWidth().height(SauceSizes.fieldMinHeight), SauceShapes.field)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                                    Column(Modifier.weight(1f)) {
                                        SauceSkeletonLine(type.bodyMedium, Modifier.fillMaxWidth(.84f))
                                        SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth())
                                        SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.72f))
                                    }
                                    SauceSkeleton(Modifier.size(SauceSizes.touchTarget, SauceSpacing.section), SauceShapes.button)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionSkeleton() {
    SauceSkeleton(Modifier.fillMaxWidth().height(SauceSizes.touchTarget), SauceShapes.button)
}
