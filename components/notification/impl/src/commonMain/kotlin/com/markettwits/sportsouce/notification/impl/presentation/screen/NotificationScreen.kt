package com.markettwits.sportsouce.notification.impl.presentation.screen

import com.markettwits.core_ui.items.components.progress.rememberSauceSkeletonModifier
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.rememberSauceError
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
import androidx.compose.ui.graphics.compositeOver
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
import kotlin.time.Clock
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
    val zone = TimeZone.currentSystemDefault()
    val today by produceState(Clock.System.todayIn(zone), zone) {
        while (true) {
            value = Clock.System.todayIn(zone)
            val midnight = value.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
            kotlinx.coroutines.delay((midnight - Clock.System.now()).inWholeMilliseconds.coerceAtLeast(1000L))
        }
    }
    val snapshot = feed.itemSnapshotList
    val groups = remember(snapshot, today, zone) {
        snapshot.items.indices.groupBy { index -> notificationStamp(snapshot.items[index].createdAt, today, zone).group }
    }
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
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        ) {
            if (!guest && (unread > 0 || snapshot.items.any { !it.isRead })) {
                item("intro", span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(if (unread > 0) "Новых уведомлений: $unread" else "Есть непрочитанные",
                            modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                            color = SauceTheme.colors.textPrimary)
                        IconButton(onClick = { event(Intent.ReadAll) },
                            enabled = !state.readingAll && state.pending.isEmpty()) {
                            if (state.readingAll) CircularProgressIndicator(Modifier.size(SauceSizes.icon), strokeWidth = 2.dp)
                            else Icon(Icons.Outlined.DoneAll, "Прочитать все", tint = SauceTheme.colors.action)
                        }
                    }
                }
            }
            when {
                guest -> item("sign-in", span = { GridItemSpan(maxLineSpan) }) {
                    InboxMessage("Войдите в аккаунт", "Уведомления о ваших стартах и регистрациях появятся после входа.", "Войти", { event(Intent.SignIn) })
                }
                error != null -> item("error", span = { GridItemSpan(maxLineSpan) }) {
                    error.rememberSauceError().SauceErrorNotice(
                        modifier = Modifier.padding(horizontal = SauceSpacing.large),
                        title = "Не удалось загрузить уведомления", onClickRetry = feed::retry,
                        showSupportAction = feed.itemCount == 0,
                    )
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
            if (!guest) groups.forEach { (group, indices) ->
                item("day-$group", span = { GridItemSpan(maxLineSpan) }) {
                    Text(group, Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.extraSmall)
                        .semantics { heading() }, style = MaterialTheme.typography.labelLarge,
                        color = SauceTheme.colors.textSecondary)
                }
                items(indices, key = { "notification-${snapshot.items[it].id}" }) { index ->
                    feed[index]?.let { item ->
                        NotificationCard(item, item.id in state.pending || state.readingAll, event,
                            stamp = notificationStamp(item.createdAt, today, zone).label)
                    }
                }
            }
            when (val append = feed.loadState.append) {
                is LoadState.Error -> item("append-error", span = { GridItemSpan(maxLineSpan) }) {
                    append.error.rememberSauceError().SauceErrorNotice(
                        modifier = Modifier.padding(horizontal = SauceSpacing.large),
                        title = "Не удалось загрузить следующие уведомления", onClickRetry = feed::retry, compact = true,
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
internal fun NotificationCard(
    item: InboxNotification,
    pending: Boolean,
    event: (Intent) -> Unit,
    stamp: String = notificationStamp(item.createdAt).label,
) {
    val colors = SauceTheme.colors
    val content = item.notification
    val statusColors = when (content.startStatusCode()?.let(::startStatusTone)) {
        SauceStatusTone.Neutral -> colors.neutral
        SauceStatusTone.Success -> colors.success
        SauceStatusTone.Warning -> colors.warning
        SauceStatusTone.Danger -> colors.danger
        null -> null
    }
    val surface by animateColorAsState(
        if (item.isRead) colors.surface else colors.actionSoft.copy(alpha = .45f).compositeOver(colors.surface),
        tween(SauceMotion.feedbackMillis),
    )
    val icon = when (content.templateKind) {
        "start_completed" -> Icons.Outlined.EmojiEvents
        "registration_open" -> Icons.Outlined.EventAvailable
        "registration_closed", "start_reminder" -> Icons.Outlined.Timer
        "start_started" -> Icons.Outlined.Flag
        "start_postponed" -> Icons.Outlined.EventBusy
        else -> if (content.isSystem) Icons.Outlined.Notifications else Icons.Outlined.Campaign
    }
    SwipeToRead(item.id, enabled = !item.isRead && !pending, onRead = { event(Intent.Read(item)) }) {
        OnBackgroundCard(colors = CardDefaults.cardColors(containerColor = surface, contentColor = colors.textPrimary)) {
            Column(Modifier.fillMaxWidth().padding(SauceSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    Surface(shape = SauceShapes.badge,
                        color = statusColors?.container ?: if (content.isSystem) colors.actionSoft else colors.brandContainer,
                        contentColor = statusColors?.content ?: if (content.isSystem) colors.onActionSoft else colors.onBrandContainer) {
                        Icon(icon, null, Modifier.padding(SauceSpacing.extraSmall).size(SauceSizes.icon))
                    }
                    FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(content.kindLabel, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        if (stamp.isNotEmpty()) Text(stamp, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    if (!item.isRead) Box(Modifier.size(SauceSpacing.small).background(colors.action, CircleShape))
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
        Column(Modifier.fillMaxWidth().padding(SauceSpacing.medium), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                SauceSkeleton(Modifier.size(SauceSpacing.section), SauceShapes.badge)
                SauceSkeletonLine(type.labelMedium, Modifier.fillMaxWidth(.65f))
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

private fun NotificationContent.startStatusCode(): Int? = when (templateKind) {
    "start_completed" -> 6
    "start_reminder", "registration_closed" -> 4
    "registration_open" -> 3
    "start_started" -> 5
    "start_postponed" -> 1
    else -> null
}
