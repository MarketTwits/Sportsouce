package com.markettwits.core_ui.items.image

import com.markettwits.core_ui.items.theme.LocalWebRendering
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Density
import coil3.*
import coil3.decode.DataSource
import coil3.network.HttpException
import coil3.network.NetworkResponse
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import javax.imageio.ImageIO
import kotlin.test.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalComposeUiApi::class)
class AlbumImageLoadingTest {
    @Test fun placeholderStopsAtBestCachedSizeWithoutProbingDuplicates() {
        val photo = AlbumPhoto("https://cdn.sportsauce.ru/live/poster.jpg?v=2")
        val tiny = photo.url(AlbumImageSize.Preview)
        val full = photo.originalKey(AlbumImageSize.Full)
        val checked = mutableListOf<String>()
        assertEquals(full, photo.placeholder(AlbumImageSize.Grid, tiny) { checked.add(it); it == full })
        assertEquals(listOf(full), checked)
        checked.clear()
        assertEquals(tiny, photo.placeholder(AlbumImageSize.Full, tiny) { checked.add(it); false })
        assertEquals(checked.distinct(), checked)
        assertEquals(6, checked.size)
    }

    private val source = "https://cdn.sportsauce.ru/live/photo.jpg"

    @Test
    fun coilDecodesPngThroughTheRuntimeSkikoVersion() = runBlocking {
        val context = PlatformContext.INSTANCE
        val loader = ImageLoader.Builder(context).build()
        try {
            val png = ByteArrayOutputStream().use { output ->
                assertTrue(ImageIO.write(BufferedImage(9, 6, BufferedImage.TYPE_INT_ARGB), "png", output))
                output.toByteArray()
            }
            val result = assertIs<SuccessResult>(loader.execute(ImageRequest.Builder(context).data(png).build()))
            assertEquals(9, result.image.width)
            assertEquals(6, result.image.height)
        } finally {
            loader.shutdown()
        }
    }

    @Test fun coverSamplesOnlyTheFinalImageWithoutAnotherRequest() = runBlocking<Unit> {
        val high = CompletableDeferred<Image>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { url -> if ("rs:fit:48:" in url) red(48) else high.await() }
        val colors = mutableListOf<Color>()
        try {
            ImageComposeScene(200, 200) {
                SauceTheme {
                    AlbumImage(source, AlbumImageSize.Cover, Modifier.fillMaxSize(), imageLoader = loader,
                        onCoverColor = { if (it != Color.Unspecified) colors.add(it) })
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[100, 100].red > .95f && it[100, 100].blue < .05f }
                assertTrue(colors.isEmpty())
                high.complete(blue(960))
                frames.until { it[100, 100].blue > .95f }
                assertEquals(listOf(Color.Blue), colors)
                assertEquals(1, requests.count { it == albumImageUrl(source, AlbumImageSize.Cover) })
                assertEquals(2, requests.size)
            }
        } finally { loader.shutdown() }
    }

    @Test fun fastGridResultSkipsSpeculativeTinyRequest() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { blue(480) }
        try {
            ImageComposeScene(200, 200) {
                SauceTheme { AlbumImage(source, AlbumImageSize.Grid, Modifier.fillMaxSize(), imageLoader = loader) }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[100, 100].blue > .95f }
                delay(120)
                frames.next()
                assertEquals(listOf(albumImageUrl(source, AlbumImageSize.Grid)), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun tinyPreviewAppearsBeforeTheGridImageAndRefinesWithoutBlankFrames() = runBlocking<Unit> {
        checkGridPreview(web = false, effects = SauceEffects.Full)
        checkGridPreview(web = false, effects = SauceEffects.Minimal)
        checkGridPreview(web = true, effects = SauceEffects.Full)
        checkGridPreview(web = true, effects = SauceEffects.Minimal)
    }

    private suspend fun checkGridPreview(web: Boolean, effects: SauceEffects) {
        val high = CompletableDeferred<Image>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { url -> if ("rs:fit:48:" in url) red(48) else high.await() }
        var mount by mutableIntStateOf(0)
        try {
            ImageComposeScene(width = 200, height = 200) {
                CompositionLocalProvider(LocalWebRendering provides web) {
                    SauceEffectsProvider(effects) {
                        SauceTheme {
                            key(mount) { AlbumImage(source, AlbumImageSize.Grid, Modifier.fillMaxSize(), imageLoader = loader) }
                        }
                    }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[100, 100].red > .95f && it[100, 100].blue < .05f }
                assertTrue(requests.contains(albumImageUrl(source, AlbumImageSize.Preview)))
                assertTrue(requests.contains(albumImageUrl(source, AlbumImageSize.Grid)))
                assertFalse(requests.contains(source))
                high.complete(blue(480))
                var sawBlend = false
                frames.until { pixels ->
                    val p = pixels[100, 100]
                    assertTrue(p.red + p.blue > .9f, "Refining the preview must never reveal a blank frame")
                    if (p.red > .1f && p.blue > .1f) sawBlend = true
                    p.blue > .95f && p.red < .05f
                }
                assertEquals(!web || effects != SauceEffects.Minimal, sawBlend, "web=$web, effects=$effects")
                val fetched = requests.size
                mount++
                frames.until { it[100, 100].blue > .95f }
                repeat(8) { frames.next() }
                assertEquals(fetched, requests.size, "Reopening a cached image must not fetch it again")
            }
        } finally { loader.shutdown() }
    }

    @Test fun fullscreenLoadsProxyAndOriginalTogetherThenFadesIntoOriginalQuality() = runBlocking<Unit> {
        val full = CompletableDeferred<Image>()
        val original = CompletableDeferred<Image>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { url ->
            when {
                url == source -> original.await()
                "rs:fit:1600:" in url -> full.await()
                else -> red(480)
            }
        }
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme { AlbumImage(source, AlbumImageSize.Full, Modifier.fillMaxSize(), imageLoader = loader, loadOriginal = true) }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.contains(source) && requests.contains(albumImageUrl(source, AlbumImageSize.Full)) }
                frames.until { it[100, 100].red > .95f }
                full.complete(blue(1600))
                frames.until { it[100, 100].blue > .95f }
                original.complete(green(4000))
                var sawBlend = false
                frames.until {
                    val p = it[100, 100]
                    assertTrue(p.blue + p.green > .9f, "The original must replace the optimized image without a blank frame")
                    if (p.blue > .1f && p.green > .1f) sawBlend = true
                    p.green > .95f
                }
                assertTrue(sawBlend)
                assertNotNull(loader.memoryCache!![MemoryCache.Key(albumOriginalMemoryKey(source, AlbumImageSize.Full))])
            }
        } finally { loader.shutdown() }
    }

    @Test fun gridBypassesFailedProxyAndKeepsThePreviewUntilOriginalArrives() = runBlocking<Unit> {
        val original = CompletableDeferred<Image>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { url ->
            when {
                url == source -> original.await()
                "rs:fit:48:" in url -> red(48)
                else -> throw HttpException(NetworkResponse(code = 422))
            }
        }
        var errorShown = false
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme { AlbumImage(source, AlbumImageSize.Grid, Modifier.fillMaxSize(), imageLoader = loader,
                    error = { _, _ -> errorShown = true }) }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[100, 100].red > .95f && requests.contains(source) }
                assertFalse(errorShown, "Proxy failure is recoverable while the original is loading")
                original.complete(blue(480))
                frames.until { it[100, 100].blue > .95f }
                assertFalse(errorShown)
                assertEquals(1, requests.count { it == source })
            }
        } finally { loader.shutdown() }
    }

    @Test fun bothSourcesFailRetainingPreviewAndRetryCanRecover() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        var recover = false
        val loader = loader(requests) { url ->
            when {
                recover -> blue(1600)
                "rs:fit:48:" in url -> red(48)
                url == source -> throw IOException("Unavailable")
                else -> throw HttpException(NetworkResponse(code = 422))
            }
        }
        var retry: (() -> Unit)? = null
        var previewOnError = false
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme { AlbumImage(source, AlbumImageSize.Full, Modifier.fillMaxSize(), imageLoader = loader,
                    error = { hasPreview, action -> previewOnError = hasPreview; retry = action }) }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { retry != null && it[100, 100].red > .95f }
                assertTrue(previewOnError)
                assertTrue(requests.contains(source))
                recover = true
                checkNotNull(retry).invoke()
                frames.until { it[100, 100].blue > .95f }
            }
        } finally { loader.shutdown() }
    }

    @Test fun originalFailureDoesNotHideASuccessfulProxyImage() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { url -> if (url == source) throw IOException("CDN unavailable") else blue(1600) }
        var errorShown = false
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme { AlbumImage(source, AlbumImageSize.Full, Modifier.fillMaxSize(), imageLoader = loader,
                    loadOriginal = true, error = { _, _ -> errorShown = true }) }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[100, 100].blue > .95f && requests.contains(source) }
                repeat(10) { frames.next() }
                assertFalse(errorShown)
            }
        } finally { loader.shutdown() }
    }

    @Test fun slowProxyDoesNotTriggerAnOriginalAndCancelsOnDisposal() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val cancelled = CompletableDeferred<Unit>()
        val loader = loader(requests) {
            try { kotlinx.coroutines.awaitCancellation() }
            finally { cancelled.complete(Unit) }
        }
        try {
            ImageComposeScene(width = 200, height = 200) {
                val photo = androidx.compose.runtime.remember { AlbumPhoto(source) }
                rememberAlbumImageLoad(photo, photo.url(AlbumImageSize.Grid), AlbumImageSize.Grid,
                    photo.url(AlbumImageSize.Preview), false, loader)
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.isNotEmpty() }
                delay(4100)
                frames.next()
                assertEquals(listOf(albumImageUrl(source, AlbumImageSize.Grid)), requests.toList())
            }
            kotlinx.coroutines.withTimeout(1500) { cancelled.await() }
        } finally { loader.shutdown() }
    }

    @Test fun fullQualityFetchIsCancelledWhenThePhotoStopsBeingActive() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val cancelled = CompletableDeferred<Unit>()
        val loader = loader(requests) { url ->
            if (url == source) {
                try { kotlinx.coroutines.awaitCancellation() }
                finally { cancelled.complete(Unit) }
            } else blue(1600)
        }
        var active by mutableStateOf(true)
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme { AlbumImage(source, AlbumImageSize.Full, Modifier.fillMaxSize(), imageLoader = loader, loadOriginal = active) }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.contains(source) && it[100, 100].blue > .95f }
                active = false
                frames.until { cancelled.isCompleted }
                assertTrue(frames.next()[100, 100].blue > .95f)
            }
        } finally { loader.shutdown() }
    }

    @Test fun cachedOriginalRemountsWithoutProxyAndLateProxyCannotDowngradeIt() = runBlocking<Unit> {
        val proxy = CompletableDeferred<Image>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { url -> if (url == source) green(4000) else proxy.await() }
        var mount by mutableIntStateOf(0)
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme { key(mount) {
                    AlbumImage(source, AlbumImageSize.Full, Modifier.fillMaxSize(), imageLoader = loader, loadOriginal = true)
                } }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[100, 100].green > .95f && requests.contains(albumImageUrl(source, AlbumImageSize.Full)) }
                proxy.complete(blue(1600))
                repeat(12) { assertTrue(frames.next()[100, 100].green > .95f, "A late proxy response must never replace the original") }
                val fetched = requests.size
                mount++
                frames.until { it[100, 100].green > .95f }
                repeat(8) { frames.next() }
                assertEquals(fetched, requests.size, "The cached original must be reused without another network request")
            }
        } finally { loader.shutdown() }
    }

    @Test fun returningToAnUnloadedGridTileReusesTheViewedImageImmediately() = runBlocking<Unit> {
        val pendingGrid = CompletableDeferred<Image>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { pendingGrid.await() }
        loader.memoryCache!![MemoryCache.Key(albumImageUrl(source, AlbumImageSize.Full))] = MemoryCache.Value(blue(1600))
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme { AlbumImage(source, AlbumImageSize.Grid, Modifier.fillMaxSize(), imageLoader = loader) }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[100, 100].blue > .95f }
                assertFalse(requests.contains(albumImageUrl(source, AlbumImageSize.Preview)))
                assertFalse(requests.contains(source))
            }
        } finally { loader.shutdown() }
    }

    @Test fun firstNetworkImageFadesInButMemoryCacheRemountDoesNotReplayTheFade() = runBlocking<Unit> {
        val pending = CompletableDeferred<Image>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests) { pending.await() }
        var mount by mutableIntStateOf(0)
        try {
            ImageComposeScene(width = 200, height = 200) {
                SauceTheme {
                    Box(Modifier.fillMaxSize().background(Color.Black)) {
                        key(mount) { AlbumImage(source, AlbumImageSize.Preview, Modifier.fillMaxSize(), imageLoader = loader, loading = {}) }
                    }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.isNotEmpty() }
                assertEquals(0f, frames.next()[100, 100].blue)
                pending.complete(blue(48))
                var sawFade = false
                frames.until {
                    val b = it[100, 100].blue
                    if (b in .05f.. .9f) sawFade = true
                    b > .99f
                }
                assertTrue(sawFade, "A first network image must also fade in, without requiring an existing preview")
                mount++
                frames.until { it[100, 100].blue > .99f }
                repeat(10) { assertTrue(frames.next()[100, 100].blue > .99f, "Cached remount must remain visible") }
                assertEquals(1, requests.size)
            }
        } finally { loader.shutdown() }
    }

    @Test fun sharedPreviewSurvivesSlowLoadWithoutReplayingTheFade() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val pending = CompletableDeferred<Image>()
        val loader = loader(requests) { pending.await() }
        var showing by mutableStateOf(true)
        try {
            ImageComposeScene(120, 160) {
                SauceTheme(darkTheme = true) {
                    SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader,
                        preview = if (showing) androidx.compose.ui.graphics.painter.ColorPainter(Color.Red) else null)
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.isNotEmpty() && it[60, 80].red > .99f }
                showing = false
                repeat(6) { assertTrue(frames.next()[60, 80].red > .99f) }
                pending.complete(blue(256))
                frames.until {
                    val pixel = it[60, 80]
                    assertTrue(pixel.red > .99f || pixel.blue > .99f)
                    pixel.blue > .99f
                }
                assertEquals(listOf(source), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun failedDetailRequestNeverReplacesTheMatchingPreviewWithTheRunner() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val pending = CompletableDeferred<Image>()
        val loader = loader(requests) { pending.await() }
        val anchor = PhotoTransitionAnchor()
        val preview = androidx.compose.ui.graphics.painter.ColorPainter(Color.Red)
        var showing by mutableStateOf(true)
        try {
            ImageComposeScene(120, 160) {
                SauceTheme(darkTheme = true) {
                    SauceCoverImage(source, Modifier.fillMaxSize().then(anchor.modifier()), transitionAnchor = anchor,
                        imageLoader = loader, preview = preview.takeIf { showing })
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.isNotEmpty() && it[60, 80].red > .99f }
                showing = false
                pending.completeExceptionally(IOException("offline"))
                frames.until {
                    assertEquals(Color.Red, it[60, 80])
                    anchor.posterFallback != null
                }
                repeat(12) { assertEquals(Color.Red, frames.next()[60, 80]) }
                assertEquals(listOf(source), requests.toList())
            }
            assertNull(anchor.posterFallback)
        } finally { loader.shutdown() }
    }

    @Test fun runnerStaysVisibleWhenTheCardIsRecreatedAndTheRetryIsStillPending() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val retry = CompletableDeferred<Image>()
        val loader = loader(requests) {
            if (requests.size == 1) throw IOException("offline")
            retry.await()
        }
        var generation by mutableIntStateOf(0)
        var url by mutableStateOf("")
        val anchor = PhotoTransitionAnchor()
        try {
            ImageComposeScene(120, 160) {
                SauceTheme(darkTheme = false) {
                    key(generation) {
                        SauceCoverImage(url, Modifier.fillMaxSize().then(anchor.modifier()),
                            transitionAnchor = anchor, imageLoader = loader)
                    }
                }
            }.use { scene ->
                val frames = Frames(scene)
                val runner = frames.next()
                fun assertRunner(frame: PixelMap) {
                    for (x in 12..108 step 12) assertEquals(runner[x, 80], frame[x, 80], "Runner disappeared at x=$x")
                }
                // Recreate with the preloaded bitmap and compare it to the cold resource.
                DefaultImages.prepareStartPlaceholder()
                generation++
                assertRunner(frames.next())
                assertTrue(requests.isEmpty())
                generation++
                url = source
                frames.until { requests.size == 1 && anchor.posterFallback != null && it[60, 80] == runner[60, 80] }
                generation++
                repeat(8) { assertRunner(frames.next()) }
                assertEquals(2, requests.size)
                retry.complete(blue(256))
                frames.until { it[60, 80].blue > .99f }
                assertNotNull(anchor.snapshot())
                generation++
                repeat(5) { assertEquals(Color.Blue, frames.next()[60, 80]) }
            }
        } finally { loader.shutdown() }
    }

    @Test fun latePosterAndRepeatedFailureNeverBlankAStartCard() = runBlocking<Unit> {
        for (small in listOf(false, true)) {
            for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
                val requests = ConcurrentLinkedQueue<String>()
                val first = CompletableDeferred<Image>()
                val second = CompletableDeferred<Image>()
                val loader = loader(requests) { if (requests.size == 1) first.await() else second.await() }
                var generation by mutableIntStateOf(0)
                var url by mutableStateOf("")
                try {
                    ImageComposeScene(120, 160, density = Density(1f, 2f)) {
                        SauceTheme(colors = palette, darkTheme = palette !== LightSauceColors) {
                            CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                                key(generation) {
                                    if (small) StartThumbnail(url, Modifier.fillMaxSize(), loader)
                                    else SauceCoverImage(url, Modifier.fillMaxSize(), imageLoader = loader)
                                }
                            }
                        }
                    }.use { scene ->
                        val frames = Frames(scene)
                        val runner = frames.next()
                        suspend fun checkFrames(phase: String) {
                            repeat(8) {
                                val frame = frames.next()
                                for (x in 12..108 step 12) {
                                    assertEquals(runner[x, 80], frame[x, 80], "$phase, frame=$it, thumbnail=$small")
                                }
                            }
                        }
                        url = "https://example.org/late.jpg"
                        checkFrames("The empty slot received a URL")
                        first.completeExceptionally(IOException("offline"))
                        checkFrames("First failure")
                        generation++
                        checkFrames("Re-entering the list")
                        second.completeExceptionally(IOException("still offline"))
                        checkFrames("Repeated failure")
                        assertEquals(listOf(url, url), requests.toList())
                    }
                } finally { loader.shutdown() }
            }
        }
    }

    @Test fun coverUsesOneRequestAndKeepsTheCachedImageVisibleOnRemount() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val pending = CompletableDeferred<Image>()
        val loader = loader(requests) { pending.await() }
        var mount by mutableIntStateOf(0)
        var sampled = Color.Unspecified
        try {
            ImageComposeScene(120, 160) {
                SauceTheme(darkTheme = true) {
                    key(mount) {
                        SauceCoverImage(source, Modifier.fillMaxSize(), onCoverColor = { sampled = it }, imageLoader = loader)
                    }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.isNotEmpty() }
                val surface = frames.next()[60, 80]
                assertEquals(DarkSauceColors.surfaceSubtle, surface)
                pending.complete(blue(256))
                var intermediate = false
                frames.until {
                    val pixel = it[60, 80]
                    if (pixel.blue > surface.blue + .02f && pixel.blue < .98f) intermediate = true
                    pixel.blue > .99f
                }
                assertTrue(intermediate, "A fresh cover should fade from the theme surface")
                assertTrue(sampled.blue > .95f, "Sample the actual image, not the loading background")
                mount++
                repeat(6) { assertTrue(frames.next()[60, 80].blue > .99f, "Cache hit replayed the transition") }
                assertEquals(listOf(source), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun coverMissingAndFailedUrlsShareFallbackAndClearThePreviousPreview() = runBlocking<Unit> {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val requests = ConcurrentLinkedQueue<String>()
            val anchor = PhotoTransitionAnchor()
            val loader = loader(requests) { if (it.startsWith(source)) red(192) else throw IOException("offline") }
            var url by mutableStateOf("  ")
            try {
                ImageComposeScene(96, 128, density = Density(1f, 2f)) {
                    SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                        CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                            SauceCoverImage(url, Modifier.fillMaxSize().then(anchor.modifier()),
                                transitionAnchor = anchor, imageLoader = loader)
                        }
                    }
                }.use { scene ->
                    val frames = Frames(scene)
                    val fallback = frames.next()
                    assertNotNull(anchor.posterSnapshot(), "The runner must remain visible during the stack transition")
                    assertTrue(requests.isEmpty())
                    assertNull(anchor.snapshot())
                    repeat(4) { index ->
                        url = if (index == 0) source else "$source?v=$index"
                        frames.until { it[48, 64].red > .99f && it[48, 64].green < .01f }
                        assertNotNull(anchor.snapshot())
                        url = "https://cdn.sportsauce.ru/missing-$index.jpg"
                        val expected = (index + 1) * 2
                        frames.until { frame ->
                            requests.size == expected && (10..80 step 10).all { x -> frame[x, 64] == fallback[x, 64] }
                        }
                        assertNull(anchor.snapshot())
                        assertNotNull(anchor.posterSnapshot(), "Missing transition fallback on attempt $index")
                        assertEquals(expected, requests.size)
                    }
                }
            } finally { loader.shutdown() }
        }
    }

    @Test fun viewportSlowPosterUpgradesOnceWhenSettledWithoutBlanking() = runBlocking {
        var position by mutableStateOf(ImageViewport.Visible)
        val requests = ConcurrentLinkedQueue<String>()
        val link = ImageThroughput()
        val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
        repeat(2) { link.record(generation, 65536, 1200) }
        val sharp = CompletableDeferred<Image>()
        val loader = loader(requests, link = link) { url ->
            if ("rs:fit:320:" in url) red(320) else sharp.await()
        }
        try {
            ImageComposeScene(720, 340) {
                CompositionLocalProvider(LocalImageViewport provides { position }) {
                    SauceTheme { SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader) }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[300, 150].red > .95f && it[300, 150].blue < .1f }
                position = ImageViewport.Hidden
                frames.next()
                repeat(2) { link.record(generation, 65536, 50) }
                repeat(3) { frames.next() }
                assertEquals(listOf(imageVariant(source, 320)), requests.toList())
                position = ImageViewport.Visible
                frames.until {
                    assertTrue(it[300, 150].red > .95f)
                    requests.size == 2
                }
                sharp.complete(blue(800))
                frames.until { it[300, 150].blue > .95f && it[300, 150].red < .1f }
                repeat(2) { link.record(generation, 65536, 1000) }
                repeat(2) { link.record(generation, 65536, 40) }
                repeat(3) { frames.next() }
                assertEquals(listOf(imageVariant(source, 320), imageVariant(source, 800)), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun parkedTabSkipsNewCoversAndThumbnailsUntilItReturns() = runBlocking {
        var active by mutableStateOf(false)
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests, link = ImageThroughput()) { blue(960) }
        try {
            ImageComposeScene(180, 160) {
                CompositionLocalProvider(LocalImageTabActive provides rememberUpdatedState(active)) {
                    SauceTheme {
                        SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader)
                        StartThumbnail("$source?v=2", Modifier.fillMaxSize(), imageLoader = loader)
                    }
                }
            }.use { scene ->
                val frames = Frames(scene)
                repeat(12) { frames.next() }
                assertEquals(emptyList(), requests.toList(), "A retained tab started network work")
                active = true
                frames.until { requests.size >= 2 && it[90, 80].blue > .95f && it[90, 80].red < .05f }
                assertEquals(setOf(imageVariant(source, 240), imageVariant("$source?v=2", 480)), requests.toSet())
                assertEquals(2, requests.size)
            }
        } finally { loader.shutdown() }
    }

    @Test fun parkedTabStopsInFlightResizeAndRestartsWithoutShowingError() = runBlocking {
        var active by mutableStateOf(true)
        val cancelled = CompletableDeferred<Unit>()
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests, link = ImageThroughput()) {
            if (requests.size == 1) {
                try { kotlinx.coroutines.awaitCancellation() } finally { cancelled.complete(Unit) }
            }
            blue(240)
        }
        try {
            ImageComposeScene(180, 160) {
                CompositionLocalProvider(LocalImageTabActive provides rememberUpdatedState(active)) {
                    SauceTheme { SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader) }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.isNotEmpty() }
                active = false
                repeat(12) { frames.next() }
                assertTrue(cancelled.isCompleted, "Resize kept downloading in the parked tab")
                active = true
                frames.until { it[90, 80].blue > .95f && it[90, 80].red < .05f }
                assertEquals(listOf(imageVariant(source, 240), imageVariant(source, 240)), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun parkedTabSuspendsOriginalAndResumesWithoutAnError() = runBlocking {
        for (album in listOf(false, true)) {
            var active by mutableStateOf(true)
            val cancelled = CompletableDeferred<Unit>()
            val requests = ConcurrentLinkedQueue<String>()
            val loader = loader(requests, link = ImageThroughput()) { url ->
                if (url != source) throw HttpException(NetworkResponse(code = 422))
                if (requests.count { it == source } == 1) {
                    try { kotlinx.coroutines.awaitCancellation() } finally { cancelled.complete(Unit) }
                }
                blue(480)
            }
            try {
                ImageComposeScene(180, 160) {
                    CompositionLocalProvider(LocalImageTabActive provides rememberUpdatedState(active)) {
                        SauceTheme {
                            if (album) AlbumImage(source, AlbumImageSize.Grid, Modifier.fillMaxSize(),
                                imageLoader = loader, error = { _, _ -> error("Cancellation reached UI") })
                            else SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader)
                        }
                    }
                }.use { scene ->
                    val frames = Frames(scene)
                    frames.until { source in requests }
                    active = false
                    frames.until { cancelled.isCompleted }
                    repeat(3) { frames.next() }
                    assertEquals(1, requests.count { it == source })
                    active = true
                    frames.until { it[90, 80].blue > .95f && it[90, 80].red < .1f }
                    assertEquals(2, requests.count { it == source })
                }
            } finally { loader.shutdown() }
        }
    }

    @Test fun viewportFastScrollShowsPosterBeforeSamplingAndSkipsDepartedCards() = runBlocking {
        var position by mutableStateOf(ImageViewport.Fast)
        val requests = ConcurrentLinkedQueue<String>()
        val colors = mutableListOf<Color>()
        val loader = loader(requests, variants = true) { blue(800) }
        try {
            ImageComposeScene(720, 340) {
                CompositionLocalProvider(LocalImageViewport provides { position }) {
                    SauceTheme {
                        SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader,
                            onCoverColor = { colors.add(it) })
                    }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[300, 150].blue > .95f && it[300, 150].red < .1f }
                assertTrue(colors.isEmpty())
                position = ImageViewport.Hidden
                frames.next()
                assertTrue(colors.isEmpty())
                position = ImageViewport.Visible
                frames.until { colors.isNotEmpty() }
                assertEquals(listOf(Color.Blue), colors)
                assertEquals(listOf(imageVariant(source, 800)), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun albumViewportWarmsOnlyTheTileAndPromotesWithoutAnotherGet() = runBlocking {
        var position by mutableStateOf(ImageViewport.Hidden)
        val requests = ConcurrentLinkedQueue<String>()
        val tile = albumImageUrl(source, AlbumImageSize.Grid)
        val tiny = albumImageUrl(source, AlbumImageSize.Preview)
        val high = CompletableDeferred<Image>()
        val loader = loader(requests, link = ImageThroughput()) { url ->
            if (url == tiny) red(48) else high.await()
        }
        try {
            ImageComposeScene(180, 180) {
                CompositionLocalProvider(LocalImageViewport provides { position }) {
                    SauceTheme { AlbumImage(source, AlbumImageSize.Grid, Modifier.fillMaxSize(), imageLoader = loader) }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.next()
                delay(150)
                repeat(3) { frames.next() }
                assertEquals(emptyList(), requests.toList(), "Hidden tile")
                position = ImageViewport.Ahead
                frames.until { tile in requests }
                delay(150)
                repeat(3) { frames.next() }
                assertEquals(listOf(tile), requests.toList(), "Only one speculative request")
                position = ImageViewport.Visible
                frames.until { it[90, 90].red > .95f && it[90, 90].blue < .05f }
                high.complete(blue(480))
                frames.until { it[90, 90].blue > .95f && it[90, 90].red < .05f }
                assertEquals(listOf(tile, tiny), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun albumViewportRejectsSpeculativeOriginalAfterProxyFailure() = runBlocking {
        var position by mutableStateOf(ImageViewport.Ahead)
        val requests = ConcurrentLinkedQueue<String>()
        val tile = albumImageUrl(source, AlbumImageSize.Grid)
        val loader = loader(requests, link = ImageThroughput()) { url ->
            if (url == tile) throw HttpException(NetworkResponse(code = 422))
            if (url == source) green(480) else red(48)
        }
        try {
            ImageComposeScene(180, 180) {
                CompositionLocalProvider(LocalImageViewport provides { position }) {
                    SauceTheme { AlbumImage(source, AlbumImageSize.Grid, Modifier.fillMaxSize(), imageLoader = loader) }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { tile in requests }
                repeat(12) { frames.next() }
                assertEquals(listOf(tile), requests.toList(), "An off-screen tile must never start the original")
                position = ImageViewport.Visible
                frames.until { it[90, 90].green > .95f && it[90, 90].red < .05f }
                assertEquals(1, requests.count { it == source })
            }
        } finally { loader.shutdown() }
    }

    @Test fun viewportPromotesOneRequestAndOnlyShowsPreviewOnScreen() = runBlocking {
        var position by mutableStateOf(ImageViewport.Hidden)
        val requests = ConcurrentLinkedQueue<String>()
        val high = CompletableDeferred<Image>()
        val loader = loader(requests, variants = true) { url ->
            if ("rs:fit:48:" in url) red(48) else high.await()
        }
        try {
            ImageComposeScene(720, 340) {
                CompositionLocalProvider(LocalImageViewport provides { position }) {
                    SauceTheme { SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader) }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.next()
                delay(180)
                frames.next()
                assertTrue(requests.isEmpty())
                position = ImageViewport.Ahead
                frames.until { requests.isNotEmpty() }
                delay(180)
                frames.next()
                assertEquals(listOf(imageVariant(source, 800)), requests.toList())
                position = ImageViewport.Visible
                frames.until { it[300, 150].red > .95f && it[300, 150].blue < .1f }
                high.complete(blue(800))
                frames.until { it[300, 150].blue > .95f && it[300, 150].red < .1f }
                assertEquals(listOf(imageVariant(source, 800), albumImageUrl(source, AlbumImageSize.Preview)), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun delayedPreviewUsesResolvedSizeWithoutPublishingTemporaryColorsOrAnchor() = runBlocking {
        val requests = ConcurrentLinkedQueue<String>()
        val high = CompletableDeferred<Image>()
        val loader = loader(requests, variants = true) { url ->
            if ("rs:fit:48:" in url) red(48) else high.await()
        }
        val colors = mutableListOf<Color>()
        try {
            ImageComposeScene(720, 340) {
                SauceTheme {
                    SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader,
                        onCoverColor = { if (it != Color.Unspecified) colors.add(it) })
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { it[300, 150].red > .95f && it[300, 150].blue < .1f }
                assertTrue(colors.isEmpty())
                assertEquals(listOf(imageVariant(source, 800), albumImageUrl(source, AlbumImageSize.Preview)), requests.toList())
                high.complete(blue(800))
                frames.until { it[300, 150].blue > .95f && it[300, 150].red < .1f }
                assertEquals(listOf(Color.Blue), colors)
            }
        } finally { loader.shutdown() }
    }

    @Test fun diagnosticsExcludeParkedTabsAndMeasureTheCachedFrameOnReturn() = runBlocking {
        val events = mutableListOf<String>()
        val probe = ImageMetrics(events::add).newSlot()
        var active by mutableStateOf(true)
        ImageComposeScene(120, 160) {
            CompositionLocalProvider(LocalImageTabActive provides rememberUpdatedState(active)) {
                Box(probe.track(Modifier.fillMaxSize()).background(Color.Blue))
            }
        }.use { scene ->
            val frames = Frames(scene)
            frames.until { events.any { it.startsWith("visible ") } }
            active = false
            frames.until { events.any { it.startsWith("left ") } }
            probe.finalReady = true
            repeat(3) { frames.next() }
            assertEquals(listOf("visible", "left"), events.map { it.substringBefore(' ') })
            active = true
            frames.until { events.any { it.startsWith("final ") } }
            assertEquals(listOf("visible", "left", "visible", "first", "final"),
                events.map { it.substringBefore(' ') })
        }
    }

    @Test fun diagnosticsExcludeAnUnplacedRowUntilItReturns() = runBlocking {
        val events = mutableListOf<String>()
        val probe = ImageMetrics(events::add).newSlot()
        var placed by mutableStateOf(true)
        ImageComposeScene(120, 160) {
            Layout(content = { Box(probe.track(Modifier.fillMaxSize())) }) { children, constraints ->
                val row = children.single().measure(constraints)
                layout(row.width, row.height) { if (placed) row.place(0, 0) }
            }
        }.use { scene ->
            val frames = Frames(scene)
            frames.until { events.any { it.startsWith("visible ") } }
            placed = false
            frames.until { events.any { it.startsWith("left ") } }
            placed = true
            probe.finalReady = true
            frames.until { events.any { it.startsWith("final ") } }
            assertEquals(listOf("visible", "left", "visible", "first", "final"), events.map { it.substringBefore(' ') })
        }
    }

    @Test fun diagnosticsKeepTheSameSlotWhenOnlyTheFailedPainterIsReplaced() = runBlocking {
        val events = mutableListOf<String>()
        val probe = ImageMetrics(events::add).newSlot()
        var attempt by mutableIntStateOf(0)
        ImageComposeScene(120, 160) {
            val frame = probe.track(Modifier.fillMaxSize())
            key(attempt) { Box(frame.background(Color.Blue)) }
        }.use { scene ->
            val frames = Frames(scene)
            frames.until { events.any { it.startsWith("visible ") } }
            attempt++
            frames.next()
            probe.finalReady = true
            frames.until { events.any { it.startsWith("final ") } }
            assertEquals(listOf("visible", "first", "final"), events.map { it.substringBefore(' ') })
        }
    }

    @Test fun diagnosticsHandleACachedPainterInsideARetainedLayer() = runBlocking {
        val events = mutableListOf<String>()
        val probe = ImageMetrics(events::add).newSlot()
        ImageComposeScene(120, 160) {
            Box(probe.track(Modifier.fillMaxSize().graphicsLayer()).background(Color.Blue))
        }.use { scene ->
            val frames = Frames(scene)
            frames.until { events.any { it.startsWith("visible ") } }
            probe.finalReady = true
            frames.until { events.any { it.startsWith("final ") } }
            assertEquals(listOf("visible", "first", "final"), events.map { it.substringBefore(' ') })
        }
    }

    @Test fun diagnosticsTraceOnlyDrawnPhotosIncludingMemoryRemount() = runBlocking {
        val events = ConcurrentLinkedQueue<String>()
        val requests = ConcurrentLinkedQueue<String>()
        val high = CompletableDeferred<Image>()
        val loader = loader(requests, variants = true) { url ->
            if ("rs:fit:48:" in url) red(48) else high.await()
        }
        val metrics = ImageMetrics(events::add)
        val previous = imageFrameFactory
        imageFrameFactory = metrics::newSlot
        try {
            repeat(2) { pass ->
                events.clear()
                ImageComposeScene(720, 340) {
                    SauceTheme { SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader) }
                }.use { scene ->
                    val frames = Frames(scene)
                    if (pass == 0) {
                        frames.until { it[300, 150].red > .95f && it[300, 150].blue < .1f }
                        assertTrue(events.any { it.startsWith("first ") && it.endsWith("preview=true") }, events.toString())
                        assertFalse(events.any { it.startsWith("final ") })
                        high.complete(blue(800))
                    }
                    frames.until { it[300, 150].blue > .95f && it[300, 150].red < .1f }
                    assertEquals(1, events.count { it.startsWith("first ") }, events.toString())
                    assertEquals(1, events.count { it.startsWith("final ") }, events.toString())
                    assertEquals(2, requests.size)
                }
            }
        } finally {
            imageFrameFactory = previous
            loader.shutdown()
        }
    }

    @Test fun smallThumbnailUsesOneRequestAndCanRecoverOnSameScreen() = runBlocking {
        val requests = ConcurrentLinkedQueue<String>()
        val loader = loader(requests, variants = true) {
            if (requests.size == 1) throw IOException("reset")
            blue(240)
        }
        var active by mutableStateOf(false)
        try {
            ImageComposeScene(140, 140) {
                CompositionLocalProvider(LocalImageTabActive provides rememberUpdatedState(active)) {
                    SauceTheme {
                        SauceCoverImage(source, Modifier.fillMaxSize(), imageLoader = loader, thumbnail = true)
                    }
                }
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { requests.isNotEmpty() }
                delay(1200)
                frames.next()
                assertEquals(1, requests.size)
                active = true
                frames.next()
                kotlinx.coroutines.withTimeout(4500) {
                    while (requests.size < 2) frames.next()
                }
                frames.until { it[70, 70].blue > .95f }
                assertEquals(listOf(imageVariant(source, 240), imageVariant(source, 240)), requests.toList())
            }
        } finally { loader.shutdown() }
    }

    @Test fun reconnectDuringAFailedRequestWaitsForVisibleTabAndDoesNotReloadSuccess() = runBlocking {
        val network = mutableStateOf(ImageNetwork(online = false))
        val recovery = ImageRecovery(network)
        var active by mutableStateOf(false)
        var attempts = 0
        ImageComposeScene(140, 140) {
            CompositionLocalProvider(LocalImageTabActive provides rememberUpdatedState(active)) {
                Box(recovery.watch(Modifier.fillMaxSize()) {
                    attempts++
                    recovery.success()
                })
            }
        }.use { scene ->
            val frames = Frames(scene)
            frames.next()
            // The loss is reported by the request after the new network has already arrived.
            network.value = ImageNetwork(online = true, generation = 1)
            recovery.failed(IOException("connection lost"))
            repeat(4) { frames.next() }
            delay(180)
            assertEquals(0, attempts)
            active = true
            frames.until { attempts == 1 }
            network.value = ImageNetwork(online = true, generation = 2)
            repeat(4) { frames.next() }
            delay(180)
            assertEquals(1, attempts)
            recovery.failed(HttpException(NetworkResponse(code = 403)))
            network.value = ImageNetwork(online = true, generation = 3)
            repeat(4) { frames.next() }
            delay(180)
            assertEquals(1, attempts)
        }
    }

    private fun loader(
        requests: ConcurrentLinkedQueue<String>,
        variants: Boolean = false,
        link: ImageThroughput? = null,
        fetch: suspend (String) -> Image,
    ): ImageLoader {
        lateinit var loader: ImageLoader
        loader = ImageLoader.Builder(PlatformContext.INSTANCE).components {
            if (link != null) add(ImageVariantInterceptor(throughput = link) { loader })
            else if (variants) add(ImageVariantInterceptor())
            add(object : Fetcher.Factory<Uri> {
                override fun create(data: Uri, options: Options, imageLoader: ImageLoader) = Fetcher {
                    if (!options.networkCachePolicy.readEnabled) throw IOException("Disk miss")
                    requests += data.toString()
                    ImageFetchResult(fetch(data.toString()), false, DataSource.NETWORK)
                }
            })
        }.build()
        return loader
    }

    private fun red(size: Int) = ColorImage(0xFFFF0000.toInt(), size, size)
    private fun green(size: Int) = ColorImage(0xFF00FF00.toInt(), size, size)
    private fun blue(size: Int) = ColorImage(0xFF0000FF.toInt(), size, size)

    private class Frames(val scene: ImageComposeScene) {
        private var time = System.nanoTime()
        suspend fun next(): PixelMap {
            delay(5)
            time += 40_000_000
            return scene.render(time).use { it.toComposeImageBitmap().toPixelMap() }
        }
        suspend fun until(condition: (PixelMap) -> Boolean) {
            repeat(200) { if (condition(next())) return }
            fail("The image pipeline did not reach the expected state")
        }
    }
}
