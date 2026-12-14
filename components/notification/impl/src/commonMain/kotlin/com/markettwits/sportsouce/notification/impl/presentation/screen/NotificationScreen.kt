package com.markettwits.sportsouce.notification.impl.presentation.screen

import com.markettwits.core_ui.items.components.progress.rememberSauceSkeletonModifier
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.sportsouce.auth.flow.api.root.RootAuthFlowScreen
import com.markettwits.sportsouce.notification.api.NotificationComponent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.*
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.markettwits.core_ui.items.components.buttons.*
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.selection.SauceFloatingTabsBox
import com.markettwits.core_ui.items.components.selection.SaucePagerTabs
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.snackbar.*
import com.markettwits.core_ui.items.components.topbar.*
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.sportsouce.starts.common.presentation.startStatusTone
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.notification.impl.domain.*
import com.markettwits.sportsouce.notification.api.model.*
import com.markettwits.sportsouce.notification.api.store.NotificationStore.*
import com.markettwits.sportsouce.notification.api.store.NotificationStore.State
import kotlinx.coroutines.flow.map
import kotlinx.datetime.*
import kotlin.time.Instant
import com.markettwits.core_ui.items.extensions.showSauceSnackbar

@Composable
fun NotificationScreen(component: NotificationComponent) {
    val auth by component.authSlot.subscribeAsState()
    val state by component.state.collectAsState()
    if (auth.child != null) RootAuthFlowScreen(auth.child!!.instance)
    else NotificationInboxScreen(state, component::obtainEvent)
}

@Composable
internal fun NotificationInboxScreen(state: State, event: (Intent) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSauceSnackbar(it, tone = SauceSnackbarTone.Error, duration = SnackbarDuration.Short)
            event(Intent.MessageShown)
        }
    }
    val inheritedBottomPadding = LocalScrollContentBottomPadding.current
    SauceScaffold(
        topBar = { TopBarWithClip(title = "Уведомления", goBack = { event(Intent.Back) }) },
        snackbarHost = { SauceSnackbarHost(snackbar) },
    ) { padding ->
        val topPadding = PaddingValues(top = padding.calculateTopPadding())
        CompositionLocalProvider(
            LocalScrollContentBottomPadding provides inheritedBottomPadding + padding.calculateBottomPadding(),
        ) {
            Box(Modifier.fillMaxSize().consumeWindowInsets(topPadding)) {
                NotificationContent(state, event, topBarPadding = padding.calculateTopPadding())
            }
        }
    }
}

@Composable
internal fun NotificationContent(state: State, event: (Intent) -> Unit, topBarPadding: Dp = 0.dp) {
    val feed = state.feed.collectAsLazyPagingItems()
    LaunchedEffect(feed, state.refreshVersion) {
        if (state.refreshVersion > 0) feed.refresh()
    }

    val guest = (feed.loadState.refresh as? LoadState.Error)?.error is NotificationAuthRequired
    if (guest) {
        AdaptivePane {
            NotificationFeedPage(state, NotificationFilter.All, feed, event, topContentPadding = topBarPadding)
        }
        return
    }

    val filters = NotificationFilter.entries
    val pagerState = rememberPagerState(initialPage = state.filter.ordinal, pageCount = { filters.size })
    val onEvent by rememberUpdatedState(event)
    LaunchedEffect(pagerState) {
        var reportedFilter = state.filter
        snapshotFlow { filters[pagerState.settledPage] }.collect { filter ->
            if (filter != reportedFilter) {
                reportedFilter = filter
                onEvent(Intent.Filter(filter))
            }
        }
    }
    LaunchedEffect(state.filter) {
        if (!pagerState.isScrollInProgress && pagerState.settledPage != state.filter.ordinal) {
            pagerState.animateScrollToPage(state.filter.ordinal)
        }
    }

    SauceFloatingTabsBox(
        topBarPadding = topBarPadding,
        tabs = {
            SaucePagerTabs(
                labels = filters.map { filter ->
                    if (filter == NotificationFilter.Unread && state.unreadCount > 0) {
                        "${filter.label} ·\u00A0${state.unreadCount}"
                    } else filter.label
                },
                pagerState = pagerState,
                compact = true,
            )
        },
    ) { topContentPadding ->
        AdaptivePane {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { filters[it] },
            ) { index ->
                val filter = filters[index]
                val page = if (filter == NotificationFilter.All) feed else {
                    // All pages share a single cached inbox, including the read status overlay.
                    val filteredFeed = remember(state.feed, filter) {
                        state.feed.map { data -> data.filter(filter::matches) }
                    }
                    filteredFeed.collectAsLazyPagingItems()
                }
                NotificationFeedPage(state, filter, page, event, topContentPadding = topContentPadding)
            }
        }
    }
}

@Composable
private fun NotificationFeedPage(
    state: State,
    filter: NotificationFilter,
    feed: LazyPagingItems<InboxNotification>,
    event: (Intent) -> Unit,
    topContentPadding: Dp = 0.dp,
) {
    val grid = rememberLazyGridState()
    val unread = state.unreadCount
    val error = (feed.loadState.refresh as? LoadState.Error)?.error
    val guest = error is NotificationAuthRequired
    val placeholder = rememberSauceSkeletonModifier(
        loading = feed.itemCount == 0 && feed.loadState.refresh is LoadState.Loading,
        requestKey = filter,
    )
    PullToRefreshScreen(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = state.refreshing && feed.itemCount > 0,
        indicatorCenterY = if (topContentPadding > 0.dp) topContentPadding + 24.dp else null,
        onRefresh = { event(Intent.Refresh) },
    ) {
        SauceLazyVerticalGrid(
            columns = GridCells.Adaptive(340.dp), modifier = Modifier.fillMaxSize(), state = grid,
            contentPadding = PaddingValues(top = topContentPadding + 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("intro", span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (unread > 0) "Новых уведомлений: $unread" else "Ваши уведомления",
                            style = MaterialTheme.typography.titleMedium, color = SauceTheme.colors.textPrimary)
                        Text("О ваших стартах, регистрациях и профиле", style = MaterialTheme.typography.bodySmall,
                            color = SauceTheme.colors.textSecondary)
                    }
                    if ((unread > 0 || feed.itemSnapshotList.items.any { !it.isRead }) && !guest) IconButton(onClick = { event(Intent.ReadAll) },
                        enabled = !state.readingAll && state.pending.isEmpty(), modifier = Modifier.clip(SauceShapes.button)) {
                        if (state.readingAll) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Outlined.DoneAll, "Прочитать все", tint = SauceTheme.colors.action)
                    }
                }
            }
            when {
                guest -> item("sign-in", span = { GridItemSpan(maxLineSpan) }) {
                    InboxMessage("Войдите в аккаунт", "Уведомления о ваших стартах и регистрациях появятся после входа.", "Войти", { event(Intent.SignIn) })
                }
                error != null -> item("error", span = { GridItemSpan(maxLineSpan) }) {
                    InboxMessage("Не удалось загрузить уведомления", "Проверьте подключение и попробуйте ещё раз.", "Повторить", feed::retry)
                }
                placeholder != null -> items(4, key = { "skeleton-$it" }) {
                    Box(placeholder) { NotificationSkeleton() }
                }
                feed.itemCount == 0 && feed.loadState.refresh is LoadState.NotLoading && feed.loadState.append !is LoadState.Loading -> item("empty", span = { GridItemSpan(maxLineSpan) }) {
                    InboxMessage(if (filter == NotificationFilter.Unread) "Всё прочитано" else "Пока нет уведомлений",
                        if (filter == NotificationFilter.All) "Сообщения о стартах, регистрациях и обновлениях появятся здесь."
                        else "В этом разделе пока нет уведомлений.")
                }
            }
            if (!guest) items(feed.itemCount, key = { index -> "notification-${feed.peek(index)?.id ?: index}" }) { index ->
                feed[index]?.let { item -> NotificationCard(item, item.id in state.pending || state.readingAll, event) }
            }
            when (feed.loadState.append) {
                is LoadState.Error -> item("append-error", span = { GridItemSpan(maxLineSpan) }) {
                    InboxMessage("Не удалось загрузить следующие уведомления", "Уже загруженные сообщения доступны.", "Повторить", feed::retry)
                }
                else -> Unit
            }
        }
    }
}

@Composable
internal fun NotificationCard(item: InboxNotification, pending: Boolean, event: (Intent) -> Unit) {
    val colors = SauceTheme.colors
    val content = item.notification
    val statusColors = when (content.startStatusCode()?.let(::startStatusTone)) {
        SauceStatusTone.Neutral -> colors.neutral
        SauceStatusTone.Success -> colors.success
        SauceStatusTone.Warning -> colors.warning
        SauceStatusTone.Danger -> colors.danger
        null -> null
    }
    OnBackgroundCard(Modifier.padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = if (item.isRead) colors.surface else colors.actionSoft.copy(alpha = .45f), contentColor = colors.textPrimary)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = SauceShapes.badge,
                    color = statusColors?.container ?: if (item.isRead) colors.surfaceSubtle else colors.actionSoft,
                    contentColor = statusColors?.content ?: if (item.isRead) colors.textMuted else colors.action) {
                    Icon(if (content.templateKind == "start_completed") Icons.Outlined.EmojiEvents else Icons.Outlined.Notifications,
                        null, Modifier.padding(8.dp).size(18.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(content.kindLabel, style = MaterialTheme.typography.labelMedium, color = statusColors?.content ?: colors.textSecondary)
                    Text(notificationDate(item.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                if (!item.isRead) Box(Modifier.size(7.dp).background(colors.action, CircleShape))
            }
            Text(content.title, style = MaterialTheme.typography.titleSmall,
                fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.SemiBold)
            content.startName?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = colors.action) }
            if (content.text.isNotBlank()) Text(content.text, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            if (content.startId != null || !item.isRead) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                if (content.startId != null) SauceButton("Открыть старт", { event(Intent.Read(item, openStart = true)) },
                    modifier = Modifier.weight(1f, fill = false), variant = SauceButtonVariant.Soft, fillWidth = false, enabled = !pending, loading = pending)
                if (!item.isRead) IconButton(onClick = { event(Intent.Read(item)) }, enabled = !pending,
                    modifier = Modifier.clip(SauceShapes.button)) {
                    if (pending && content.startId == null) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.Done, "Отметить прочитанным", tint = colors.action)
                }
            }
        }
    }
}

@Composable
private fun InboxMessage(title: String, description: String, action: String? = null, onAction: () -> Unit = {}) {
    OnBackgroundCard(Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.NotificationsNone, null, Modifier.size(32.dp), tint = SauceTheme.colors.action)
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (action != null) SauceButton(action, onAction, variant = SauceButtonVariant.Soft, fillWidth = false)
        }
    }
}

@Composable
private fun NotificationSkeleton() {
    OnBackgroundCard(Modifier.padding(horizontal = 16.dp)) {
        val type = MaterialTheme.typography
        Column(Modifier.fillMaxWidth().padding(SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                SauceSkeleton(Modifier.size(34.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SauceSkeletonLine(type.labelMedium, Modifier.fillMaxWidth(.54f))
                    SauceSkeletonLine(type.labelSmall, Modifier.fillMaxWidth(.38f))
                }
            }
            SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.8f))
            Column {
                SauceSkeletonLine(type.bodyMedium, Modifier.fillMaxWidth())
                SauceSkeletonLine(type.bodyMedium, Modifier.fillMaxWidth(.72f))
            }
            SauceSkeleton(Modifier.align(Alignment.End).width(120.dp).height(SauceSizes.touchTarget), SauceShapes.button)
        }
    }
}

internal fun notificationDate(value: String): String = try {
    val date = Instant.parse(value).toLocalDateTime(TimeZone.currentSystemDefault())
    "${date.day.toString().padStart(2, '0')}.${date.month.number.toString().padStart(2, '0')}.${date.year} · ${date.hour.toString().padStart(2, '0')}:${date.minute.toString().padStart(2, '0')}"
} catch (_: IllegalArgumentException) { "" }

private fun NotificationContent.startStatusCode(): Int? = when (templateKind) {
    "start_completed" -> 6
    "start_reminder", "registration_closed" -> 4
    "registration_open" -> 3
    "start_started" -> 5
    "start_postponed" -> 1
    else -> null
}
