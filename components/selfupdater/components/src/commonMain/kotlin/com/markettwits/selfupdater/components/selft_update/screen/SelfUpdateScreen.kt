package com.markettwits.selfupdater.components.selft_update.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.selfupdater.components.selft_update.component.SelfUpdateComponent
import com.markettwits.selfupdater.components.selft_update.components.SelfUpdateContent
import com.markettwits.selfupdater.components.selft_update.store.store.SelfUpdateStore

@Composable
fun SelfUpdateScreen(component: SelfUpdateComponent) {
    val state by component.state.collectAsState()
    // The previous route's dock can still be fading out while this full-screen route is visible.
    CompositionLocalProvider(
        LocalNavigationViewport provides null,
        LocalScrollContentBottomPadding provides 0.dp,
    ) {
        // The root reports the fading dock as consumed insets without padding this route's bounds.
        Box(Modifier.fillMaxSize().recalculateWindowInsets()) {
            SelfUpdateContent(
                isLoading = state.isLoading,
                updateTarget = state.updateTarget,
                installerOpening = state.installerOpening,
                availableVersion = state.newAppInfo?.version.orEmpty(),
                installedVersion = state.installedVersion,
                installSource = state.installSource,
                changes = state.newAppInfo?.description ?: "",
                isSuccess = state.isSuccess,
                isFailed = state.isFailed,
                isUpdatesAvailable = state.updatesAvailable,
                informationalOnly = state.newAppInfo?.informationalOnly == true,
                pendingMessage = state.pendingMessage,
                downloadActive = state.downloadActive,
                readyToInstall = state.readyToInstall,
                downloadPercent = state.downloadPercent,
                downloadPaused = state.downloadPaused,
                transferPercent = state.transferPercent,
                message = state.message,
                onClickGoBack = {
                    component.obtainEvent(SelfUpdateStore.Intent.OnClickGoBack)
                },
                onClickStartUpdate = {
                    component.obtainEvent(SelfUpdateStore.Intent.OnClickUpdate)
                },
                onClickCheck = {
                    component.obtainEvent(SelfUpdateStore.Intent.OnClickCheck)
                },
                onClickInstall = { component.obtainEvent(SelfUpdateStore.Intent.OnClickInstall) },
                consumed = {
                    component.obtainEvent(SelfUpdateStore.Intent.ConsumedEvent)
                }
            )
        }
    }
}
