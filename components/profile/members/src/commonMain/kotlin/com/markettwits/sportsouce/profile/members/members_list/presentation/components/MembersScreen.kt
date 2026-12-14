package com.markettwits.sportsouce.profile.members.members_list.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.buttons.*
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.selection.SauceFloatingTabsBox
import com.markettwits.core_ui.items.components.selection.SaucePagerTabs
import com.markettwits.core_ui.items.components.topbar.*
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.profile.members.members_list.presentation.component.MembersListComponent
import com.markettwits.sportsouce.profile.members.members_list.presentation.components.components.*
import com.markettwits.sportsouce.profile.members.members_list.presentation.store.store.MembersListStore

@Composable
fun MembersScreen(component: MembersListComponent) {
    val state by component.state.collectAsState()
    var adding by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { 3 })
    val refresh = { component.obtainEvent(MembersListStore.Intent.Retry) }
    val pending = state.team?.incoming.orEmpty().count { it.status == "pending" }
    val inheritedBottomPadding = LocalScrollContentBottomPadding.current
    SauceScaffold(topBar = {
        TopBarWithClip(title = "Мои участники") { component.obtainEvent(MembersListStore.Intent.GoBack) }
    }) { padding ->
        CompositionLocalProvider(
            LocalScrollContentBottomPadding provides inheritedBottomPadding + padding.calculateBottomPadding(),
        ) {
            SauceFloatingTabsBox(
                modifier = Modifier.fillMaxSize(),
                topBarPadding = padding.calculateTopPadding(),
                tabs = {
                    SaucePagerTabs(
                        labels = listOf("Участники", if (pending > 0) "Запросы ($pending)" else "Запросы", "Доступ"),
                        pagerState = pagerState,
                        compact = true,
                    )
                },
            ) { topContentPadding ->
                AdaptivePane {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), key = { it }) { page ->
                        when {
                            page != 0 -> MemberTeamContent(
                                state = state,
                                requests = page == 1,
                                topContentPadding = topContentPadding,
                                onRefresh = refresh,
                                onIntent = component::obtainEvent,
                            )
                            state.isSuccess -> MembersList(
                                modifier = Modifier.fillMaxSize(),
                                items = state.members,
                                isRefreshing = state.isLoading,
                                topContentPadding = topContentPadding,
                                team = state.team,
                                teamError = state.teamError,
                                refreshError = state.error?.takeUnless { state.isLoading }?.mapToString(),
                                onRefresh = refresh,
                                teamBusy = state.actingTeamKey != null || state.teamLoading,
                                pendingTrustedUsers = state.trustedChangesAwaitingRefresh,
                                onTeamIntent = component::obtainEvent,
                                onClick = { component.obtainEvent(MembersListStore.Intent.OnClickMember(it)) },
                                onClickAddMember = { adding = true },
                            )
                            state.error != null && !state.isLoading -> state.error?.SauceErrorScreen(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = topContentPadding, bottom = padding.calculateBottomPadding()),
                                onClickRetry = refresh,
                            )
                            else -> MembersLoadingContent(topContentPadding = topContentPadding)
                        }
                    }
                }
            }
        }
    }
    if (adding) DefaultModalBottomSheet(title = "Добавить участника", onDismissRequest = { adding = false }) {
        Column(Modifier.padding(SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            SauceButton("Найти на сайте", onClick = {
                adding = false; component.obtainEvent(MembersListStore.Intent.OnClickSearchMember)
            })
            SauceButton("Добавить без аккаунта", variant = SauceButtonVariant.Outlined, onClick = {
                adding = false; component.obtainEvent(MembersListStore.Intent.OnClickAddMember)
            })
        }
    }
}
