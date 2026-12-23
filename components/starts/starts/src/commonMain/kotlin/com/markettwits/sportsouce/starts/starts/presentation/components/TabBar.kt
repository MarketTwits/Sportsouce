package com.markettwits.sportsouce.starts.starts.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.selection.SaucePagerTabs
import com.markettwits.core_ui.items.components.topbar.SauceTopBarSection
import com.markettwits.sportsouce.starts.starts.domain.StartsRepository

// Keep the existing repository page ids independent of their visual order.
private val pages = listOf(
    StartsRepository.PERSONAL_PAGE to "Моя вкладка",
    0 to "Главная",
    StartsRepository.DEFAULT_STARTS_PAGE to "Ближайшие",
    2 to "Прошедшие",
    3 to "Анонсы",
)

private val pageLabels = pages.map { it.second }

@Composable
internal fun TabBar(
    onPageChanged: (Int) -> Unit,
    content: @Composable ((page: Int, topContentPadding: Dp) -> Unit),
) {
    val pagerState = rememberPagerState(
        pageCount = pages::size,
        initialPage = pages.indexOfFirst { it.first == StartsRepository.DEFAULT_STARTS_PAGE },
    )
    val density = LocalDensity.current
    var tabBarHeight by remember { mutableStateOf(56.dp) }

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            modifier = Modifier.fillMaxSize(),
            state = pagerState,
        ) { page ->
            content(pages[page].first, tabBarHeight)
        }

        SauceTopBarSection(Modifier.align(Alignment.TopCenter), floating = true) {
            SaucePagerTabs(
                labels = pageLabels,
                pagerState = pagerState,
                modifier = Modifier.testTag("starts_tabs").onSizeChanged {
                    if (it.height > 0) tabBarHeight = with(density) { it.height.toDp() }
                },
            )
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pages[pagerState.currentPage].first)
    }
}
