package com.markettwits.sportsouce.start.register.presentation.registration.registration.components

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.core_ui.items.event.EventEffect
import com.markettwits.core_ui.items.extensions.showLongMessageWithDismiss
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.LoadingFullScreen
import com.markettwits.core_ui.items.theme.SportSouceColor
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
    val activeStage = pages.active.instance.value
    val distanceTitle = (activeStage as? StartRegistrationStagePage.Registration)
        ?.title?.takeIf { it.isNotBlank() }

    val snackBarHostState by remember {
        mutableStateOf(SnackbarHostState())
    }
    var snackBarColor by remember {
        mutableStateOf(SportSouceColor.SportSouceLighBlue)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopBarBase(
                title = distanceTitle ?: state.registrationInfo.startTitle,
                titleMaxLines = if (distanceTitle != null) 1 else 2,
            ) {
                component.obtainEvent(StartRegistrationPageStore.Intent.OnClickGoBack)
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackBarHostState
            ) {
                Snackbar(
                    contentColor = Color.White,
                    containerColor = snackBarColor,
                    dismissActionContentColor = Color.White,
                    snackbarData = it
                )
            }
        }
    ) { paddingValues ->

        AdaptivePane(modifier = Modifier.padding(paddingValues).consumeWindowInsets(paddingValues).imePadding()) {
            when {
                state.pagesState.isLoading -> LoadingFullScreen(Modifier.fillMaxSize())
                state.pagesState.error != null -> state.pagesState.error?.SauceErrorScreen()
                else -> Children(
                    stack = pages,
                    animation = sauceStackAnimation(component, component::popBackStack, animator = slide()),
                ) { child ->
                    val page = child.instance
                    RegistrationStageViewport {
                        when (page) {
                            is StartPayComponent -> StartPay(modifier = Modifier, component = page)
                            is StartDistanceComponent -> StartStage(modifier = Modifier, component = page)
                        }
                        StartStagesIndicatorContent(
                            modifier = Modifier.padding(16.dp),
                            currentIndex = page.value.id,
                            startRegistrationStage = state.stages,
                        )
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
        snackBarColor =
            if (it.success) SportSouceColor.SportSouceLighBlue else SportSouceColor.SportSouceLightRed
        snackBarHostState.showLongMessageWithDismiss(message = it.message)
    }
}
