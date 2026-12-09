package com.markettwits.sportsouce.starts.starts.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.selection.SaucePagerTabs
import com.markettwits.core_ui.items.components.topbar.SauceTopBarSection

@Composable
internal fun TabBar(
    onPageChanged: (Int) -> Unit,
    content: @Composable ((page: Int, topContentPadding: Dp) -> Unit),
) {
    val pages = listOf("Главная", "Ближайшие", "Прошедшие", "Анонсы")
    val pagerState = rememberPagerState(pageCount = pages::size, initialPage = 1)
    val density = LocalDensity.current
    var tabBarHeight by remember { mutableStateOf(56.dp) }

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            modifier = Modifier.fillMaxSize(),
            state = pagerState,
        ) { page ->
            content(page, tabBarHeight)
        }

        SauceTopBarSection(Modifier.align(Alignment.TopCenter), floating = true) {
            SaucePagerTabs(
                labels = pages,
                pagerState = pagerState,
                modifier = Modifier.onSizeChanged {
                    if (it.height > 0) tabBarHeight = with(density) { it.height.toDp() }
                },
            )
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }
}
