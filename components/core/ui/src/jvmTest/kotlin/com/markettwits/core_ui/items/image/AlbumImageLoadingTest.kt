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
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import coil3.*
import coil3.decode.DataSource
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
                else -> throw IOException("Proxy cannot resize this image")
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
                else -> throw IOException("Unavailable")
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

    @Test fun stalledProxyIsCancelledAndOriginalUsesIndependentCacheKeys() = runBlocking<Unit> {
        val requests = ConcurrentLinkedQueue<String>()
        val cancelled = CompletableDeferred<Unit>()
        val loader = loader(requests) { url ->
            if (url == source) blue(480) else {
                try { kotlinx.coroutines.awaitCancellation() }
                finally { cancelled.complete(Unit) }
            }
        }
        var state: coil3.compose.AsyncImagePainter.State = coil3.compose.AsyncImagePainter.State.Empty
        try {
            ImageComposeScene(width = 200, height = 200) {
                state = rememberAlbumImageLoad(source, AlbumImageSize.Grid,
                    albumImageUrl(source, AlbumImageSize.Preview), false, loader, proxyTimeoutMillis = 120).state
            }.use { scene ->
                val frames = Frames(scene)
                frames.until { state is coil3.compose.AsyncImagePainter.State.Success }
                assertTrue(cancelled.isCompleted, "The abandoned proxy request must be cancelled")
                assertTrue(requests.contains(source))
                assertNull(loader.memoryCache!![MemoryCache.Key(albumImageUrl(source, AlbumImageSize.Grid))])
                assertNotNull(loader.memoryCache!![MemoryCache.Key(albumOriginalMemoryKey(source, AlbumImageSize.Grid))])
            }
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

    private fun loader(requests: ConcurrentLinkedQueue<String>, fetch: suspend (String) -> Image) =
        ImageLoader.Builder(PlatformContext.INSTANCE).components {
            add(object : Fetcher.Factory<Uri> {
                override fun create(data: Uri, options: Options, imageLoader: ImageLoader) = Fetcher {
                    requests += data.toString()
                    ImageFetchResult(fetch(data.toString()), false, DataSource.NETWORK)
                }
            })
        }.build()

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
