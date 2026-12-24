package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionCenterY
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarBackdrop
import com.markettwits.core_ui.items.components.topbar.SauceTopBarOverlayHost
import com.markettwits.core_ui.items.components.topbar.rememberSauceTopBarState
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.image.rememberImageBackdropTint
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoHeaderSystemBars
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.seasonal.SeasonalProfileDecoration
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.intent.composable.rememberIntentActionByPlatform
import com.markettwits.sportsouce.profile.authorized.authorized.domain.ProfileStatistics
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserProfile
import com.markettwits.sportsouce.profile.results.domain.ResultsSummary
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

@Composable
internal fun ProfileScreenContent(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    userName: String,
    userPhoneNumber: String,
    userRegistrationsCount: Int,
    userRegistrations: List<StartOrderInfo>,
    recentStarts: List<StartsListItem>,
    pendingRequests: Boolean,
    onRemoveRecent: (Int) -> Unit,
    onClearRecent: () -> Unit,
    userImageUrl: String,
    socialNetwork: UserProfile.SocialNetwork,
    onRefresh: () -> Unit,
    onClickMembers: () -> Unit,
    onClickSettings: () -> Unit,
    onClickClub: () -> Unit,
    onClickStarts: () -> Unit,
    onClickOrders: () -> Unit,
    onClickReceipts: () -> Unit,
    onClickFavorites: () -> Unit,
    onClickResults: () -> Unit,
    unreadNotifications: Int = 0,
    onClickNotifications: () -> Unit = {},
    onClickEditProfile: () -> Unit,
    onClickRegistration: (StartOrderInfo) -> Unit,
    onClickRecentStart: (StartsListItem) -> Unit,
    onSocialNetworkClick: (String) -> Unit,
    onAddSocialNetwork: () -> Unit,
    refreshError: SauceError? = null,
    statistics: ProfileStatistics? = null,
    summary: ResultsSummary? = null,
) {
    var isFullImage by rememberSaveable { mutableStateOf(false) }
    val intentAction = rememberIntentActionByPlatform()
    val scroll = rememberScrollState()
    val pull = rememberProfilePhotoPull(userImageUrl)
    val cover = pull.painter
    val canPull by rememberUpdatedState(!isRefreshing && !isFullImage)
    val showRefreshIndicator by remember(scroll, pull) {
        derivedStateOf { pull.showRefreshIndicator(atTop = scroll.value == 0) }
    }
    val lightStatusIcons by remember(pull) { derivedStateOf { pull.reveal >= .65f } }
    if (lightStatusIcons && !isFullImage) PhotoHeaderSystemBars(lightIcons = true)
    DisposableEffect(pull, cover) {
        pull.coverAnchor.updatePainter(cover)
        onDispose { pull.coverAnchor.updatePainter(null) }
    }
    LaunchedEffect(scroll, pull) {
        snapshotFlow { scroll.value > 0 }.collect { if (it) pull.cancel() }
    }
    val colors = SauceTheme.colors
    val name = userName.ifBlank { "Мой профиль" }
    val collapseDistance = with(LocalDensity.current) { ProfileCollapseDistance.toPx() }
    val collapse = remember(scroll, collapseDistance) {
        { (scroll.value / collapseDistance).coerceIn(0f, 1f) }
    }
    var avatarColor by remember(userImageUrl) { mutableStateOf(Color.Unspecified) }
    val profileTint = rememberImageBackdropTint(avatarColor.takeOrElse { colors.brand })
    val gutter = Modifier.padding(horizontal = SauceSpacing.large)
    SauceTopBarOverlayHost {
        PullToRefreshScreen(
            isRefreshing = isRefreshing,
            onRefresh = { if (pull.canRefresh) onRefresh() },
            indicatorCenterY = sauceFloatingActionCenterY(),
            showIndicator = showRefreshIndicator,
        ) {
            Box(modifier.fillMaxSize().background(colors.background)
                .profilePhotoPull(pull) { scroll.value == 0 && canPull }
                .onSizeChanged { pull.cancel() }) {
                SauceTopBarBackdrop(Modifier.fillMaxSize()) {
                    // Inline buttons are part of the captured content, never sample their own layer.
                    CompositionLocalProvider(LocalSauceTopBar provides null) {
                        Column(Modifier.fillMaxSize().sauceVerticalScroll(scroll)) {
                            Box(Modifier.fillMaxWidth()) {
                                // Only the header background belongs to the action buttons' glass source.
                                val actionsBackdrop = rememberSauceTopBarState(floating = true)
                                CompositionLocalProvider(LocalSauceTopBar provides actionsBackdrop) {
                                    SauceTopBarBackdrop(Modifier.matchParentSize()) {
                                        Box(Modifier.matchParentSize()
                                            .profileBackdrop(profileTint, colors.background, colors.textSecondary))
                                        SeasonalProfileDecoration(
                                            Modifier.fillMaxWidth().statusBarsPadding().height(ProfileAvatarSize + SauceSpacing.medium),
                                            scrolling = { scroll.isScrollInProgress },
                                        )
                                        if (cover != null) {
                                            ProfilePhotoBackdrop(pull, cover, { isFullImage = true }, Modifier.matchParentSize())
                                        }
                                    }
                                }
                                AdaptivePane(fillHeight = false) {
                                    Column(gutter.statusBarsPadding()) {
                                        ProfileIdentity(name, userPhoneNumber, socialNetwork, collapse, onClickEditProfile,
                                            onSocialNetworkClick, onAddSocialNetwork, pull)
                                        Spacer(Modifier.height(SauceSpacing.small))
                                        CompositionLocalProvider(LocalSauceTopBar provides actionsBackdrop) {
                                            ProfileActionCards(onClickResults, onClickFavorites, onClickMembers, pendingRequests)
                                        }
                                        if (cover != null) Spacer(Modifier.height(SauceSpacing.large * pull.reveal))
                                    }
                                }
                            }
                            AdaptivePane(fillHeight = false) {
                                Column(Modifier.padding(vertical = SauceSpacing.large),
                                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraLarge)) {
                                    if (refreshError != null) {
                                        refreshError.SauceErrorNotice(
                                            modifier = gutter, title = "Не удалось обновить профиль",
                                            retryLabel = "Повторить попытку", onClickRetry = onRefresh, compact = true,
                                        )
                                    }
                                    if (statistics != null) {
                                        ProfileStatisticsBlock(statistics, summary, onClickResults, gutter)
                                    }
                                    ProfileRegistrationsBlock(
                                        registrations = userRegistrations, registrationsCount = userRegistrationsCount,
                                        onClickRegistration = onClickRegistration, onClickViewAll = onClickStarts,
                                    )
                                    ProfileRecentStartsBlock(
                                        starts = recentStarts, onClickStart = onClickRecentStart,
                                        onRemove = onRemoveRecent, onClear = onClearRecent,
                                    )
                                    SauceListGroup(modifier = gutter, title = "Покупки и оплаты", contentPadding = ProfileListPadding) {
                                        item { SauceActionRow("Мои заказы", onClickOrders, icon = SauceIcons.Box) }
                                        item { SauceActionRow("Оплаченные квитанции", onClickReceipts, icon = SauceIcons.Receipt) }
                                    }
                                    ProfileSupportLinks(gutter, onClickClub) { intentAction.openWebPage(SPORTSAUCE_TG_URL) }
                                    ProfileExtraInfoContent(gutter)
                                }
                            }
                        }
                    }
                }
                ProfileInfoTopBar(
                    imageUrl = userImageUrl, userName = name, unreadNotifications = unreadNotifications,
                    collapse = collapse, onClickNotifications = onClickNotifications, onClickSettings = onClickSettings,
                    onClickEditProfile = onClickEditProfile, onClickImage = { isFullImage = true },
                    onAvatarColor = { avatarColor = it }, pull = pull,
                )
            }
        }
    }
    if (isFullImage) FullImageScreen(
        image = userImageUrl, transitionAnchor = if (cover == null) pull.avatarAnchor else pull.coverAnchor,
    ) { isFullImage = false }
}

private fun Modifier.profileBackdrop(tint: State<Color>, background: Color, ink: Color) = drawWithCache {
    val lineColor = Brush.verticalGradient(
        listOf(ink.copy(alpha = .13f), ink.copy(alpha = 0f)), endY = size.height * .76f,
    )
    val w = minOf(size.width * .44f, ProfileAvatarSize.toPx() * 2)
    val h = minOf(size.height * .8f, ProfileAvatarSize.toPx() * 2)
    val lines = Path().apply {
        repeat(15) { i ->
            val x = -i * SauceSpacing.small.toPx()
            val y = x * .84f
            moveTo(x, y + h)
            cubicTo(x + w * .28f, y + h * .78f, x + w * .06f, y + h * .54f, x + w * .54f, y + h * .49f)
            cubicTo(x + w * .98f, y + h * .44f, x + w * .66f, y + h * .18f, x + w, y)
        }
    }
    val stroke = Stroke(width = SauceSpacing.extraSmall.toPx() / 4)
    onDrawBehind {
        drawRect(Brush.verticalGradient(0f to tint.value, .28f to tint.value, 1f to background))
        drawPath(lines, lineColor, style = stroke)
        scale(-1f, 1f) { translate(top = -h * .08f) { drawPath(lines, lineColor, style = stroke) } }
    }
}

private const val SPORTSAUCE_TG_URL = "https://t.me/sportsoyuznsk"
