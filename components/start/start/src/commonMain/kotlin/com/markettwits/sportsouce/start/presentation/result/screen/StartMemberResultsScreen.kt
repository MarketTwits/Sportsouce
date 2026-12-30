package com.markettwits.sportsouce.start.presentation.result.screen

import com.markettwits.sportsouce.start.presentation.result.store.StartMemberResultsStore
import com.markettwits.sportsouce.start.presentation.result.model.match
import com.markettwits.sportsouce.start.presentation.result.model.poster
import com.markettwits.sportsouce.profile.results.domain.poster
import com.markettwits.sportsouce.profile.results.domain.ResultPoster
import com.markettwits.sportsouce.profile.results.presentation.screen.ResultPosterSheet
import com.markettwits.sportsouce.start.presentation.result.components.FindResultContent
import com.markettwits.sportsouce.start.presentation.result.components.getActiveFiltersCount
import com.markettwits.core_ui.items.theme.SauceTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.paging.compose.collectAsLazyPagingItems
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffold
import com.markettwits.core_ui.items.components.toolbar.ScrollStrategy
import com.markettwits.core_ui.items.components.toolbar.rememberCollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.window.currentWindowSizeClass
import com.markettwits.sportsouce.start.presentation.result.component.StartMemberResultsComponent
import com.markettwits.sportsouce.start.presentation.result.components.MemberResultDetailed
import com.markettwits.sportsouce.start.presentation.result.components.StartMemberMemberResultsTopbar
import com.markettwits.sportsouce.start.presentation.result.components.StartMemberResultsItemsContentPaging
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

@Composable
fun StartMemberResultsScreen(component: StartMemberResultsComponent) {

    val state by component.state.collectAsState()
    val pagingItems = state.membersItems.collectAsLazyPagingItems()

    var currentMemberResult by remember { mutableStateOf<MemberResult?>(null) }
    var finding by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var sharing by remember { mutableStateOf<ResultPoster?>(null) }
    val mine = remember(state.protocol, state.personal) { state.personal.match(state.protocol) }
    val rows = remember(state.protocol, mine) {
        if (mine.isEmpty()) state.protocol else state.protocol.map { row ->
            val place = mine[row.id]?.place
            if (place != null && place > 0) row.copy(place = place) else row
        }
    }
    val protocol = remember(rows) { rows.associateBy { it.id } }
    val toolbarState = rememberCollapsingToolbarScaffoldState()

    fun find(row: MemberResult) {
        selected = row.id
        currentMemberResult = row
        finding = false
        component.obtainEvent(StartMemberResultsStore.Intent.FindResult(row.bodyNumber.ifBlank { row.name }))
    }

    CollapsingToolbarScaffold(
        modifier = Modifier
            .background(SauceTheme.colors.background)
            .fillMaxSize(),
        scrollStrategy = ScrollStrategy.EnterAlwaysCollapsed,
        state = toolbarState,
        toolbar = {
            StartMemberMemberResultsTopbar(
                state = state,
                windowSizeClass = currentWindowSizeClass(),
                onIntent = component::obtainEvent,
                component = component
            )
        }
    ) {
        StartMemberResultsItemsContentPaging(
            totalCount = state.totalCount,
            items = pagingItems,
            filtered = state.filterState.searchQuery.isNotBlank() || getActiveFiltersCount(state.filterState) > 0,
            protocol = protocol,
            mine = mine.keys,
            selected = selected,
            onFind = if (protocol.isEmpty()) null else ({
                val own = mine.keys.singleOrNull()?.let(protocol::get)
                if (own != null) find(own) else finding = true
            }),
            onClickMemberResult = { currentMemberResult = it },
        )
    }

    val member = currentMemberResult
    val poster = sharing
    when {
        poster != null -> ResultPosterSheet(poster) { sharing = null }
        finding -> DefaultModalBottomSheet(dragHandle = {}, onDismissRequest = { finding = false }) {
            FindResultContent(rows, mine.keys, state.personal.surname, onDismiss = { finding = false }, select = ::find)
        }
        member != null -> DefaultModalBottomSheet(title = "Результат участника", onDismissRequest = { currentMemberResult = null }) {
            val row = protocol[member.id]?.takeIf { it.result == member.result && it.bodyNumber == member.bodyNumber } ?: member
            val personal = mine[row.id]?.poster(state.personal.categories)
            MemberResultDetailed(
                memberResult = row,
                personal = personal,
                onBackClick = { currentMemberResult = null },
                onShare = { sharing = row.poster(state.event, personal) },
            )
        }
    }
}
