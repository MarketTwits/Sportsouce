package com.markettwits.sportsouce.start.register.presentation.registration.registration.components

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.core_ui.items.event.EventEffect
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.SauceLoadingScreen
import com.markettwits.sportsouce.start.register.presentation.registration.distance.component.StartDistanceComponent
import com.markettwits.sportsouce.start.register.presentation.registration.distance.components.StartStage
import com.markettwits.sportsouce.start.register.presentation.registration.pay.component.StartPayComponent
import com.markettwits.sportsouce.start.register.presentation.registration.pay.components.StartPay
import com.markettwits.sportsouce.start.register.presentation.registration.registration.component.StartRegistrationPageComponent
import com.markettwits.sportsouce.start.register.presentation.registration.registration.store.StartRegistrationPageStore

@Composable
fun StartRegistrationPage(
    modifier: Modifier = Modifier,
    component: StartRegistrationPageComponent
) {

    val state by component.state.collectAsState()

    val pages by component.pages.subscribeAsState()
    val snackBarHostState = remember { SnackbarHostState() }

    // Each stage owns its glass and caption, including the previous stage during a back gesture.
    Children(
        modifier = modifier,
        stack = pages,
        animation = sauceStackAnimation(component, component::popBackStack, animator = slide()),
    ) { child ->
        val page = child.instance
        val stage = page.value
        val distanceTitle = (stage as? StartRegistrationStagePage.Registration)?.title?.takeIf { it.isNotBlank() }
        Scaffold(
            topBar = {
                TopBarBase(
                    title = distanceTitle ?: state.registrationInfo.startTitle,
                    titleMaxLines = if (distanceTitle != null) 1 else 2,
                    subtitle = {
                        if (stage !is StartRegistrationStagePage.Empty) {
                            StartStagesIndicatorContent(currentIndex = stage.id, startRegistrationStage = state.stages)
                        }
                    },
                    goBack = { component.obtainEvent(StartRegistrationPageStore.Intent.OnClickGoBack) },
                )
            },
            snackbarHost = {
                if (page === pages.active.instance) SauceSnackbarHost(snackBarHostState)
            },
        ) { paddingValues ->
            AdaptivePane(modifier = Modifier.padding(paddingValues).consumeWindowInsets(paddingValues).imePadding()) {
                when {
                    state.pagesState.isLoading -> SauceLoadingScreen(Modifier.fillMaxSize())
                    state.pagesState.error != null -> state.pagesState.error?.SauceErrorScreen()
                    else -> RegistrationStageViewport {
                        when (page) {
                            is StartPayComponent -> StartPay(modifier = Modifier, component = page)
                            is StartDistanceComponent -> StartStage(modifier = Modifier, component = page)
                        }
                    }
                }
            }
        }
    }

    EventEffect(
        event = state.eventWithContent,
        onConsumed = {
            component.obtainEvent(StartRegistrationPageStore.Intent.OnConsumedEvent)
        },
    ) {
        snackBarHostState.showSauceSnackbar(it)
    }
}
