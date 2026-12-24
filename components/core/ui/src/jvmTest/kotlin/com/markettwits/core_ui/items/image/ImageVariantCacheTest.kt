package com.markettwits.core_ui.items.image

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import coil3.ImageLoader
import coil3.ColorImage
import coil3.memory.MemoryCache
import coil3.intercept.Interceptor
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.network.NetworkClient
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.ConcurrentLinkedQueue
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath

class ImageVariantCacheTest {
    @Test fun coldProcessRendersSmallerDiskVariantWithoutAnotherTinyTransfer() = runBlocking {
        Stand(prioritize = true).use { stand ->
            with(stand) {
                load(320)
                loader.memoryCache?.clear()
                val previews = ConcurrentLinkedQueue<Int>()
                val request = posterRequest { ImageViewport.Visible }.newBuilder()
                    .target(onStart = { it?.let { image -> previews.add(image.width) } }).build()
                delayHeaders = true
                val result = assertIs<SuccessResult>(loader.execute(request))
                assertEquals(800, result.image.width)
                assertEquals(listOf(320), previews.toList())
                assertEquals(listOf(320, 800), downloads.toList())
                loader.memoryCache?.clear()
                assertEquals(DataSource.DISK, assertIs<SuccessResult>(loader.execute(request)).dataSource)
                assertEquals(listOf(320, 800), downloads.toList())
            }
        }
    }

    @Test fun exactVariantAndChangedVersion() = withStand {
        assertEquals(DataSource.NETWORK, load(800).dataSource)
        assertEquals(DataSource.MEMORY_CACHE, load(800).dataSource)
        loader.memoryCache?.clear()
        assertEquals(DataSource.DISK, load(800).dataSource)
        assertEquals(DataSource.NETWORK, load(800, version = 2).dataSource)
        assertEquals(listOf(800, 800), downloads.toList())
    }

    @Test fun sharedPosterCancelsAnUnneededResponseAndRestartsWhenTheCardReturns() = withStand {
        withTimeout(5000) {
            val position = mutableStateOf(ImageViewport.Fast)
            val poster = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
                .size(800, 400).scale(Scale.FIT).precision(Precision.INEXACT)
                .apply { extras[imageViewport] = { position.value } }.build()
            holdResponse = CompletableDeferred()
            val card = async { loader.execute(poster) }
            responseStarted.await()
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Hidden }
            responseCancelled.await()
            assertTrue(card.isActive, "Leaving the viewport must not deliver an error")
            assertEquals(listOf(800), downloads.toList())
            holdResponse = null
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            val result = assertIs<SuccessResult>(card.await())
            assertEquals(800, result.image.width)
            assertEquals(listOf(800, 800), downloads.toList())
            assertEquals(DataSource.MEMORY_CACHE, load(800).dataSource)
        }
    }

    @Test fun sharedPosterKeepsOneDownloadWhenTheCardScrollsAwayUnderDetails() = withStand {
        withTimeout(5000) {
            val position = mutableStateOf(ImageViewport.Visible)
            fun poster(view: () -> ImageViewport) = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
                .size(800, 400).scale(Scale.FIT).precision(Precision.INEXACT)
                .apply { extras[imageViewport] = view }.build()
            val release = CompletableDeferred<Unit>()
            holdResponse = release
            val card = async { loader.execute(poster { position.value }) }
            responseStarted.await()
            val detail = async { loader.execute(poster { ImageViewport.Detail }) }
            detailStarted.await()
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Hidden }
            repeat(3) { kotlinx.coroutines.yield() }
            release.complete(Unit)
            assertIs<SuccessResult>(detail.await())
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            assertIs<SuccessResult>(card.await())
            assertEquals(listOf(800), downloads.toList())
        }
    }

    @Test fun prefetchStopsOnSlowdownAndRechecksQualityWhenVisible() = withStand {
        withTimeout(4500) {
            val position = mutableStateOf(ImageViewport.Ahead)
            val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
            val request = posterRequest { position.value }
            holdResponse = CompletableDeferred()
            val card = async { loader.execute(request) }
            responseStarted.await()
            repeat(2) { link.record(generation, 65536, 1200) }
            responseCancelled.await()
            assertTrue(card.isActive)
            holdResponse = null
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            val result = assertIs<SuccessResult>(card.await())
            assertEquals(320, result.image.width)
            assertEquals(listOf(800, 320), downloads.toList())
            assertTrue(result.request.extras[reducedPoster] === link)
        }
    }

    @Test fun prefetchResumesOnRecoveryWithoutAnotherScrollEvent() = withStand {
        withTimeout(4500) {
            val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
            repeat(2) { link.record(generation, 65536, 1200) }
            val waiting = CompletableDeferred<Unit>()
            val request = posterRequest(waiting) { ImageViewport.Ahead }
            val card = async { loader.execute(request) }
            waiting.await()
            assertTrue(downloads.isEmpty())
            repeat(2) { link.record(generation, 65536, 40) }
            assertEquals(800, assertIs<SuccessResult>(card.await()).image.width)
            assertEquals(listOf(800), downloads.toList())
        }
    }

    @Test fun prefetchPrefersSharpPhotoCachedWhileWaitingOnSlowLink() = withStand {
        withTimeout(4500) {
            load(320)
            val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
            repeat(2) { link.record(generation, 65536, 1200) }
            val waiting = CompletableDeferred<Unit>()
            val position = mutableStateOf(ImageViewport.Ahead)
            val request = posterRequest(waiting) { position.value }
            val card = async { loader.execute(request) }
            waiting.await()
            // Another screen finished the high-resolution request in the meantime.
            load(800)
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            val result = assertIs<SuccessResult>(card.await())
            assertEquals(800, result.image.width)
            assertNull(result.request.extras[reducedPoster])
            assertEquals(DataSource.MEMORY_CACHE, result.dataSource)
            assertEquals(listOf(320, 800), downloads.toList())
        }
    }

    @Test fun prefetchPromotedToVisibleKeepsItsTransferWhenSpeedDrops() = withStand {
        withTimeout(4500) {
            val position = mutableStateOf(ImageViewport.Ahead)
            val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
            val request = posterRequest { position.value }
            val release = CompletableDeferred<Unit>()
            holdResponse = release
            val card = async { loader.execute(request) }
            responseStarted.await()
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            repeat(2) { link.record(generation, 65536, 1200) }
            release.complete(Unit)
            assertEquals(800, assertIs<SuccessResult>(card.await()).image.width)
            assertEquals(listOf(800), downloads.toList())
            assertFalse(responseCancelled.isCompleted)
        }
    }

    @Test fun albumViewportReturnsCachedGridPhotoEvenWhenHidden() = withStand {
        load(480)
        loader.memoryCache?.clear()
        val key = albumImageUrl(model, AlbumImageSize.Grid)
        val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(key)
            .size(480).diskCacheKey(key).memoryCacheKey(key)
            .apply {
                extras[albumProxy] = AlbumProxy(model, 480)
                extras[imageViewport] = { ImageViewport.Hidden }
            }.build()
        withTimeout(2500) {
            assertEquals(DataSource.DISK, assertIs<SuccessResult>(loader.execute(request)).dataSource)
            assertEquals(DataSource.MEMORY_CACHE, assertIs<SuccessResult>(loader.execute(request)).dataSource)
        }
        assertEquals(listOf(480), downloads.toList())
    }

    @Test fun albumViewportCancelsTheSpeculativeTileOnReversal() = withStand {
        withTimeout(4500) {
            val position = mutableStateOf(ImageViewport.Ahead)
            val key = albumImageUrl(model, AlbumImageSize.Cover)
            val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(key)
                .size(960).diskCacheKey(key).memoryCacheKey(key)
                .apply {
                    extras[albumProxy] = AlbumProxy(model, 960)
                    extras[imageViewport] = { position.value }
                }.build()
            holdResponse = CompletableDeferred()
            val cover = async { loader.execute(request) }
            responseStarted.await()
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Hidden }
            responseCancelled.await()
            assertTrue(cover.isActive)
            holdResponse = null
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            assertEquals(960, assertIs<SuccessResult>(cover.await()).image.width)
            assertEquals(listOf(960, 960), downloads.toList())
        }
    }

    @Test fun hiddenPosterUsesDiskWithoutWaitingForVisibility() = withStand {
        load(800)
        loader.memoryCache?.clear()
        val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .size(800, 400).scale(Scale.FIT).precision(Precision.INEXACT)
            .apply { extras[imageViewport] = { ImageViewport.Hidden } }.build()
        val result = kotlinx.coroutines.withTimeout(2500) { loader.execute(request) }
        assertEquals(DataSource.DISK, assertIs<SuccessResult>(result).dataSource)
        assertEquals(listOf(800), downloads.toList())
    }

    @Test fun adaptivePosterUsesMeasuredBodySpeedAndIgnoresHeaderDelay() = withStand {
        suspend fun poster(version: Int): SuccessResult {
            val url = model.substringBefore('?') + "?v=$version"
            val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(url)
                .size(800, 400).scale(Scale.FIT).precision(Precision.INEXACT)
                .apply { extras[imageViewport] = { ImageViewport.Visible } }.build()
            return assertIs<SuccessResult>(loader.execute(request))
        }
        // Both phases have identical wall time. Only the second throttles the response body.
        delayHeaders = true
        poster(1)
        poster(2)
        delayHeaders = false
        delayBody = true
        poster(3)
        poster(4)
        delayBody = false
        val reduced = poster(5)
        assertEquals(listOf(800, 800, 800, 800, 480), downloads.toList())
        assertEquals(480, reduced.image.width)
        assertEquals(model.substringBefore('?') + "?v=5", reduced.request.data)
    }

    @Test fun albumAndCoverTransfersInformNextPosterWithoutResizingTheAlbum() = withStand {
        val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
        val proxy = albumImageUrl(model, AlbumImageSize.Cover)
        val album = ImageRequest.Builder(PlatformContext.INSTANCE).data(proxy)
            .size(960, 480).scale(Scale.FIT).diskCacheKey(proxy).memoryCacheKey(proxy)
            .apply { extras[albumProxy] = AlbumProxy(model, 960) }.build()
        delayBody = true
        assertEquals(960, assertIs<SuccessResult>(loader.execute(album)).image.width)
        loader.memoryCache?.clear()
        assertEquals(DataSource.DISK, assertIs<SuccessResult>(loader.execute(album)).dataSource)
        assertEquals(ImageRate.Normal, link.rate(generation), "Disk reads must not count as a second slow sample")
        assertEquals(800, load(800, version = 2).image.width)
        delayBody = false
        assertEquals(ImageRate.Slow, link.rate(generation))
        val poster = ImageRequest.Builder(PlatformContext.INSTANCE)
            .data(model.substringBefore('?') + "?v=3").size(800, 400).scale(Scale.FIT).precision(Precision.INEXACT)
            .apply { extras[imageViewport] = { ImageViewport.Visible } }.build()
        assertEquals(480, assertIs<SuccessResult>(loader.execute(poster)).image.width)
        assertEquals(listOf(960, 800, 480), downloads.toList())
    }

    @Test fun adaptivePosterReusesIntermediateSizeInsteadOfDownloadingSmallerCopy() = withStand {
        load(480)
        loader.memoryCache?.clear()
        val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
        repeat(2) { link.record(generation, 65536, 1200) }
        val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .size(800, 400).scale(Scale.FIT).precision(Precision.INEXACT)
            .apply { extras[imageViewport] = { ImageViewport.Visible } }.build()
        val result = assertIs<SuccessResult>(loader.execute(request))
        assertEquals(DataSource.DISK, result.dataSource)
        assertEquals(listOf(480), downloads.toList())
        assertEquals(model, result.request.data)
        assertEquals(link, result.request.extras[reducedPoster])
    }

    @Test fun adaptivePosterKeepsTheSharpDiskEntryAndSeparatesCardAndDetailKeys() = withStand {
        val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
        suspend fun poster(view: ImageViewport, edge: Int): SuccessResult {
            val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
                .size(edge, edge / 2).scale(Scale.FIT).precision(Precision.INEXACT)
                .apply { extras[imageViewport] = { view } }.build()
            return assertIs<SuccessResult>(loader.execute(request))
        }
        repeat(2) { link.record(generation, 65536, 1200) }
        assertEquals(320, poster(ImageViewport.Visible, 800).image.width)
        assertEquals(640, poster(ImageViewport.Detail, 1600).image.width)
        repeat(2) { link.record(generation, 65536, 40) }
        assertEquals(800, poster(ImageViewport.Visible, 800).image.width)
        loader.memoryCache?.clear()
        repeat(2) { link.record(generation, 65536, 480) }
        val fromDisk = poster(ImageViewport.Visible, 800)
        assertEquals(800, fromDisk.image.width)
        assertEquals(DataSource.DISK, fromDisk.dataSource)
        assertNull(fromDisk.request.extras[reducedPoster])
        assertEquals(listOf(320, 640, 800), downloads.toList())
    }

    @Test fun smallThumbnailRequiresOneUpgrade() = withStand {
        load(480)
        val large = load(1600)
        assertEquals(1600, large.image.width)
        assertEquals(800, large.image.height)
        assertEquals(DataSource.MEMORY_CACHE, load(1600).dataSource)
        assertEquals(listOf(480, 1600), downloads.toList())
    }

    @Test fun largerToSmallerMemory() = withStand {
        load(1600)
        val result = load(800)
        assertTrue(result.image.width >= 800)
        assertEquals(listOf(1600), downloads.toList())
        assertEquals(DataSource.MEMORY_CACHE, result.dataSource)
    }

    @Test fun largerToSmallerDisk() = withStand {
        load(1600)
        loader.memoryCache?.clear()
        val result = load(800)
        assertTrue(result.image.width >= 800)
        assertEquals(listOf(1600), downloads.toList())
        assertEquals(DataSource.DISK, result.dataSource)
        loader.memoryCache?.clear()
        loader.diskCache?.clear()
        assertEquals(DataSource.NETWORK, load(800).dataSource)
    }

    @Test fun nearestEligibleVariantAndExactVariantHavePriority() = withStand {
        load(960)
        load(1600)
        val medium = load(800)
        assertEquals(960, medium.image.width)
        assertEquals(960, load(960).image.width)
        assertEquals(listOf(960, 1600), downloads.toList())
    }

    @Test fun newVersionMustNotUseLargerPhotoFromPreviousVersion() = withStand {
        load(1600)
        assertEquals(DataSource.NETWORK, load(800, version = 2).dataSource)
        assertEquals(listOf(1600, 800), downloads.toList())
    }

    @Test fun insufficientShortEdgeCannotSatisfyCropFromMemory() = withStand {
        val key = MemoryCache.Key(imageVariant(model, 1600))
        loader.memoryCache!![key] = MemoryCache.Value(ColorImage(0xFFFF0000.toInt(), 1400, 50))
        val requested = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .size(300, 500).scale(Scale.FILL).precision(Precision.INEXACT).build()
        assertEquals(DataSource.NETWORK, assertIs<SuccessResult>(loader.execute(requested)).dataSource)
        assertEquals(listOf(800), downloads.toList())
    }

    @Test fun disappearingFileCanOnlyFallBackToTheRequestedSize() = withStand {
        load(1600)
        loader.memoryCache?.clear()
        dropOnRead = imageVariant(model, 1600)
        assertEquals(DataSource.NETWORK, load(800).dataSource)
        assertNull(dropOnRead)
        assertEquals(listOf(1600, 800), downloads.toList())
    }

    @Test fun originalSavedByAnOlderVersionAvoidsTheProxyEntirely() = withStand {
        val original = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .size(1600, 800).diskCacheKey(model).build()
        assertIs<SuccessResult>(loader.execute(original))
        loader.memoryCache?.clear()
        assertEquals(DataSource.DISK, load(800).dataSource)
        assertEquals(listOf(2048), downloads.toList())
    }

    @Test fun adaptivePreviewOnlyFetchesTinyForVisibleVerySlowCards() = withStand {
        val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
        repeat(2) { link.record(generation, 65536, 1200) }
        withTimeout(5000) {
            val position = ImageViewport.Fast
            delayHeaders = true
            val request = posterRequest { position }.newBuilder()
                .data("$model&name=$position")
                .target(onStart = {})
                .build()
            assertEquals(320, assertIs<SuccessResult>(loader.execute(request)).image.width)
            assertEquals(listOf(320), downloads.toList())

            delayHeaders = false
            val release = CompletableDeferred<Unit>()
            holdResponse = release
            val visible = async {
                loader.execute(posterRequest { ImageViewport.Visible }.newBuilder().target(onStart = {}).build())
            }
            while (downloads.size < 3) kotlinx.coroutines.delay(10)
            release.complete(Unit)
            assertEquals(320, assertIs<SuccessResult>(visible.await()).image.width)
        }
        assertEquals(listOf(320, 320, 48), downloads.toList())
    }

    @Test fun adaptivePreviewUsesOnlyTheBestCachedSmallerVersion() = withStand {
        load(160)
        load(240)
        val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
        repeat(2) { link.record(generation, 65536, 1200) }
        val previews = ConcurrentLinkedQueue<Int>()
        val request = posterRequest { ImageViewport.Visible }.newBuilder()
            .target(onStart = { image -> if (image != null) previews.add(image.width) })
            .build()
        delayHeaders = true
        val result = assertIs<SuccessResult>(loader.execute(request))
        assertEquals(320, result.image.width)
        assertEquals(listOf(240), previews.toList())
        assertEquals(listOf(160, 240, 320), downloads.toList())
    }

    @Test fun adaptivePreviewReusesAlbumTinyWithoutFetchingItForAnotherVersion() = withStand {
        val tiny = albumImageUrl(model, AlbumImageSize.Preview)
        val cached = ImageRequest.Builder(PlatformContext.INSTANCE).data(tiny)
            .size(48).memoryCacheKey(tiny).diskCacheKey(tiny).build()
        assertIs<SuccessResult>(loader.execute(cached))
        val generation = imageNetwork(PlatformContext.INSTANCE).value.generation
        repeat(2) { link.record(generation, 65536, 500) }
        val previews = ConcurrentLinkedQueue<Int>()
        val request = posterRequest { ImageViewport.Visible }.newBuilder()
            .target(onStart = { image -> if (image != null) previews.add(image.width) })
            .build()
        delayHeaders = true
        assertEquals(480, assertIs<SuccessResult>(loader.execute(request)).image.width)
        assertEquals(listOf(48), previews.toList())
        previews.clear()
        val changed = request.newBuilder().data(model.replace("v=1", "v=2")).build()
        assertEquals(480, assertIs<SuccessResult>(loader.execute(changed)).image.width)
        assertTrue(previews.isEmpty())
        assertEquals(listOf(48, 480, 480), downloads.toList())
    }

    @Test fun cachedThumbnailIsOnlyAPreviewAndDoesNotTriggerATinyRequest() = withStand {
        load(480)
        val previews = ConcurrentLinkedQueue<Int>()
        val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .size(1600, 800).scale(Scale.FIT).precision(Precision.INEXACT)
            .target(onStart = { image -> if (image != null) previews.add(image.width) })
            .build()
        val result = assertIs<SuccessResult>(loader.execute(request))
        assertEquals(1600, result.image.width)
        assertEquals(listOf(480), previews.toList())
        assertEquals(listOf(480, 1600), downloads.toList())
    }

    @Test fun zoomReleasesOnlyTheReplacedDecodedProxy() = withStand {
        val memory = checkNotNull(loader.memoryCache)
        load(480)
        val proxy = load(1600)
        val before = memory.size
        val full = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .diskCacheKey(model).memoryCacheKey(albumOriginalMemoryKey(model, AlbumImageSize.Full))
            .size(coil3.size.Size.ORIGINAL).build()
        val zoom = assertIs<SuccessResult>(loader.execute(full))
        assertEquals(2048, zoom.image.width)
        assertEquals(before - proxy.image.size + zoom.image.size, memory.size,
            "before=$before proxy=${proxy.image.size} original=${zoom.image.size}")
        assertNull(memory[MemoryCache.Key(imageVariant(model, 1600))])
        assertEquals(DataSource.MEMORY_CACHE, assertIs<SuccessResult>(loader.execute(full)).dataSource)
        assertEquals(DataSource.MEMORY_CACHE, load(480).dataSource)
        memory.clear()
        assertEquals(DataSource.DISK, load(1600).dataSource)
        assertEquals(listOf(480, 1600, 2048), downloads.toList())
    }

    @Test fun zoomKeepsProxyWhenOriginalCannotStayInMemory() = withStand {
        val proxy = load(1600)
        val full = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .diskCacheKey(model).memoryCacheKey(albumOriginalMemoryKey(model, AlbumImageSize.Full))
            .memoryCachePolicy(CachePolicy.DISABLED).size(coil3.size.Size.ORIGINAL).build()
        assertIs<SuccessResult>(loader.execute(full))
        assertTrue(loader.memoryCache!![MemoryCache.Key(imageVariant(model, 1600))]?.image === proxy.image)
    }

    @Test fun explicitOriginalForZoomNeverBorrowsAResizedPhoto() = withStand {
        load(1600)
        val full = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .diskCacheKey(model).memoryCacheKey(albumOriginalMemoryKey(model, AlbumImageSize.Full))
            .size(coil3.size.Size.ORIGINAL).build()
        val result = assertIs<SuccessResult>(loader.execute(full))
        assertEquals(2048, result.image.width)
        assertEquals(listOf(1600, 2048), downloads.toList())
    }

    @Test fun albumProxyCanUseAFullSizeFileAtGridResolution() = withStand {
        load(1600)
        loader.memoryCache?.clear()
        val grid = albumImageUrl(model, AlbumImageSize.Grid)
        val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(grid)
            .diskCacheKey(grid).memoryCacheKey(grid).size(480).scale(Scale.FIT)
            .apply { extras[albumProxy] = AlbumProxy(model, 480) }.build()
        val result = assertIs<SuccessResult>(loader.execute(request))
        assertEquals(DataSource.DISK, result.dataSource)
        assertEquals(grid, result.request.data)
        assertTrue(result.image.width >= 480)
        assertEquals(listOf(1600), downloads.toList())
    }

    @Test fun bypassedCacheAndCustomKeysNeverBorrowAnUnrelatedImage() = withStand {
        load(1600)
        val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .size(800, 400).scale(Scale.FIT).memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED).build()
        assertEquals(DataSource.NETWORK, assertIs<SuccessResult>(loader.execute(request)).dataSource)
        val isolated = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
            .memoryCacheKey("custom").diskCacheKey("custom").size(800, 400).build()
        assertEquals(DataSource.NETWORK, assertIs<SuccessResult>(loader.execute(isolated)).dataSource)
        assertEquals(listOf(1600, 800, 2048), downloads.toList())
    }

    private fun withStand(block: suspend Stand.() -> Unit) = runBlocking {
        Stand().use { it.block() }
    }

    private class Stand(prioritize: Boolean = false) : AutoCloseable {
        val model = "https://cdn.sportsauce.ru/live/photo.png?v=1"
        var dropOnRead: String? = null
        @Volatile var holdResponse: CompletableDeferred<Unit>? = null
        val responseStarted = CompletableDeferred<Unit>()
        val responseCancelled = CompletableDeferred<Unit>()
        val detailStarted = CompletableDeferred<Unit>()
        @Volatile var delayHeaders = false
        @Volatile var delayBody = false
        private val folder = Files.createTempDirectory("photo-variants").toFile()
        val downloads = ConcurrentLinkedQueue<Int>()
        private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { exchange ->
                val width = exchange.requestURI.path.drop(1).toInt()
                downloads.add(width)
                val image = BufferedImage(width, width / 2, BufferedImage.TYPE_INT_ARGB)
                image.createGraphics().apply {
                    color = java.awt.Color.BLUE
                    fillRect(0, 0, width, width / 4)
                    dispose()
                }
                val bytes = ByteArrayOutputStream().use {
                    ImageIO.write(image, "png", it)
                    it.toByteArray()
                }
                exchange.responseHeaders.add("Content-Type", "image/png")
                val payload = if (delayHeaders || delayBody) bytes.copyOf(48 * 1024) else bytes
                if (delayHeaders) Thread.sleep(360)
                exchange.sendResponseHeaders(200, payload.size.toLong())
                exchange.responseBody.use {
                    if (delayBody) {
                        it.write(payload, 0, 1024)
                        it.flush()
                        Thread.sleep(360)
                        it.write(payload, 1024, payload.size - 1024)
                    } else it.write(payload)
                }
            }
            start()
        }

        // Rewrite only at the transport boundary so Coil still uses the real CDN cache keys.
        private fun route(client: NetworkClient) = object : NetworkClient {
            override suspend fun <T> executeRequest(
                request: NetworkRequest,
                block: suspend (NetworkResponse) -> T,
            ): T {
                val edge = if (request.url == model) 2048 else request.url.substringAfter("/rs:fit:").substringBefore(':').toInt()
                return client.executeRequest(request.copy(url = "http://127.0.0.1:${server.address.port}/$edge")) { response ->
                    responseStarted.complete(Unit)
                    try {
                        holdResponse?.await()
                    } catch (cancelled: CancellationException) {
                        responseCancelled.complete(Unit)
                        throw cancelled
                    }
                    block(response)
                }
            }
        }

        private val client = HttpClient(OkHttp)
        private val cache = DiskCache.Builder().directory(folder.absolutePath.toPath()).maxSizeBytes(1_048_576).build()
        val link = ImageThroughput()
        val loader: ImageLoader = ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(cache)
            .components {
                add(ImageVariantInterceptor(throughput = link, prioritizePreviews = prioritize) { loader })
                add(Interceptor { chain ->
                    if (chain.request.extras[imageViewport]?.invoke() == ImageViewport.Detail) detailStarted.complete(Unit)
                    val key = dropOnRead
                    if (key != null && chain.request.diskCacheKey == key) {
                        cache.remove(key)
                        dropOnRead = null
                    }
                    chain.proceed()
                })
                add(imageNetworkFetcher(::route) { client })
            }.build()

        fun posterRequest(waiting: CompletableDeferred<Unit>? = null, position: () -> ImageViewport) =
            ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
                .size(800, 400).scale(Scale.FIT).precision(Precision.INEXACT)
                .apply {
                    extras[imageViewport] = {
                        // Signal when snapshotFlow is observing the queue, after the initial cache lookup.
                        if (Snapshot.current.readOnly) waiting?.complete(Unit)
                        position()
                    }
                }.build()

        suspend fun load(edge: Int, version: Int = 1): SuccessResult {
            val model = "https://cdn.sportsauce.ru/live/photo.png?v=$version"
            val request = ImageRequest.Builder(PlatformContext.INSTANCE).data(model)
                .size(edge, edge / 2).scale(Scale.FIT).precision(Precision.INEXACT).build()
            return assertIs<SuccessResult>(loader.execute(request)).also {
                assertEquals(model, it.request.data)
            }
        }

        override fun close() {
            loader.shutdown()
            cache.shutdown()
            client.close()
            server.stop(0)
            folder.deleteRecursively()
        }
    }
}
