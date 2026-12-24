package com.markettwits.core_ui.items.image

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.use
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.compose.AsyncImage
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalComposeUiApi::class)
class ImageHandoverTest {
    @Test fun stalledFirstResponseIsReplacedAfterHandover() = exerciseHandover(stall = true)

    @Test fun quickFirstResponseSurvivesHandoverWithoutAnotherGet() = exerciseHandover(stall = false)

    private fun exerciseHandover(stall: Boolean) = runBlocking {
        val requests = AtomicInteger()
        val release = CountDownLatch(1)
        val workers = Executors.newFixedThreadPool(2)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val red = photo(java.awt.Color.RED)
        val blue = photo(java.awt.Color.BLUE)
        server.executor = workers
        server.createContext("/poster.png") { exchange ->
            val old = requests.incrementAndGet() == 1
            if (old) release.await(15, TimeUnit.SECONDS)
            val data = if (old && stall) red else blue
            exchange.use {
                it.responseHeaders.add("Content-Type", "image/png")
                it.sendResponseHeaders(200, data.size.toLong())
                it.responseBody.write(data)
            }
        }
        server.start()
        val client = HttpClient(OkHttp)
        val loader = ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null)
            .components { add(imageNetworkFetcher { client }) }.build()
        val network = mutableStateOf(ImageNetwork(true, 1))
        val recovery = ImageRecovery(network)
        val url = "http://127.0.0.1:${server.address.port}/poster.png"
        try {
            ImageComposeScene(120, 120) {
                val frame = recovery.watch(Modifier.fillMaxSize())
                key(recovery.attempt) {
                    AsyncImage(url, null, loader, modifier = frame,
                        onSuccess = { recovery.success() }, onError = { recovery.failed(it.result.throwable) })
                }
            }.use { scene ->
                suspend fun frame(): Boolean {
                    delay(16)
                    return scene.render(System.nanoTime()).use {
                        it.toComposeImageBitmap().toPixelMap()[60, 60].blue > .9f
                    }
                }
                val start = TimeSource.Monotonic.markNow()
                while (requests.get() == 0 && start.elapsedNow().inWholeSeconds < 5) frame()
                assertEquals(1, requests.get())
                network.value = ImageNetwork(false, 1)
                repeat(6) { frame() }
                network.value = ImageNetwork(true, 2, handover = true)
                if (!stall) release.countDown()
                val restored = TimeSource.Monotonic.markNow()
                var drawn = false
                while (!drawn && restored.elapsedNow().inWholeSeconds < 5) drawn = frame()
                assertTrue(drawn, "No photo on the new connection, GET count = ${requests.get()}")
                release.countDown()
                repeat(if (stall) 20 else 80) { assertTrue(frame(), "Old response replaced the new image") }
                assertEquals(if (stall) 2 else 1, requests.get())
            }
        } finally {
            release.countDown()
            loader.shutdown()
            client.close()
            server.stop(0)
            workers.shutdownNow()
        }
    }

    private fun photo(color: java.awt.Color) = ByteArrayOutputStream().use { out ->
        val image = BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB)
        image.createGraphics().apply {
            this.color = color
            fillRect(0, 0, 32, 32)
            dispose()
        }
        ImageIO.write(image, "png", out)
        out.toByteArray()
    }
}
