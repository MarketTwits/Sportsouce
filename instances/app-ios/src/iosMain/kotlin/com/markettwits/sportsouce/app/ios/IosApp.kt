package com.markettwits.sportsouce.app.ios

import androidx.compose.runtime.*
import androidx.compose.ui.window.ComposeUIViewController
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.*
import com.markettwits.buildkonfig.BuildKonfig
import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.cahce.InStorageCacheDirectory
import com.markettwits.cahce.InStorageFileDirectory
import com.markettwits.core.theme.SportSauceTheme
import com.markettwits.core.theme.component.ThemeComponentBase
import com.markettwits.core_ui.items.image.updateImageNetwork
import com.markettwits.core_ui.items.screens.IosPhotoHost
import com.markettwits.core_ui.items.screens.IosSystemBars
import com.markettwits.core_ui.items.screens.LocalIosSystemBars
import com.markettwits.core_ui.items.screens.LocalIosBack
import com.markettwits.initKoin
import com.markettwits.IosActions
import com.markettwits.IosPresenter
import com.markettwits.core.log.configurePrivateLogging
import com.markettwits.sportsauce.deeplink.impl.iosWebsiteLink
import com.markettwits.sportsouce.root.RootComponentBase
import com.markettwits.sportsouce.root.RootContent
import com.arkivanov.essenty.backhandler.BackEvent
import platform.Foundation.NSThread
import platform.UIKit.UIViewController

private var initialized = false

val compiledEnvironment: String get() = BuildKonfig.ENVIRONMENT

@Throws(Exception::class)
fun createScene(
    environment: String,
    files: String,
    cache: String,
    actions: IosActions,
    status: (Boolean, Boolean) -> Unit,
): IosScene? {
    check(NSThread.isMainThread)
    if (environment != compiledEnvironment || files.isBlank() || cache.isBlank() || files == cache) return null
    if (!initialized) {
        SportsauceRuntime.initialize(SportsauceEnvironment.named(environment))
        InStorageFileDirectory.path = files
        InStorageCacheDirectory.path = cache
        configurePrivateLogging()
        initKoin()
        initialized = true
    }
    IosPresenter.current = actions
    return try {
        IosScene(actions, IosSystemBars(status))
    } catch (failure: Exception) {
        if (IosPresenter.current === actions) IosPresenter.current = null
        throw failure
    }
}

fun networkChanged(online: Boolean, transport: String, metered: Boolean, constrained: Boolean) =
    updateImageNetwork(online, transport, metered, constrained)

class IosScene internal constructor(private val actions: IosActions, bars: IosSystemBars) {
    private val lifecycle = LifecycleRegistry().apply { create() }
    private val back = BackDispatcher()
    private val context = DefaultComponentContext(lifecycle = lifecycle, backHandler = back)
    private val root = RootComponentBase(context)
    private val theme = ThemeComponentBase(context)
    val controller: UIViewController = ComposeUIViewController {
        CompositionLocalProvider(LocalIosSystemBars provides bars, LocalIosBack provides back) {
            SportSauceTheme(theme) { dark ->
                SideEffect { bars.setDefault(dark) }
                IosPhotoHost { RootContent(root) }
            }
        }
    }

    private var gesture = false
    val canGoBack: Boolean get() = back.isEnabled

    fun beginBack(x: Float, y: Float) {
        gesture = back.startPredictiveBack(BackEvent(0f, BackEvent.SwipeEdge.LEFT, x, y))
    }

    fun moveBack(progress: Float, x: Float, y: Float) {
        if (gesture) back.progressPredictiveBack(BackEvent(progress, BackEvent.SwipeEdge.LEFT, x, y))
    }

    fun endBack(commit: Boolean) {
        if (!gesture) return
        gesture = false
        if (commit) back.back() else back.cancelPredictiveBack()
    }

    fun openWebsite(url: String): Boolean {
        val link = iosWebsiteLink(url, SportsauceRuntime.environment.websiteHost) ?: return false
        root.handleDeeplink(link)
        return true
    }

    fun start() { if (lifecycle.state == Lifecycle.State.CREATED) lifecycle.start() }
    fun resume() { if (lifecycle.state == Lifecycle.State.STARTED) lifecycle.resume() }
    fun pause() {
        endBack(commit = false)
        if (lifecycle.state == Lifecycle.State.RESUMED) lifecycle.pause()
    }
    fun stop() {
        pause()
        if (lifecycle.state == Lifecycle.State.STARTED) lifecycle.stop()
    }
    fun destroy() {
        stop()
        if (lifecycle.state == Lifecycle.State.CREATED) lifecycle.destroy()
        if (IosPresenter.current === actions) IosPresenter.current = null
    }
}
