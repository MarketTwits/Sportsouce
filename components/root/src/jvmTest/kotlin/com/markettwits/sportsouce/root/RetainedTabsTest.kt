package com.markettwits.sportsouce.root

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.use
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.backhandler.BackEvent
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsauce.deeplink.model.Deeplink
import com.markettwits.sportsouce.bottom_bar.model.BottomBarConfiguration
import com.markettwits.sportsouce.root.RootComponent.Configuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class RetainedTabsTest {
    @Test
    fun feedsStayMountedAcrossSlidesAndBackGesturesButAreReleasedForProfile() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val lifecycle = LifecycleRegistry()
        try {
            val root = RootComponentBase(DefaultComponentContext(lifecycle))
            val dispatcher = BackDispatcher()
            val owner = object : RootComponent by root {
                override val backHandler = dispatcher
            }
            val bottom = (root.slotChild.value.child!!.instance as RootComponent.Navigation.BottomBar).component
            val order = listOf(Configuration.Starts, Configuration.Review, Configuration.Profile)
            val animation = retainedTabAnimation(owner, order)
            val mounted = mutableSetOf<Configuration>()
            var mounts = 0
            ImageComposeScene(width = 300, height = 600) {
                SauceTheme {
                    Children(root.childStack, animation = animation) { child ->
                        DisposableEffect(child.key) {
                            mounts++
                            check(mounted.add(child.configuration))
                            onDispose { mounted.remove(child.configuration) }
                        }
                        val color = if (child.configuration == Configuration.Starts) Color.Green else Color.Red
                        Box(Modifier.fillMaxSize().background(color))
                    }
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun render(n: Int = 24): Color {
                    Snapshot.sendApplyNotifications()
                    repeat(n) {
                        scene.render(time).close()
                        time += 16_000_000L
                    }
                    return scene.render(time).use { it.toComposeImageBitmap().toPixelMap()[150, 300] }
                }
                assertEquals(Color.Red, render())
                assertEquals(1, mounts)
                repeat(2) {
                    bottom.onClickTabBar(BottomBarConfiguration.Home)
                    assertEquals(Color.Green, render())
                    bottom.onClickTabBar(BottomBarConfiguration.Review)
                    assertEquals(Color.Red, render())
                }
                bottom.onClickTabBar(BottomBarConfiguration.Home)
                render()
                val event = BackEvent(swipeEdge = BackEvent.SwipeEdge.LEFT, touchY = 250f)
                fun drag() {
                    assertTrue(dispatcher.startPredictiveBack(event))
                    dispatcher.progressPredictiveBack(event.copy(progress = .65f))
                    render(6)
                }
                drag()
                dispatcher.cancelPredictiveBack()
                assertEquals(Color.Green, render(60))
                drag()
                assertTrue(dispatcher.back())
                assertEquals(Color.Red, render(60))
                assertEquals(Configuration.Review, root.childStack.value.active.configuration)
                assertEquals(2, mounts)
                val review = (root.childStack.value.active.instance as RootComponent.Child.Review).component
                review.handleDeeplink(Deeplink.News.NewsDetail(99))
                render()
                assertEquals(setOf<Configuration>(Configuration.Review), mounted)
                review.popToRoot()
                render()
                assertEquals(2, mounts, "Closing a detail must not recreate an evicted tab")
                bottom.onClickTabBar(BottomBarConfiguration.Home)
                render()
                assertEquals(3, mounts)
                bottom.onClickTabBar(BottomBarConfiguration.Profile)
                render()
                assertEquals(setOf<Configuration>(Configuration.Profile), mounted)
            }
            assertTrue(mounted.isEmpty())
        } finally {
            lifecycle.destroy()
            Dispatchers.resetMain()
        }
    }
}
