package com.markettwits.sportsouce.profile.registrations.presentation.list.screen

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.platform.LocalDensity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.sportsouce.profile.registrations.presentation.detail.components.start.RegistrationCardSkeleton
import com.markettwits.core_ui.items.components.selection.SauceFloatingTabsBox
import com.markettwits.core_ui.items.components.selection.SauceGlassTabs
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffold
import com.markettwits.core_ui.items.components.toolbar.ScrollStrategy
import com.markettwits.core_ui.items.components.toolbar.rememberCollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.profile.registrations.presentation.list.component.RegistrationsComponent
import com.markettwits.sportsouce.profile.registrations.presentation.list.components.filter.RegistrationsFilterDialog
import com.markettwits.sportsouce.profile.registrations.presentation.list.components.starts.RegistrationsStart
import com.markettwits.sportsouce.profile.registrations.presentation.list.components.toolbar.RegistrationsToolbar
import com.markettwits.sportsouce.profile.registrations.presentation.list.store.RegistrationsStore
import com.markettwits.sportsouce.profile.registrations.presentation.management.*
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent.Intent
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationManagementComponent.Sheet

@Composable
fun MyRegistrationsScreen(component: RegistrationsComponent) {
    val state by component.value.collectAsState()
    val management = component.management
    val managementState = management?.state?.collectAsState()?.value
    val refunded = managementState?.refundedOrderIds.orEmpty()
    val snackbar = remember { SnackbarHostState() }
    var external by rememberSaveable { mutableStateOf(false) }
    val siteScroll = rememberLazyGridState()
    val externalScroll = rememberLazyGridState()
    var owner by rememberSaveable { mutableStateOf(RegistrationOwner.All) }
    val selectedOwner = owner.takeIf { state.sharedUser != null }
    val activeOwner = selectedOwner?.takeUnless { it == RegistrationOwner.All }
    val selectedFilters = state.filter.filter { it.checked }
    val activeFilterCount = selectedFilters.size + if (activeOwner != null) 1 else 0
    val resetAllFilters: () -> Unit = {
        selectedFilters.forEach(component::toggleFilter)
        owner = RegistrationOwner.All
    }
    val onFindRegistrations = management?.let { manager ->
        { manager.accept(Intent.Open(Sheet.Find)) }
    }

    val orders = remember(state.filtered, state.sharedUser, activeOwner, refunded) {
        val filtered = if (activeOwner == null) state.filtered else state.filtered.filter { order ->
            order.members.any { member ->
                member.id != null && member.isCurrentUser(state.sharedUser) == (activeOwner == RegistrationOwner.Mine)
            }
        }
        filtered.map { if (it.id in refunded) it.copy(isRefunded = true) else it }
    }

    Box(Modifier.fillMaxSize()) {
        CollapsingToolbarScaffold(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            state = rememberCollapsingToolbarScaffoldState(),
            scrollStrategy = ScrollStrategy.EnterAlwaysCollapsed,
            toolbar = {
                RegistrationsToolbar(component = component, activeFilters = activeFilterCount, showFilters = !external)
            },
        ) {
            @Composable
            fun RegistrationsBody(topContentPadding: Dp) {
                AdaptivePane {
                    key(external) {
                        if (external && management != null) {
                            val data = requireNotNull(managementState)
                            LaunchedEffect(management) { management.accept(Intent.ExternalList()) }
                            PullToRefreshScreen(
                                isRefreshing = data.externalRefreshing,
                                indicatorCenterY = if (topContentPadding > 0.dp) topContentPadding + 24.dp else null,
                                onRefresh = { management.accept(Intent.ExternalList(refresh = true)) },
                            ) {
                                ExternalRegistrationList(data, externalScroll, topContentPadding = topContentPadding, onIntent = management::accept)
                            }
                        } else {
                            PullToRefreshScreen(
                                isRefreshing = state.isRefreshing,
                                indicatorCenterY = if (topContentPadding > 0.dp) topContentPadding + 24.dp else null,
                                onRefresh = {
                                    management?.accept(Intent.ReloadPreviews)
                                    component.obtainEvent(RegistrationsStore.Intent.LoadData)
                                },
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    when {
                                        state.base.isEmpty() && state.isLoading && state.exception == null -> {
                                            SauceSkeletonGroup(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(top = topContentPadding),
                                                contentDescription = "Загрузка регистраций",
                                            ) {
                                                SauceLazyVerticalGrid(
                                                    columns = GridCells.Adaptive(320.dp * LocalDensity.current.fontScale),
                                                    contentPadding = PaddingValues(SauceSpacing.large),
                                                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                                                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                                                    userScrollEnabled = false,
                                                ) {
                                                    items(4) { RegistrationCardSkeleton() }
                                                }
                                            }
                                        }

                                        state.exception != null && state.base.isEmpty() -> {
                                            state.exception?.SauceErrorScreen(
                                                modifier = Modifier.padding(top = topContentPadding),
                                                onClickRetry = { component.obtainEvent(RegistrationsStore.Intent.LoadData) },
                                            )
                                        }

                                        state.isSuccess || state.base.isNotEmpty() -> {
                                            Column(Modifier.fillMaxSize()) {
                                                state.exception?.let { refreshError ->
                                                    refreshError.SauceErrorNotice(
                                                        modifier = Modifier.padding(
                                                            top = topContentPadding + SauceSpacing.small,
                                                            start = SauceSpacing.large,
                                                            end = SauceSpacing.large,
                                                        ),
                                                        title = "Не удалось обновить регистрации",
                                                        onClickRetry = { component.obtainEvent(RegistrationsStore.Intent.LoadData) },
                                                        compact = true,
                                                    )
                                                }

                                                RegistrationsStart(
                                                    modifier = Modifier.fillMaxSize(),
                                                    gridState = siteScroll,
                                                    topContentPadding = if (state.exception != null) SauceSpacing.extraSmall else topContentPadding,
                                                    withoutFilterStarts = state.base,
                                                    withFilterStarts = orders,
                                                    filter = state.filter,
                                                    ownerFiltered = activeOwner != null,
                                                    user = state.sharedUser,
                                                    orderExtras = management?.let { manager ->
                                                        { order ->
                                                            RegistrationOptionPreview(order, manager)
                                                            RegistrationCardActions(order, manager)
                                                        }
                                                    },
                                                    onResetFilters = resetAllFilters.takeIf { activeFilterCount > 0 },
                                                    onFindRegistrations = onFindRegistrations,
                                                    onClick = { component.obtainEvent(RegistrationsStore.Intent.OnClickItem(it)) },
                                                    header = onFindRegistrations?.let { find ->
                                                        {
                                                            SauceButton(
                                                                "Найти мои регистрации",
                                                                variant = SauceButtonVariant.Soft,
                                                                onClick = find,
                                                            )
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (management != null) {
                SauceFloatingTabsBox(
                    tabs = {
                        SauceGlassTabs(
                            labels = listOf("На сайте", "Внешние"),
                            selectedIndex = if (external) 1 else 0,
                            onSelected = { external = it == 1 },
                            compact = true,
                        )
                    },
                ) { topContentPadding ->
                    RegistrationsBody(topContentPadding)
                }
            } else {
                RegistrationsBody(0.dp)
            }
        }
        RegistrationsFilterDialog(
            component = component,
            paymentFilters = state.filter,
            selectedOwner = selectedOwner,
            onSelectOwner = { owner = it },
            onReset = resetAllFilters,
        )
        SauceSnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        if (management != null) RegistrationManagementFeedback(management, snackbar)
    }
}
