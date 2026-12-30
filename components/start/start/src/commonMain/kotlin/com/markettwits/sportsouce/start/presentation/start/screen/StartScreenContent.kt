package com.markettwits.sportsouce.start.presentation.start.screen

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.markettwits.core_ui.items.components.buttons.rememberSauceFloatingActionGlass
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionCenterY
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionTopPadding
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll as verticalScroll
import com.markettwits.core_ui.items.components.topbar.sauceOverlaySource
import com.markettwits.core_ui.items.components.topbar.sauceTopBarScrim
import com.markettwits.core_ui.items.screens.FullImageContent
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.StartRefundRules
import com.markettwits.sportsouce.start.presentation.membres.models.MembersDistance
import com.markettwits.sportsouce.start.presentation.start.component.StartFavoriteState
import com.markettwits.sportsouce.start.presentation.start.components.*
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore
import com.markettwits.sportsouce.start.support.domain.StartDonationCheck
import com.markettwits.sportsouce.start.support.presentation.components.StartRegistrationNotice
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.time.Clock
import kotlinx.coroutines.launch

@Composable
internal fun StartScreenContent(
    data: StartItem,
    favoriteState: StartFavoriteState,
    recommendedStarts: List<StartsListItem>,
    seriesStarts: List<StartsListItem>,
    archiveStarts: List<StartsListItem> = emptyList(),
    archiveLoading: Boolean = false,
    archiveError: Boolean = false,
    refundRules: StartRefundRules? = null,
    refundRulesLoading: Boolean = false,
    refundRulesError: Boolean = false,
    onRetryRefundRules: () -> Unit = {},
    participantInfo: StartScreenStore.ParticipantInfoState = StartScreenStore.ParticipantInfoState(),
    onRetryParticipantInfo: () -> Unit = {},
    onClickArchive: () -> Unit = {},
    onRetryArchive: () -> Unit = {},
    error: Throwable? = null,
    isLoading: Boolean,
    isPartialData: Boolean = false,
    onClickRetry: () -> Unit,
    onClickBack: () -> Unit,
    onClickRegistration: () -> Unit,
    onClickMembers: () -> Unit,
    onDistanceMembers: ((MembersDistance) -> Unit)? = null,
    onClickMembersResults: () -> Unit,
    onClickImage: () -> Unit,
    onClickFullAlbum: (StartItem.Album) -> Unit,
    onClickUrl: (String) -> Unit,
    onClickPhone: (String) -> Unit,
    onClickShare: () -> Unit,
    onClickRelatedStarts: () -> Unit,
    onClickRecommendedStart: (StartsListItem) -> Unit,
    onClickAddToFavourites: () -> Unit,
    comments: @Composable (Modifier) -> Unit,
    donations: @Composable (Modifier) -> Unit,
    navigationOverlap: Dp = 0.dp,
    registrationCheck: StartDonationCheck? = null,
    photoTransitionAnchor: PhotoTransitionAnchor = remember(data.id, data.image) { PhotoTransitionAnchor() },
    showingMessage: Boolean = false,
    onFloatingHeightChanged: (Int) -> Unit = {},
) {
    key(data.id) {
        val topControlsPadding = sauceFloatingActionTopPadding()
        BoxWithConstraints(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
            val wide = maxWidth >= 840.dp && maxHeight >= 600.dp
            val scrollState = rememberScrollState()
            val sections = remember { StartSections() }
            val scope = rememberCoroutineScope()
            val coverBackdrop = rememberHazeState()
            var coverHeight by remember { mutableIntStateOf(0) }
            val glass = rememberSauceFloatingActionGlass(coverBackdrop) {
                if (wide) 0 else coverHeight - scrollState.value
            }
            PullToRefreshScreen(
                isRefreshing = isLoading,
                onRefresh = onClickRetry,
                indicatorCenterY = sauceFloatingActionCenterY(),
                floatingGlass = { glass },
            ) {
                Box(Modifier.fillMaxSize()) {
                    val density = LocalDensity.current
                    val hasRegistration = data.legacy == null && data.startStatus.code == 3
                    val registration = registrationCheck?.takeIf { data.legacy == null && it.hasRegistration }
                    val topControlsHeight = with(density) { (topControlsPadding + SauceSizes.touchTarget).toPx() }
                    val minimumRegistrationSpace = SauceSizes.touchTarget + SauceSpacing.small * 2
                    var registrationHeight by remember(hasRegistration) { mutableIntStateOf(0) }
                    var inlineBounds by remember(hasRegistration) { mutableStateOf<Rect?>(null) }
                    var dockBounds by remember(hasRegistration) { mutableStateOf<Rect?>(null) }
                    val showFloatingRegistration by remember(topControlsHeight, hasRegistration) {
                        derivedStateOf(structuralEqualityPolicy()) {
                            val inline = inlineBounds
                            val dock = dockBounds
                            hasRegistration && inline != null && dock != null &&
                                (inline.bottom <= dock.top + topControlsHeight || inline.top >= dock.bottom)
                        }
                    }
                    val effects = LocalSauceEffects.current
                    val posterModifier = Modifier.testTag("start_poster").then(
                        if (data.image.isNotBlank() && photoTransitionAnchor.hasImage) {
                            Modifier.semantics { contentDescription = "Открыть афишу старта" }
                                .clickable(role = Role.Button, onClick = onClickImage)
                        } else Modifier
                    )
                    Row(Modifier.fillMaxSize()) {
                        if (wide) {
                            Box(Modifier.weight(0.4f).fillMaxHeight().then(posterModifier)) {
                                FullImageContent(
                                    modifier = Modifier.fillMaxSize(),
                                    backgroundColor = SauceTheme.colors.background,
                                    imageUrl = data.image,
                                    isPortrait = false,
                                    transitionAnchor = photoTransitionAnchor,
                                    posterId = data.id,
                                )
                            }
                        }
                        Box(Modifier.weight(if (wide) 0.6f else 1f).fillMaxHeight()) {
                            Column(Modifier.fillMaxSize()
                                .onPlaced { sections.viewport = it }
                                .sauceOverlaySource(showingMessage || sections.expanded)
                                .verticalScroll(scrollState)) {
                                if (wide) {
                                    Spacer(Modifier.height(topControlsPadding + SauceSizes.touchTarget))
                                } else {
                                    Box(Modifier.onSizeChanged { coverHeight = it.height }
                                        .then(if (effects == SauceEffects.Minimal) Modifier else Modifier.hazeSource(coverBackdrop))
                                        .then(posterModifier)) {
                                        FullImageContent(
                                            backgroundColor = SauceTheme.colors.background,
                                            imageUrl = data.image,
                                            backdropScrollOffset = { scrollState.value },
                                            transitionAnchor = photoTransitionAnchor,
                                            posterId = data.id,
                                        )
                                    }
                                }
                                StartScreenInnerContent(
                                    modifier = Modifier,
                                    data = data,
                                    sections = sections,
                                    onSection = { section ->
                                        scope.launch { sections.navigate(section, scrollState, topControlsHeight, effects) }
                                    },
                                    error = error,
                                    recommendedStarts = recommendedStarts,
                                    seriesStarts = seriesStarts,
                                    archiveStarts = archiveStarts,
                                    archiveLoading = archiveLoading,
                                    archiveError = archiveError,
                                    refundRules = refundRules,
                                    refundRulesLoading = refundRulesLoading,
                                    refundRulesError = refundRulesError,
                                    onRetryRefundRules = onRetryRefundRules,
                                    participantInfo = participantInfo,
                                    onRetryParticipantInfo = onRetryParticipantInfo,
                                    onClickArchive = onClickArchive,
                                    onRetryArchive = onRetryArchive,
                                    isPartialData = isPartialData,
                                    onClickMembers = onClickMembers,
                                    onDistanceMembers = onDistanceMembers,
                                    onClickRecommendedStart = onClickRecommendedStart,
                                    onClickMembersResults = onClickMembersResults,
                                    onClickUrl = onClickUrl,
                                    onClickPhone = onClickPhone,
                                    onClickFullAlbum = onClickFullAlbum,
                                    onClickRetry = onClickRetry,
                                    onClickRelatedStarts = onClickRelatedStarts,
                                    donations = donations,
                                    comments = comments,
                                    registration = {
                                        if (hasRegistration || registration != null) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large),
                                                shape = SauceShapes.card,
                                                color = SauceTheme.colors.surfaceRaised,
                                                border = BorderStroke(1.dp, SauceTheme.colors.border),
                                            ) {
                                                Column {
                                                    if (hasRegistration) {
                                                        StartRegistrationButton(
                                                            modifier = Modifier.padding(
                                                                horizontal = SauceSpacing.medium,
                                                                vertical = SauceSpacing.small,
                                                            ).onGloballyPositioned { coordinates ->
                                                                inlineBounds = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
                                                            }.graphicsLayer { alpha = if (showFloatingRegistration) 0f else 1f },
                                                            startStatus = data.startStatus,
                                                            isLoading = isLoading,
                                                            isPartialData = isPartialData,
                                                            hasError = error != null,
                                                            isInteractive = !showFloatingRegistration,
                                                            onClickRegistration = onClickRegistration,
                                                        )
                                                    }
                                                    if (registration != null) {
                                                        StartRegistrationNotice(
                                                            check = registration,
                                                            isUpcoming = data.startTimes.startsAt?.let { it > Clock.System.now() } == true,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                )
                                Spacer(Modifier.navigationBarsPadding().height(
                                    if (hasRegistration) with(density) { registrationHeight.toDp() }
                                        .coerceAtLeast(minimumRegistrationSpace) else 0.dp,
                                ))
                            }
                            // Fade only the scrolling text. The poster and its second image stay untouched.
                            Spacer(Modifier.fillMaxWidth()
                                .height(topControlsPadding + SauceSizes.touchTarget + SauceSpacing.small)
                                .sauceTopBarScrim(SauceTheme.colors.background) {
                                    val remaining = if (wide) 0 else coverHeight - scrollState.value
                                    0.96f * (1f - remaining / topControlsHeight).coerceIn(0f, 1f)
                                })
                            if (hasRegistration) {
                                Box(
                                    Modifier.matchParentSize()
                                        .padding(bottom = navigationOverlap)
                                        .navigationBarsPadding()
                                        .onGloballyPositioned { coordinates ->
                                            dockBounds = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
                                        },
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = showFloatingRegistration,
                                        enter = if (effects == SauceEffects.Minimal) fadeIn(SauceMotion.press()) else
                                            fadeIn(SauceMotion.feedback()) + scaleIn(SauceMotion.resize(), initialScale = .94f) +
                                                slideInVertically(SauceMotion.resize()) { it / 3 },
                                        exit = if (effects == SauceEffects.Minimal) fadeOut(SauceMotion.press()) else
                                            fadeOut(SauceMotion.exit()) + scaleOut(SauceMotion.feedback(), targetScale = .96f) +
                                                slideOutVertically(SauceMotion.feedback()) { it / 4 },
                                    ) {
                                        // Keep the snackbar clear through the exit animation, even at large font sizes.
                                        DisposableEffect(Unit) { onDispose { onFloatingHeightChanged(0) } }
                                        Box(Modifier.onSizeChanged {
                                            registrationHeight = it.height
                                            onFloatingHeightChanged(it.height)
                                        }.padding(horizontal = SauceSpacing.extraLarge, vertical = SauceSpacing.small)) {
                                            StartRegistrationButton(
                                                modifier = Modifier.widthIn(max = 288.dp),
                                                floating = true,
                                                startStatus = data.startStatus,
                                                isLoading = isLoading,
                                                isPartialData = isPartialData,
                                                hasError = error != null,
                                                isInteractive = showFloatingRegistration,
                                                onClickRegistration = onClickRegistration,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    StartTopActions(
                        modifier = Modifier.align(Alignment.TopCenter),
                        glass = glass,
                        favoriteState = favoriteState,
                        onBack = onClickBack,
                        onShare = onClickShare,
                        onFavorite = onClickAddToFavourites,
                    )
                }
            }
        }
    }
}
