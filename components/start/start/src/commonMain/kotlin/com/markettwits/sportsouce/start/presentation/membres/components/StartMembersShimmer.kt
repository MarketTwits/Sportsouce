package com.markettwits.sportsouce.start.presentation.membres.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.sportsouce.start.presentation.common.components.StartListSkeleton

@Composable
fun StartMembersShimmer(modifier: Modifier = Modifier, showCount: Boolean = false) {
    StartListSkeleton(modifier, "Загрузка участников", showCount) { StartMemberCardShimmer() }
}
