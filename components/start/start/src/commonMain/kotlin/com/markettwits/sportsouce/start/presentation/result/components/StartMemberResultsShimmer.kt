package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.sportsouce.start.presentation.common.components.StartListSkeleton

@Composable
fun StartMemberResultsShimmer(modifier: Modifier = Modifier, showCount: Boolean = false) {
    StartListSkeleton(modifier, "Загрузка результатов", showCount) { ResultCardShimmer() }
}
