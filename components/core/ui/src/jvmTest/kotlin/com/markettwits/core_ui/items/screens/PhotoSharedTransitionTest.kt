package com.markettwits.core_ui.items.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlinx.coroutines.CompletableDeferred
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class PhotoSharedTransitionTest {
    private val source = Rect(130f, 320f, 259f, 449f)
    private val viewport = Size(390f, 900f)
    private val painter = object : Painter() {
        override val intrinsicSize = Size(600f, 400f)
        override fun DrawScope.onDraw() {
            drawRect(Color(0xFF427956))
            drawRect(Color(0xFFF1B64E), Offset(size.width / 3, 0f), Size(size.width / 3, size.height))
        }
    }
    @Test fun transitionStartsAtTheCropAndRevealsTheOriginalAspectRatioInBothDirections() {
        for (image in listOf(Size(600f, 400f), Size(400f, 600f))) {
            val start = photoTransitionGeometry(source, image, viewport, 0f, 2f)
            assertEquals(source, start.clip)
            assertEquals(source.center, start.image.center)
            assertTrue(start.image.width >= source.width && start.image.height >= source.height)
            assertEquals(2f, start.cornerRadius)
            val end = photoTransitionGeometry(source, image, viewport, 1f, 2f)
            assertEquals(end.clip, end.image)
            assertEquals(Offset(195f, 450f), end.image.center)
            assertEquals(image.width / image.height, end.image.width / end.image.height, .001f)
            assertEquals(0f, end.cornerRadius)
            for (progress in listOf(.1f, .5f, .9f)) {
                val frame = photoTransitionGeometry(source, image, viewport, progress, 2f)
                assertTrue(frame.image.left <= frame.clip.left + .01f && frame.image.right >= frame.clip.right - .01f)
                assertTrue(frame.image.top <= frame.clip.top + .01f && frame.image.bottom >= frame.clip.bottom - .01f)
            }
        }
    }

    @Test fun transitionMatchesALetterboxedProductPhotoAndATopAlignedClubPhoto() {
        val image = Size(400f, 600f)
        val fit = photoTransitionGeometry(source, image, viewport, 0f, 0f, contentScale = ContentScale.Fit)
        assertEquals(source.center, fit.image.center)
        assertEquals(86f, fit.image.width, .001f)
        assertEquals(source.height, fit.image.height, .001f)

        val top = photoTransitionGeometry(source, image, viewport, 0f, 0f, alignment = Alignment.TopCenter)
        assertEquals(source.topLeft, top.image.topLeft)
        assertTrue(top.image.height > source.height)
    }

    @Test fun transitionAnchorTracksTheVisiblePreviewAndClearsWhenItLeavesComposition() {
        val anchor = PhotoTransitionAnchor()
        var attached by mutableStateOf(true)
        var time = System.nanoTime()
        ImageComposeScene(width = 390, height = 900, density = Density(1f)) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                if (attached) {
                    Box(Modifier.offset(36.dp, 60.dp).size(64.dp)
                        .then(anchor.modifier(CircleShape)).background(Color.White))
                    SideEffect { anchor.updatePainter(painter) }
                }
            }
        }.use { scene ->
            scene.render(time).close()
            val preview = assertNotNull(anchor.snapshot())
            assertEquals(Rect(36f, 60f, 100f, 124f), preview.bounds)
            assertEquals(32f, preview.cornerRadiusPx)
            assertSame(painter, preview.painter)
            val setDrawingInViewer = assertNotNull(preview.setDrawingInViewer)
            setDrawingInViewer(true)
            time += 16_000_000L
            scene.render(time).use { assertEquals(Color.Black, it.toComposeImageBitmap().toPixelMap()[68, 92]) }
            setDrawingInViewer(false)
            time += 16_000_000L
            scene.render(time).use { assertEquals(Color.White, it.toComposeImageBitmap().toPixelMap()[68, 92]) }
            attached = false
            Snapshot.sendApplyNotifications()
            repeat(2) {
                time += 16_000_000L
                scene.render(time).close()
            }
            assertNull(anchor.snapshot())
        }
    }

    @Test fun clippedPreviewRevealsTheHiddenPartOfTheImageDuringTheTransition() {
        val bounds = Rect(120f, -60f, 260f, 80f)
        val visibleBounds = Rect(120f, 0f, 260f, 80f)
        val anchor = PhotoTransitionSource(bounds, painter, visibleBounds = visibleBounds)
        val geometry = photoTransitionGeometry(bounds, painter.intrinsicSize, viewport, .5f, 0f)
        val x = geometry.clip.center.x.toInt()
        val y = geometry.clip.top.toInt()
        ImageComposeScene(width = 390, height = 900) {
            Box(Modifier.fillMaxSize().background(Color.Magenta)) {
                PhotoSharedTransition(anchor, .5f, Offset.Zero, Modifier.fillMaxSize())
            }
        }.use { scene ->
            scene.render(System.nanoTime()).use { frame ->
                val pixels = frame.toComposeImageBitmap().toPixelMap()
                assertEquals(Color.Magenta, pixels[x, y + 12])
                assertEquals(Color(0xFFF1B64E), pixels[x, y + 42])
            }
        }
    }
    @Test fun albumRemainsVisibleAtTheStartAndViewerControlsAppearOnlyAfterThePhotoExpands() {
        var time = System.nanoTime()
        ImageComposeScene(width = 390, height = 900) {
            SauceTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize().background(Color.Magenta)) {
                    PhotoViewerContent(List(4) { "" }, 0, "Фото", 4, false, {}, {}, {},
                        transitionSource = PhotoTransitionSource(source, painter, 2f))
                }
            }
        }.use { scene ->
            fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
            fun hasClose() = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }.any {
                "Закрыть фото" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            }
            scene.render(time).use { frame ->
                val pixel = frame.toComposeImageBitmap().toPixelMap()[5, 280]
                assertEquals(Color.Magenta, pixel, "The first frame must retain the album, without a fullscreen viewer backdrop")
            }
            assertFalse(hasClose(), "The toolbar must not appear before the image transition")
            repeat(3) { time += 30_000_000; scene.render(time).close(); assertFalse(hasClose()) }
            repeat(16) { time += 40_000_000; scene.render(time).close() }
            assertTrue(hasClose())
        }
    }
    @Test fun closePreparesTheCurrentThumbnailBeforeAnimatingAndDismissing() {
        var prepared = -1
        var dismissed = -1
        val anchor = PhotoTransitionSource(source, painter, 2f)
        var time = System.nanoTime()
        ImageComposeScene(width = 390, height = 900) {
            SauceTheme(darkTheme = true) {
                PhotoViewerContent(List(4) { "" }, 2, "Фото", 4, false, {}, {}, { dismissed = it },
                    transitionSource = anchor, prepareReturn = { index -> prepared = index; anchor })
            }
        }.use { scene ->
            repeat(16) { time += 40_000_000; scene.render(time).close() }
            fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
            var close = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }.first {
                "Закрыть фото" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            }
            while (!close.config.contains(SemanticsActions.OnClick)) close = checkNotNull(close.parent)
            assertTrue(close.config[SemanticsActions.OnClick].action!!.invoke())
            repeat(16) { time += 40_000_000; scene.render(time).close() }
            assertEquals(2, prepared)
            assertEquals(2, dismissed)
        }
    }
    @Test fun systemBackWithHiddenControlsPreparesTheReturnOnceAndDismissesOnlyAfterTheTransition() {
        var request by mutableIntStateOf(0)
        var prepares = 0
        var dismisses = 0
        var returnedIndex = -1
        val ready = CompletableDeferred<Unit>()
        val anchor = PhotoTransitionSource(source, painter, 2f)
        var time = System.nanoTime()
        ImageComposeScene(width = 390, height = 900) {
            SauceTheme(darkTheme = true) {
                PhotoViewerContent(List(4) { "" }, 2, "Фото", 4, false, {}, {}, {
                    dismisses++; returnedIndex = it
                }, transitionSource = anchor, closeRequest = request, prepareReturn = { index ->
                    assertEquals(2, index)
                    prepares++
                    ready.await()
                    anchor
                })
            }
        }.use { scene ->
            fun frames(count: Int) { repeat(count) { time += 16_000_000L; scene.render(time).close() } }
            fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
            fun nodes() = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            frames(40)
            var image = nodes().first { "Просмотр фотографии" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            while (!image.config.contains(SemanticsActions.OnClick)) image = checkNotNull(image.parent)
            assertTrue(image.config[SemanticsActions.OnClick].action!!.invoke())
            frames(16)
            assertFalse(nodes().any { "Закрыть фото" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() })
            request++; frames(4)
            assertEquals(1, prepares)
            assertEquals(0, dismisses, "Keep the viewer mounted while restoring the return destination")
            request++; frames(4)
            assertEquals(1, prepares, "Repeated system Back must join the active close")
            ready.complete(Unit); frames(4)
            assertEquals(0, dismisses, "The shared image must finish shrinking before removing the overlay")
            frames(30)
            assertEquals(1, dismisses)
            assertEquals(2, returnedIndex)
        }
    }

    @Test fun closeKeepsTheTransitionImageUntilTheHostHasDrawnTheRestoredThumbnail() {
        val hostFrame = CompletableDeferred<Unit>()
        val anchor = PhotoTransitionAnchor()
        var open by mutableStateOf(false)
        var request by mutableIntStateOf(0)
        var waitingForHost = false
        var thumbnailDrawn = false
        val photoCenter = source.center
        val previewColor = Color(0xFFF1B64E)
        val fullImage = object : Painter() {
            override val intrinsicSize = painter.intrinsicSize
            override fun DrawScope.onDraw() = drawRect(Color.Cyan)
        }
        var time = System.nanoTime()
        ImageComposeScene(width = 390, height = 900, density = Density(1f)) {
            SauceTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize().background(Color.Magenta)) {
                    Box(Modifier.offset(source.left.dp, source.top.dp).size(source.width.dp)
                        .then(anchor.modifier()).drawWithContent {
                            thumbnailDrawn = true
                            drawContent()
                        }.background(previewColor))
                    SideEffect { anchor.updatePainter(painter) }
                    if (open) {
                        PhotoViewerContent(listOf(""), 0, null, 1, false, {}, {}, { open = false },
                            transitionSource = anchor.snapshot()?.copy(painter = fullImage),
                            prepareReturn = { anchor.snapshot() },
                            closeRequest = request, awaitHostFrame = {
                                waitingForHost = true
                                hostFrame.await()
                            }, painter = fullImage)
                    }
                }
            }
        }.use { scene ->
            fun frame(): Color {
                Snapshot.sendApplyNotifications()
                time += 16_000_000L
                return scene.render(time).use { it.toComposeImageBitmap().toPixelMap()[photoCenter.x.toInt(), photoCenter.y.toInt()] }
            }

            assertEquals(previewColor, frame())
            open = true
            repeat(40) { frame() }
            thumbnailDrawn = false
            request++
            repeat(32) { frame() }
            assertTrue(waitingForHost)
            assertTrue(thumbnailDrawn)
            assertTrue(open)
            assertEquals(Color.Cyan, frame())
            hostFrame.complete(Unit)
            repeat(12) {
                val pixel = frame()
                assertTrue(pixel.green > .65f, "The thumbnail briefly disappeared: $pixel")
            }
            assertFalse(open)
            assertEquals(previewColor, frame())
        }
    }

    @Test fun transitionFramesRenderTheSamePhotoAcrossTheDialogBoundary() {
        for (progress in listOf(0f, .5f, 1f)) {
            ImageComposeScene(width = 390, height = 900) {
                PhotoSharedTransition(PhotoTransitionSource(source, painter, 2f), progress, Offset.Zero, Modifier.fillMaxSize())
            }.use { scene ->
                scene.render(System.nanoTime()).use { image -> image.encodeToData()!!.use { data ->
                    File("build/design-system/photo-shared-${(progress * 100).toInt()}.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                } }
            }
        }
    }
}
