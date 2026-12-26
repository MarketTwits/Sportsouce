package com.markettwits.sportsauce.app.browser

import androidx.compose.runtime.CompositionLocalProvider
import com.markettwits.core_ui.items.theme.LocalWebRendering
import com.markettwits.buildkonfig.BuildKonfig
import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.buildkonfig.SportsauceRuntime
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.markettwits.core.theme.SportSauceTheme
import com.markettwits.core.theme.component.ThemeComponentBase
import com.markettwits.core_ui.items.font.PreloadFontResources
import com.markettwits.core_ui.items.image.webProxyOrigin
import com.markettwits.initKoin
import com.markettwits.sportsouce.root.RootComponentBase
import com.markettwits.sportsouce.root.RootContent
import kotlinx.browser.document
import org.jetbrains.skiko.wasm.onWasmReady

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val environment = SportsauceEnvironment.named(BuildKonfig.ENVIRONMENT)
    val proxy = webProxyOrigin?.takeUnless { environment.isDev }
    SportsauceRuntime.initialize(if (proxy == null) environment else environment.copy(apiBaseUrl = "$proxy/api/"))
    val lifecycle = LifecycleRegistry()
    val componentContext = DefaultComponentContext(lifecycle = lifecycle)
    InitStorageForWeb()
    initKoin()
    val root = RootComponentBase(componentContext)
    val theme = ThemeComponentBase(componentContext)
    lifecycle.attachToDocument()
    onWasmReady {
        ComposeViewport(document.body ?: return@onWasmReady) {
            PreloadFontResources({
                SportSauceTheme(theme) {
                    CompositionLocalProvider(LocalWebRendering provides true) {
                        RootContent(root)
                    }
                }
            })
        }
    }
}