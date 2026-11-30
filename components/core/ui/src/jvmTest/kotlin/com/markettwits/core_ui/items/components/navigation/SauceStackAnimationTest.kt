package com.markettwits.core_ui.items.components.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.backhandler.BackEvent
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class SauceStackAnimationTest {
    private val home = Child.Created("home", "home")
    private val detail = Child.Created("detail", "detail")

    @Test
    fun partialSwipePreviewsPreviousScreenAndCancellationKeepsTheStack() {
        val dispatcher = BackDispatcher()
        val owner = object : BackHandlerOwner {
            override val backHandler = dispatcher
        }
        var stack by mutableStateOf(ChildStack(detail, listOf(home)))
        var pops = 0

        ImageComposeScene(width = 300, height = 640) {
            Children(stack, animation = sauceStackAnimation(owner, onBack = {
                pops++
                stack = ChildStack(home)
            })) {
                Box(Modifier.fillMaxSize().testTag(it.instance))
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun render(frames: Int) {
                Snapshot.sendApplyNotifications()
                repeat(frames) {
                    scene.render(time).close()
                    time += 16_000_000L
                }
            }

            render(4)
            assertEquals(setOf("detail"), scene.routeTags())
            val event = BackEvent(swipeEdge = BackEvent.SwipeEdge.LEFT, touchY = 240f)
            assertTrue(dispatcher.startPredictiveBack(event))
            dispatcher.progressPredictiveBack(event.copy(progress = .6f))
            render(6)
            assertEquals(setOf("home", "detail"), scene.routeTags())
            assertEquals(0, pops)

            dispatcher.cancelPredictiveBack()
            render(60)
            assertEquals(setOf("detail"), scene.routeTags())
            assertEquals(0, pops)

            assertTrue(dispatcher.startPredictiveBack(event))
            dispatcher.progressPredictiveBack(event.copy(progress = .8f))
            render(8)
            assertTrue(dispatcher.back())
            render(60)
            assertEquals(setOf("home"), scene.routeTags())
            assertEquals(1, pops)
        }
    }

    @Test
    fun aModalCanTakeBackWithoutRecreatingTheScreenUnderIt() {
        val dispatcher = BackDispatcher()
        val owner = object : BackHandlerOwner {
            override val backHandler = dispatcher
        }
        var showModal by mutableStateOf(false)
        var dismisses = 0
        var mounts = 0
        var pops = 0
        val modal = BackCallback(isEnabled = false) { dismisses++ }
        dispatcher.register(modal)
        val stack = ChildStack(detail, listOf(home))

        ImageComposeScene(width = 300, height = 640) {
            Children(stack, animation = sauceStackAnimation(owner, onBack = { pops++ }, enabled = !showModal)) {
                DisposableEffect(Unit) {
                    mounts++
                    onDispose { }
                }
                Box(Modifier.fillMaxSize().testTag(it.instance))
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun render() {
                Snapshot.sendApplyNotifications()
                repeat(4) {
                    scene.render(time).close()
                    time += 16_000_000L
                }
            }
            render()
            showModal = true
            modal.isEnabled = true
            render()
            assertTrue(dispatcher.back())
            assertEquals(1, dismisses)
            assertEquals(0, pops)

            showModal = false
            modal.isEnabled = false
            render()
            assertTrue(dispatcher.back())
            assertEquals(1, pops)
            assertEquals(1, mounts)
        }
    }

    @Test
    fun transparentScreensRevealThePreviousRouteWithoutABlankFrame() {
        val gestures = listOf(BackEvent.SwipeEdge.LEFT to .8f, BackEvent.SwipeEdge.RIGHT to .1f)
        for ((darkTheme, gesture) in listOf(false, true).flatMap { theme -> gestures.map { theme to it } }) {
            val (swipeEdge, progress) = gesture
            val dispatcher = BackDispatcher()
            val owner = object : BackHandlerOwner {
                override val backHandler = dispatcher
            }
            var stack by mutableStateOf(ChildStack(detail, listOf(home)))
            val background = sauceColors(darkTheme).background

            ImageComposeScene(width = 300, height = 640) {
                SauceTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(Color.Magenta)) {
                        Children(stack, animation = sauceStackAnimation(owner, onBack = { stack = ChildStack(home) })) { child ->
                            Box(Modifier.fillMaxSize()) {
                                val previous = child.instance == "home"
                                Box(
                                    Modifier.align(Alignment.Center)
                                        .size(if (previous) 160.dp else 100.dp)
                                        .background(if (previous) Color.Green else Color.Red),
                                )
                            }
                        }
                    }
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun render() {
                    Snapshot.sendApplyNotifications()
                    repeat(6) {
                        scene.render(time).close()
                        time += 16_000_000L
                    }
                }

                render()
                val swipeFromLeft = swipeEdge == BackEvent.SwipeEdge.LEFT
                val start = BackEvent(swipeEdge = swipeEdge, touchY = 320f)
                assertTrue(dispatcher.startPredictiveBack(start))
                dispatcher.progressPredictiveBack(start.copy(progress = progress))
                render()
                scene.render(time).use { frame ->
                    val pixels = frame.toComposeImageBitmap().toPixelMap()
                    // The green content on the previous route sits directly behind this point.
                    assertEquals(background, pixels[if (swipeFromLeft) 100 else 199, 320])
                    assertEquals(Color.Red, pixels[150, 320])
                    // This edge sits outside the transformed card and has the previous route's scrim.
                    val edge = pixels[if (swipeFromLeft) 0 else 299, 320]
                    assertEquals(1f, edge.alpha)
                    assertTrue(edge != background && edge != Color.Magenta)
                }

                assertTrue(dispatcher.back())
                var previousCenter = Color.Red
                var transitionedBetweenRoutes = false
                repeat(30) {
                    time += 16_000_000L
                    scene.render(time).use { frame ->
                        val center = frame.toComposeImageBitmap().toPixelMap()[150, 320]
                        assertEquals(1f, center.alpha)
                        assertTrue(center.blue < .03f && center.red + center.green > .78f, "Blank or dark frame: $center")
                        assertTrue(center.red <= previousCenter.red + .02f && center.green >= previousCenter.green - .02f)
                        transitionedBetweenRoutes = transitionedBetweenRoutes || (center.red > .1f && center.green > .1f)
                        previousCenter = center
                    }
                }
                assertTrue(transitionedBetweenRoutes)
                assertEquals(Color.Green, previousCenter)
                assertEquals(home, stack.active)
            }
        }
    }

    private fun ImageComposeScene.routeTags(): Set<String> {
        fun SemanticsNode.tags(): List<String> =
            listOfNotNull(config.getOrNull(SemanticsProperties.TestTag)) + children.flatMap { it.tags() }
        return semanticsOwners.flatMap { it.unmergedRootSemanticsNode.tags() }.toSet()
    }
}
