package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.intercept.Interceptor
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.*
import okio.Path.Companion.toPath

class ImageMetricsTest {
    @Test fun onlyVisibleDrawsCountAndImmediateHitsProduceBothEvents() {
        val events = mutableListOf<String>()
        val probe = ImageMetrics(events::add).newSlot()
        probe.drawn(true, true)
        assertTrue(events.isEmpty())
        probe.visible(true)
        probe.drawn(false, false)
        probe.drawn(true, false)
        probe.drawn(true, false)
        probe.drawn(false, true)
        probe.visible(false)
        probe.visible(true)
        probe.drawn(false, true)
        probe.visible(false)
        probe.visible(true)
        probe.visible(false)
        assertEquals(listOf("visible", "first", "final", "visible", "first", "final", "visible", "left"),
            events.map { it.substringBefore(' ') })
        assertTrue(events[1].endsWith("preview=true"))
        assertTrue(events[4].endsWith("preview=false"))
    }

    @Test fun sixConsumersShareOneTransferThenMemoryAndDiskServeWithoutNetwork() = scenario {
        val jobs = List(6) { async { load(it + 1) } }
        partial.await()
        while (events.count { it.startsWith("request ") } < 6) delay(5)
        release.countDown()
        jobs.awaitAll()
        assertEquals(1, count.get())
        assertEquals(DataSource.MEMORY_CACHE, load(7))
        loader.memoryCache?.clear()
        assertEquals(DataSource.DISK, load(8))
        assertEquals(1, count.get())
        assertEquals(1, transfers.size)
        assertTrue(transfers.single().contains("bytes=${png.size} "))
        assertEquals(8, events.count { it.startsWith("result ") })
        assertTrue(events.any { it.startsWith("decode ") })
        assertTrue(events.any { it.endsWith("width=96 height=64") })
        assertEquals((1..8).toSet(), events.filter { it.startsWith("request ") }.map {
            it.substringAfter("slot=").substringBefore(' ').toInt()
        }.toSet())
        assertFalse(events.any { "127.0.0.1" in it || "private" in it || "token" in it })
    }

    @Test fun rejectedResizeAndOriginalAreDistinctAttemptsForOneVisiblePhoto() = scenario {
        release.countDown()
        val request = ImageRequest.Builder(PlatformContext.INSTANCE)
            .data(photo).size(80, 60).apply { extras[consumerId] = 9 }.build()
        assertEquals(DataSource.NETWORK, assertIs<SuccessResult>(loader.execute(request)).dataSource)
        val attempts = events.filter { it.startsWith("request ") }
        assertEquals(2, attempts.size)
        assertTrue(attempts.all { "slot=9 " in it })
        assertEquals(2, attempts.map { it.substringAfter("key=") }.distinct().size)
        assertEquals(2, transfers.size)
        assertTrue("code=422 " in transfers.first())
        assertTrue("code=200 bytes=${png.size} " in transfers.last())
        loader.memoryCache?.clear()
        assertEquals(DataSource.DISK, assertIs<SuccessResult>(loader.execute(request)).dataSource)
        assertEquals(1, count.get())
        assertEquals(1, transfers.count { "code=200 " in it })
        assertFalse(events.any { "sportsauce" in it || "127.0.0.1" in it })
    }

    @Test fun disabledDiskAccountsForEveryActualDownload() = scenario(disk = false) {
        release.countDown()
        repeat(2) {
            assertEquals(DataSource.NETWORK, load(it))
            loader.memoryCache?.clear()
        }
        assertEquals(2, count.get())
        assertEquals(2, transfers.size)
        assertTrue(transfers.all { it.contains("bytes=${png.size} ") })
    }

    @Test fun cancellingFirstConsumerRecordsPartialBytesAndReleasesWaiter() = scenario {
        val leader = async { load(1) }
        partial.await()
        val follower = async { load(2) }
        while (events.count { it.startsWith("request ") } < 2) delay(5)
        delay(150)
        leader.cancelAndJoin()
        release.countDown()
        assertEquals(DataSource.NETWORK, follower.await())
        assertEquals(2, count.get())
        assertEquals(2, transfers.size)
        assertTrue(transfers.first().contains("bytes=$fragment "), transfers.toString())
        assertTrue(transfers.last().contains("bytes=${png.size} "))
        assertTrue(events.any { it.endsWith("source=cancel") })
    }

    private fun scenario(disk: Boolean = true, test: suspend Stand.() -> Unit) = runBlocking {
        withTimeout(15_000) {
            val stand = Stand(this, disk)
            try { stand.test() } finally { stand.close() }
        }
    }

    private class Stand(scope: CoroutineScope, disk: Boolean) : CoroutineScope by scope {
        val count = AtomicInteger()
        val events = ConcurrentLinkedQueue<String>()
        val transfers get() = events.filter { it.startsWith("network ") }
        val release = CountDownLatch(1)
        val partial = CompletableDeferred<Unit>()
        val fragment = 7001
        val png = ByteArrayOutputStream().use { out ->
            val image = BufferedImage(96, 64, BufferedImage.TYPE_INT_RGB)
            val random = java.util.Random(42)
            repeat(96) { x -> repeat(64) { y -> image.setRGB(x, y, random.nextInt()) } }
            ImageIO.write(image, "png", out)
            out.toByteArray()
        }
        val photo = "https://cdn.sportsauce.ru/live/photo.jpg"
        private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/resize") { exchange ->
                exchange.sendResponseHeaders(422, -1)
                exchange.close()
            }
            createContext("/private.png") { exchange ->
                count.incrementAndGet()
                exchange.responseHeaders.add("Content-Type", "image/png")
                exchange.sendResponseHeaders(200, png.size.toLong())
                exchange.responseBody.use { out ->
                    out.write(png, 0, fragment)
                    out.flush()
                    partial.complete(Unit)
                    release.await(8, TimeUnit.SECONDS)
                    out.write(png, fragment, png.size - fragment)
                }
            }
            start()
        }
        private val folder = Files.createTempDirectory("image-metrics").toFile()
        private val cache = if (disk) DiskCache.Builder().directory(folder.absolutePath.toPath())
            .maxSizeBytes(1_048_576).build() else null
        private val client = HttpClient(OkHttp)
        private val probe = ImageMetrics(events::add)
        val loader = ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(cache)
            .eventListener(probe).components {
                add(ImageVariantInterceptor())
                add(probe)
                // Keep the real variant policy and route both remote endpoints to the local stand.
                add(Interceptor { chain ->
                    val request = chain.request
                    val path = when (request.data) {
                        photo -> "private.png"
                        imageVariant(photo, 96) -> "resize"
                        else -> {
                            check(request.data.toString().startsWith("http://127.0.0.1:"))
                            return@Interceptor chain.proceed()
                        }
                    }
                    val local = request.newBuilder().data("http://127.0.0.1:${server.address.port}/$path").build()
                    chain.withRequest(local).proceed().forSource(request)
                })
                add(imageNetworkFetcher(probe::observe) { client })
            }.build()

        suspend fun load(id: Int): DataSource {
            val request = ImageRequest.Builder(PlatformContext.INSTANCE)
                .data("http://127.0.0.1:${server.address.port}/private.png?token=redacted")
                .apply { extras[consumerId] = id }.build()
            return assertIs<SuccessResult>(loader.execute(request)).dataSource
        }

        fun close() {
            release.countDown()
            server.stop(0)
            client.close()
            loader.shutdown()
            cache?.shutdown()
            folder.deleteRecursively()
        }
    }
}
