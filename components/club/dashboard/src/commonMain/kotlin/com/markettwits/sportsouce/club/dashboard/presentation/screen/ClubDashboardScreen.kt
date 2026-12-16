package com.markettwits.sportsouce.club.dashboard.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.navigation.excludeReservedBottomInset
import com.markettwits.core_ui.items.components.buttons.BackFloatingActionButton
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.buttons.rememberSauceFloatingActionGlass
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionCenterY
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.navigation.bottomNavigationOverlap
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.common.presentation.ClubNotice
import com.markettwits.sportsouce.club.dashboard.presentation.component.ClubDashboardComponent
import com.markettwits.sportsouce.club.dashboard.presentation.components.*
import com.markettwits.sportsouce.club.dashboard.presentation.store.ClubDashboardStore
import com.markettwits.sportsouce.club.info.presentation.components.bottomsheet.MenuBottomSheetType
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private const val IntroKey = "intro"
private const val DirectionsKey = "directions"
private const val TrainersKey = "trainers"

@Composable
fun ClubDashboardScreen(component: ClubDashboardComponent) {
    val state by component.state.collectAsState()
    val systemBottom = WindowInsets.safeDrawing.excludeReservedBottomInset().asPaddingValues().calculateBottomPadding()
    val scrollBottom = LocalScrollContentBottomPadding.current + (systemBottom - bottomNavigationOverlap()).coerceAtLeast(0.dp)
    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
        CompositionLocalProvider(
            LocalSauceTopBar provides null,
            LocalScrollContentBottomPadding provides scrollBottom,
        ) {
            val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
            AdaptivePane(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                ClubDashboardContent(
                    state = state,
                    topContentPadding = topInset + 56.dp,
                    onBack = { component.obtainEvent(ClubDashboardStore.Intent.OnClickBack) },
                    event = component::obtainEvent,
                )
            }
        }
    }
}

@Composable
internal fun ClubDashboardContent(
    state: ClubDashboardStore.State,
    topContentPadding: Dp = 20.dp,
    onBack: (() -> Unit)? = null,
    event: (ClubDashboardStore.Intent) -> Unit,
) {
    val data = state.bottomSheetData
    val listState = rememberLazyListState()
    val heroBackdrop = rememberHazeState()
    val useGlass = onBack != null && LocalSauceEffects.current != SauceEffects.Minimal
    val backCenter = if (onBack != null) sauceFloatingActionCenterY() else null
    val parallaxDistance = with(LocalDensity.current) { 264.dp.toPx() }
    val open: (MenuBottomSheetType) -> Unit = { event(ClubDashboardStore.Intent.OpenClubInfoDetail(it, data)) }
    val retry = { event(ClubDashboardStore.Intent.RetryRequest) }
    val glass = if (useGlass) rememberSauceFloatingActionGlass(
        backdrop = heroBackdrop,
        tint = SauceTheme.colors.surfaceSubtle.copy(alpha = .54f),
    ) {
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == IntroKey }
            ?.let { it.offset + it.size } ?: 0
    } else null
    Box(Modifier.fillMaxSize()) {
        PullToRefreshScreen(
            isRefreshing = state.isLoading && state.hasLoaded,
            onRefresh = retry,
            indicatorCenterY = backCenter,
            floatingGlass = if (onBack != null) ({ glass }) else null,
        ) {
            SauceLazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = SauceSpacing.section),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
            ) {
                item(key = IntroKey) {
                    ClubDashboardHeader(
                        modifier = if (useGlass) Modifier.hazeSource(heroBackdrop) else Modifier,
                        imageUrl = data.mainImage?.imageUrl.orEmpty(),
                        topPadding = topContentPadding,
                        scrollFraction = {
                            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset / parallaxDistance else 1f
                        },
                        onSchedule = { event(ClubDashboardStore.Intent.OnClickSchedule) },
                        onSubscriptions = { event(ClubDashboardStore.Intent.OnClickSubscriptions) },
                    )
                }
                if (state.error != null) item(key = "error") {
                    ClubInsetSection {
                        ClubNotice("Не удалось загрузить информацию о клубе", "Проверьте соединение и повторите попытку.", retry)
                    }
                }
                when {
                    state.isLoading && !state.hasLoaded -> item(key = "loading") {
                        ClubDashboardLoading()
                    }
                    state.hasLoaded -> {
                        if (data.trainings.isNotEmpty()) item(key = DirectionsKey) {
                            ClubCarouselSection("Направления", data.trainings.size,
                                Modifier.fadeUnderBackButton(listState, DirectionsKey, backCenter),
                                { open(MenuBottomSheetType.Trainings) }) {
                                items(data.trainings, key = { it.id }) { training ->
                                    ClubTrainingPreview(training) { open(MenuBottomSheetType.TrainingDetails(training.id)) }
                                }
                            }
                        }
                        if (data.trainings.any { it.canRegister }) item(key = "trial") {
                            ClubInsetSection { ClubTrialRow { open(MenuBottomSheetType.Trainings) } }
                        }
                        if (data.trainers.isNotEmpty()) item(key = TrainersKey) {
                            ClubCarouselSection("Наши тренеры", data.trainers.size,
                                Modifier.fadeUnderBackButton(listState, TrainersKey, backCenter),
                                { open(MenuBottomSheetType.OurTeam) }) {
                                items(data.trainers, key = { it.id }) { trainer ->
                                    ClubTrainerPreview(trainer) { open(MenuBottomSheetType.TrainerDetails(trainer.id)) }
                                }
                            }
                        }
                        item(key = "about") {
                            ClubInsetSection { ClubAboutSection(data.questions.size, open) }
                        }
                    }
                }
            }
        }
        if (onBack != null) {
            BackFloatingActionButton(Modifier.align(Alignment.TopStart), glass = glass, back = onBack)
        }
    }
}

@Composable
private fun ClubInsetSection(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = ClubGutter)) { content() }
}

@Composable
private fun ClubCarouselSection(
    title: String,
    count: Int,
    headingModifier: Modifier,
    onClick: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val colors = SauceTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        ClubInsetSection {
            SauceClickTarget(
                modifier = headingModifier.fillMaxWidth(),
                onClick = onClick,
                onClickLabel = "Показать все",
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    if (count > 1) {
                        Text(
                            "Все $count",
                            Modifier.padding(start = SauceSpacing.small),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.action,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), tint = colors.action)
                }
            }
        }
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = ClubGutter),
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            content = content,
        )
    }
}

// Only fade the heading. The photos keep scrolling edge to edge, with no status bar scrim.
private fun Modifier.fadeUnderBackButton(list: LazyListState, key: String, center: Dp?): Modifier {
    if (center == null) return this
    return layout { measurable, constraints ->
        val header = measurable.measure(constraints)
        layout(header.width, header.height) {
            val top = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.offset
            val fraction = if (top == null) 1f else ((top - center.toPx()) / SauceSpacing.section.toPx()).coerceIn(0f, 1f)
            if (fraction > 0f) header.placeRelativeWithLayer(0, 0) { alpha = fraction }
        }
    }
}
