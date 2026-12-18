package com.markettwits.core_ui.items.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.backhandler.BackEvent
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core_ui.items.components.navigation.PosterStackChildren
import com.markettwits.core_ui.items.image.SauceCoverImage
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class PosterTransitionTest {
    private val poster = object : Painter() {
        override val intrinsicSize = Size(400f, 600f)
        override fun DrawScope.onDraw() = drawRect(Color.Red)
    }

    @Test
    fun bothCropsPreserveAspectAndInterpolateCorners() {
        val a = PhotoTransitionSource(Rect(24f, 147f, 112f, 235f), poster, 10f, visibleBounds = Rect(24f, 161f, 112f, 235f))
        val b = PhotoTransitionSource(Rect(120f, 50f, 320f, 430f), poster, 18f)
        for (p in listOf(0f, .5f, 1f)) {
            val result = posterGeometry(a, b, p)
            assertEquals(lerp(a.bounds, b.bounds, p), result.clip)
            assertEquals(10f + 8f * p, result.cornerRadius)
            assertEquals(1.5f, result.image.height / result.image.width, .001f)
            assertTrue(result.image.width >= result.clip.width && result.image.height >= result.clip.height)
            assertEquals(result.clip.center.y, result.image.center.y, .01f)
        }
    }

    @Test
    fun absentAndMismatchedPostersCannotFly() {
        val motion = PosterTransition()
        val key = PosterKey("page1", 45, "image")
        motion.open(key, null)
        assertFalse(motion.pending)
        motion.open(key, PhotoTransitionSource(Rect(0f, 0f, 100f, 100f), poster))
        assertFalse(motion.attachDetail(45, "new", PhotoTransitionAnchor()))
        assertFalse(motion.attachDetail(46, "image", PhotoTransitionAnchor()))
        motion.reset()
        assertFalse(motion.pending)
        assertNull(motion.preview)
        assertFalse(motion.beginReturn())
    }

    @Test
    fun runnerIsVisibleOnEveryFrameWhenOpeningAndReturningToAnEmptyCover() {
        val owner = object : BackHandlerOwner { override val backHandler = BackDispatcher() }
        val home = Child.Created("home", "home")
        val detail = Child.Created("detail", "detail")
        val stack = MutableValue(ChildStack(home))
        lateinit var card: PosterOrigin
        ImageComposeScene(240, 400) {
            PosterStackChildren(stack, owner, { stack.value = ChildStack(home) },
                isList = { it == "home" }, isDetail = { it == "detail" }) { child ->
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    if (child.instance == "home") {
                        card = rememberPosterOrigin("starts", 324, "")!!
                        SauceCoverImage("", Modifier.offset(16.dp, 240.dp).size(80.dp, 100.dp)
                            .then(card.anchor.modifier()), transitionAnchor = card.anchor, preview = card.preview)
                    } else {
                        val anchor = remember { PhotoTransitionAnchor() }
                        SauceCoverImage("", Modifier.offset(48.dp, 30.dp).size(144.dp, 216.dp)
                            .then(anchor.modifier()), transitionAnchor = anchor, preview = posterPreview(324, "", anchor))
                    }
                }
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun checkFrames(phase: String, count: Int) = repeat(count) { frame ->
                scene.render(time).use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    // A plain loading surface or a blank overlay has no green foliage.
                    val visible = (0 until 400 step 6).any { y ->
                        (0 until 240 step 6).any { x ->
                            val pixel = pixels[x, y]
                            pixel.green - pixel.blue > .15f
                        }
                    }
                    assertTrue(visible, "Runner disappeared during $phase, frame $frame")
                }
                time += 16_000_000L
            }
            checkFrames("list", 3)
            card.open { stack.value = ChildStack(detail, listOf(home)) }
            checkFrames("push", 40)
            stack.value = ChildStack(home)
            checkFrames("pop", 40)
        }
    }

    @Test
    fun onePosterDuringPushPopCancellationAndCommit() {
        val dispatcher = BackDispatcher()
        val owner = object : BackHandlerOwner { override val backHandler = dispatcher }
        val home = Child.Created("home", "home")
        val detail = Child.Created("detail", "detail")
        val stack = MutableValue(ChildStack(home))
        var opens = 0
        var pops = 0
        var removed = false
        lateinit var card: PosterOrigin
        lateinit var motion: PosterTransition
        fun open() = card.open { opens++; stack.value = ChildStack(detail, listOf(home)) }
        ImageComposeScene(320, 640) {
            CompositionLocalProvider(LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true)) {
                Box(Modifier.padding(10.dp)) {
                    PosterStackChildren(stack, owner, { pops++; stack.value = ChildStack(home) },
                        isList = { it == "home" }, isDetail = { it == "detail" }) { child ->
                        Box(Modifier.fillMaxSize().background(Color.Black)) {
                            if (child.instance == "home") {
                                motion = LocalPosterList.current!!
                                val other = rememberPosterOrigin("other", 45, "image")!!
                                Box(Modifier.size(36.dp).then(other.anchor.modifier()))
                                if (!removed) {
                                    card = rememberPosterOrigin("page1", 45, "image")!!
                                    card.anchor.updatePainter(poster)
                                    Box(Modifier.offset(100.dp, 440.dp).size(100.dp).then(card.anchor.modifier()).background(Color.Red))
                                }
                            } else {
                                val anchor = remember { PhotoTransitionAnchor() }
                                posterPreview(45, "image", anchor)
                                anchor.updatePainter(poster)
                                Box(Modifier.offset(50.dp, 20.dp).size(200.dp).then(anchor.modifier()).background(Color.Red))
                            }
                        }
                    }
                }
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun render(count: Int) = repeat(count) { scene.render(time).close(); time += 16_000_000L }
            fun redAt(y: Int) = scene.render(time).use { it.toComposeImageBitmap().toPixelMap()[160, y].red > .9f }
            render(4)
            assertTrue(redAt(500))
            card.open { opens++ }
            render(3) // the store delivers its navigation label on a later frame
            open()
            stack.value = ChildStack(detail, listOf(home))
            render(6)
            assertEquals(1, opens)
            assertTrue(motion.moving, "push")
            render(40)
            assertFalse(motion.pending)
            assertTrue(redAt(130))
            val event = BackEvent(swipeEdge = BackEvent.SwipeEdge.RIGHT, touchY = 240f)
            fun drag() {
                assertTrue(dispatcher.startPredictiveBack(event))
                dispatcher.progressPredictiveBack(event.copy(progress = .5f))
                render(6)
            }
            drag()
            assertTrue(motion.moving, "gesture")
            dispatcher.progressPredictiveBack(event.copy(progress = 0f))
            render(4)
            assertTrue(redAt(130), "Returning to the initial position must show the live poster")
            dispatcher.progressPredictiveBack(event.copy(progress = .5f))
            render(4)
            assertTrue(redAt(315))
            assertFalse(redAt(130) || redAt(500))
            dispatcher.cancelPredictiveBack()
            render(40)
            assertEquals(0, pops)
            assertTrue(redAt(130))
            assertNull(motion.preview)
            drag()
            assertTrue(dispatcher.back())
            render(52)
            assertEquals(1, pops)
            assertTrue(redAt(500))
            open()
            render(40)
            stack.value = ChildStack(home)
            render(6)
            assertTrue(motion.moving, "pop")
            render(40)
            assertNull(motion.preview)
            assertTrue(redAt(500))
            open()
            render(40)
            removed = true
            drag()
            assertFalse(motion.moving, "another list cannot take the removed card's place")
            dispatcher.cancelPredictiveBack()
            render(40)
            assertTrue(redAt(130))
        }
        assertNull(motion.preview)
    }
}
