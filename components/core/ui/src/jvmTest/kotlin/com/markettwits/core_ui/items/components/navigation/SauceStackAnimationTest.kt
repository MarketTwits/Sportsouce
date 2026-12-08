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
    fun openingFadesOutThePreviousRouteBeforeRevealingTheNewOneInPlace() {
        for (darkTheme in listOf(false, true)) {
            val owner = object : BackHandlerOwner {
                override val backHandler = BackDispatcher()
            }
            var stack by mutableStateOf(ChildStack(home))
            val background = sauceColors(darkTheme).background

            ImageComposeScene(width = 300, height = 640) {
                SauceTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(background)) {
                        Children(stack, animation = sauceStackAnimation(owner, onBack = {})) { child ->
                            Box(Modifier.fillMaxSize().testTag(child.instance)) {
                                if (child.instance == "home") {
                                    Box(Modifier.fillMaxSize().background(Color.Green))
                                } else {
                                    Box(Modifier.align(Alignment.Center).size(100.dp).background(Color.Red))
                                }
                            }
                        }
                    }
                }
            }.use { scene ->
                var time = System.nanoTime()
                repeat(6) {
                    scene.render(time).close()
                    time += 16_000_000L
                }
                assertEquals(setOf("home"), scene.routeTags())
                stack = ChildStack(detail, listOf(home))
                Snapshot.sendApplyNotifications()

                var sawOutgoingFade = false
                var sawIncomingFade = false
                var incomingVisible = false
                var backgroundOnlyFrames = 0
                var finalCenter = Color.Unspecified
                repeat(20) { index ->
                    scene.render(time).use { frame ->
                        val pixels = frame.toComposeImageBitmap().toPixelMap()
                        val row = (0 until 300).map { pixels[it, 320] }
                        val edge = row.first()
                        finalCenter = row[150]
                        if (index == 0) assertEquals(Color.Green, finalCenter)
                        when {
                            edge != background -> {
                                assertTrue(!incomingVisible, "Previous route reappeared on frame $index")
                                assertTrue(row.all { it == edge }, "Routes overlapped on frame $index")
                                sawOutgoingFade = sawOutgoingFade || edge != Color.Green
                            }

                            finalCenter != background -> {
                                incomingVisible = true
                                val content = row.indices.filter { row[it] != background }
                                assertEquals((100 until 200).toList(), content, "Content bounds on frame $index")
                                sawIncomingFade = sawIncomingFade || finalCenter != Color.Red
                            }

                            else -> backgroundOnlyFrames++
                        }
                    }
                    time += 16_000_000L
                }
                assertTrue(sawOutgoingFade, "The previous route should fade before disappearing")
                assertTrue(sawIncomingFade, "The new route should fade in")
                assertTrue(backgroundOnlyFrames <= 1, "The transition should not pause on the background")
                assertEquals(Color.Red, finalCenter)
                assertEquals(setOf("detail"), scene.routeTags())
            }
        }
    }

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
                val redStart = scene.render(time).use { frame ->
                    val pixels = frame.toComposeImageBitmap().toPixelMap()
                    // The green content on the previous route sits directly behind this point.
                    assertEquals(background, pixels[if (swipeFromLeft) 100 else 199, 320])
                    assertEquals(Color.Red, pixels[150, 320])
                    // This edge sits outside the transformed card and has the previous route's scrim.
                    val edge = pixels[if (swipeFromLeft) 0 else 299, 320]
                    assertEquals(1f, edge.alpha)
                    assertTrue(edge != background && edge != Color.Magenta)
                    (0 until 300).filter { pixels[it, 320] == Color.Red }.average()
                }

                assertTrue(dispatcher.back())
                var furthestTravel = 0.0
                var finalCenter = Color.Red
                repeat(30) { index ->
                    time += 16_000_000L
                    scene.render(time).use { frame ->
                        val pixels = frame.toComposeImageBitmap().toPixelMap()
                        val row = (0 until 300).map { pixels[it, 320] }
                        if (stack.active == detail) {
                            assertTrue(row.none { it.alpha < 1f || it == Color.Magenta }, "Blank frame $index")
                        }
                        assertTrue(row.any { it.blue < .05f && (it.red > .5f || it.green > .5f) }, "Missing content at frame $index")
                        val red = row.indices.filter { row[it] == Color.Red }
                        if (red.isNotEmpty()) {
                            val distance = red.average() - redStart
                            furthestTravel = maxOf(furthestTravel, if (swipeFromLeft) distance else -distance)
                        }
                        finalCenter = row[150]
                    }
                    if (index == 12) assertEquals(detail, stack.active, "The finish must continue past the old 180ms fade")
                }
                assertTrue(furthestTravel > 60.0, "The outgoing route must slide in the swipe direction")
                assertEquals(Color.Green, finalCenter)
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
