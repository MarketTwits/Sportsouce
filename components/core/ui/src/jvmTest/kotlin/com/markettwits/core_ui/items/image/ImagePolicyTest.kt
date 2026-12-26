package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.network.HttpException
import coil3.network.NetworkResponse
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Scale
import coil3.size.Size
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import javax.imageio.ImageIO
import javax.net.ssl.SSLHandshakeException
import kotlin.test.*
import kotlinx.coroutines.*
import okio.Path.Companion.toPath

class ImagePolicyTest {
    private val source = "https://cdn.sportsauce.ru/live/photo.jpg"

    @Test fun physicalSizeAndCroppingSelectStableVariants() {
        assertEquals(96, imageWidth(Size(73, 73), Scale.FIT))
        assertEquals(480, imageWidth(Size(341, 446), Scale.FIT))
        assertEquals(800, imageWidth(Size(341, 446), Scale.FILL))
        assertEquals(960, imageWidth(Size(851, 401), Scale.FILL))
        assertNull(imageWidth(Size.ORIGINAL, Scale.FIT))
        assertEquals(albumImageUrl(source, AlbumImageSize.Grid), imageVariant(source, 480))
        assertTrue(imageVariant(source, 480).endsWith("@webp"))
    }

    @Test fun neverForwardCredentialsOrReencodeSpecialFormats() {
        for (url in listOf("$source?token=x", "$source?X-Amz-Signature=x", "$source?private=1",
            "https://user:pass@cdn.sportsauce.ru/photo.jpg")) {
            assertEquals(url, albumImageUrl(url, AlbumImageSize.Full))
            assertEquals(url, webImageUrl(url, Size(48, 48), "https://proxy.example"))
        }
        for (url in listOf("file:///p.png", "data:image/png;base64,abc", "$source.gif", "$source.svg")) {
            assertEquals(url, albumImageUrl(url, AlbumImageSize.Grid))
        }
    }

    @Test fun transientFailuresHaveABoundedPolicyAndDoNotForceAnOriginal() {
        for (code in listOf(401, 403, 404, 410, 501)) {
            assertFalse(HttpException(NetworkResponse(code)).retryableImageFailure())
        }
        for (code in listOf(408, 429, 500, 503, 504)) {
            val error = HttpException(NetworkResponse(code))
            assertTrue(error.retryableImageFailure())
            assertFalse(error.canBypassProxy())
        }
        assertFalse(SSLHandshakeException("bad certificate").retryableImageFailure())
        assertFalse(CancellationException().retryableImageFailure())
        assertTrue(IOException("reset").retryableImageFailure())
        assertFalse(IOException("timeout").canBypassProxy())
        assertEquals(3000, retryAfterMillis("3"))
        assertEquals(0, retryAfterMillis("invalid"))
    }

    @Test fun missingUploadCanRecoverAndConcurrentConsumersShareOneDownload() = runBlocking {
        val folder = Files.createTempDirectory("photo-policy").toFile()
        val png = ByteArrayOutputStream().use {
            ImageIO.write(BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB), "png", it)
            it.toByteArray()
        }
        val count = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/photo.png") { exchange ->
            val code = if (count.incrementAndGet() == 1) 404 else 200
            exchange.responseHeaders.add("Content-Type", "image/png")
            exchange.sendResponseHeaders(code, png.size.toLong())
            exchange.responseBody.use { it.write(png) }
        }
        server.start()
        val context = PlatformContext.INSTANCE
        val client = HttpClient(OkHttp)
        val cache = DiskCache.Builder().directory(folder.absolutePath.toPath()).maxSizeBytes(1_048_576).build()
        val loader = ImageLoader.Builder(context).memoryCache(null).diskCache(cache)
            .components { add(imageNetworkFetcher { client }) }.build()
        val request = ImageRequest.Builder(context).data("http://127.0.0.1:${server.address.port}/photo.png").build()
        try {
            val offline = request.newBuilder().networkCachePolicy(coil3.request.CachePolicy.DISABLED).build()
            assertIs<ErrorResult>(loader.execute(offline))
            assertEquals(0, count.get())
            assertIs<ErrorResult>(loader.execute(request))
            coroutineScope {
                List(6) { async { loader.execute(request) } }.awaitAll().forEach { assertIs<SuccessResult>(it) }
            }
            assertIs<SuccessResult>(loader.execute(offline))
            assertEquals(2, count.get())
        } finally {
            loader.shutdown()
            client.close()
            server.stop(0)
            cache.shutdown()
            folder.deleteRecursively()
        }
    }
}
