package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.network.NetworkClient
import coil3.network.NetworkHeaders
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.NetworkResponseBody
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Size
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okio.BufferedSink
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

class ResumableImageClientTest {
    @Test fun cancelledPosterOnlyDownloadsRemainderAndCommitsCompleteFile() = withPoster(20_510_410) {
        interrupt(13_434_880)
        load()
        assertEquals(listOf(null, "bytes=13434880-"), ranges)
        assertEquals(payload.size, received)
        verifyDisk()
    }

    @Test fun albumZoomCanResumeAnInterruptedCardAndReuseTheOriginalOnDisk() = withPoster {
        interrupt(524288)
        request = request.newBuilder().size(Size.ORIGINAL)
            .memoryCacheKey(albumOriginalMemoryKey(url, AlbumImageSize.Full)).diskCacheKey(url).build()
        load()
        assertEquals(listOf(null, "bytes=524288-"), ranges)
        assertEquals(payload.size, received)
        verifyDisk()
    }

    @Test fun originalWithoutExplicitKeysCanResumeInAnAlbumTile() = withPoster {
        request = request.newBuilder().size(Size.ORIGINAL).build()
        interrupt(524288)
        request = request.newBuilder().size(480)
            .memoryCacheKey(albumOriginalMemoryKey(url, AlbumImageSize.Grid)).diskCacheKey(url).build()
        load()
        assertEquals(listOf(null, "bytes=524288-"), ranges)
        verifyDisk()
    }

    @Test fun privateAndIndependentlyKeyedRequestsNeverReusePartialBytes() {
        for (link in listOf("https://cdn.sportsauce.ru/live/poster.png?token=private",
            "https://example.org/poster.png", "https://cdn.sportsauce.ru/live/poster.svg")) {
            withPoster(source = link) {
                request = request.newBuilder().size(Size.ORIGINAL).diskCacheKey(url).build()
                interrupt(524288)
                assertNull(cache.openSnapshot("partial-v1:$url"))
            }
        }
        withPoster {
            interrupt(524288)
            request = request.newBuilder().diskCacheKey("other-namespace").build()
            load()
            assertEquals(listOf<String?>(null, null), ranges)
        }
    }

    @Test fun earlyTabSwitchSaves128KiBButSkipsTinyFragments() = withPoster {
        interrupt(8192)
        assertNull(cache.openSnapshot("partial-v1:$url"))
        interrupt(131072)
        load()
        assertEquals(listOf(null, null, "bytes=131072-"), ranges)
        assertEquals(payload.size + 8192, received)
        verifyDisk()
    }

    @Test fun repeatedInterruptionAdvancesOffset() = withPoster {
        interrupt(524288)
        interrupt(524288)
        load()
        assertEquals(listOf(null, "bytes=524288-", "bytes=1048576-"), ranges)
        assertEquals(payload.size, received)
        verifyDisk()
    }

    @Test fun serverReplacedFileWithoutRange() = withPoster {
        interrupt(524288)
        payload[5000] = 9
        answer = 200
        load()
        assertEquals(listOf(null, "bytes=524288-"), ranges)
        verifyDisk()
    }

    @Test fun wrongRangeOrValidatorRetriesOnceFromZero() {
        for (error in listOf("offset", "etag", "416")) withPoster {
            interrupt(524288)
            invalid = error
            load()
            assertEquals(listOf(null, "bytes=524288-", null), ranges)
            verifyDisk()
        }
    }

    @Test fun noStoreAndWeakValidatorDisableResume() {
        for (mode in listOf("no-store", "weak")) withPoster {
            invalid = mode
            interrupt(524288)
            load()
            assertEquals(listOf<String?>(null, null), ranges)
        }
    }

    private fun withPoster(
        total: Int = 2_097_152,
        source: String = "https://cdn.sportsauce.ru/live/poster.png",
        run: suspend Poster.() -> Unit,
    ) = runBlocking {
        Poster(total, source).use { it.run() }
    }

    // Exercise the real Coil editor, abort, disk lookup and decoder. Replace just the HTTP transport.
    private class Poster(total: Int, val url: String) : NetworkClient, AutoCloseable {
        private val dir = Files.createTempDirectory("resume-poster").toFile()
        val cache = ResizableImageDiskCache(dir.absolutePath.toPath()) { 64L * 1024 * 1024 }
        private val loader: ImageLoader = ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(cache)
            .components {
                add(ImageVariantInterceptor { loader })
                add(imageNetworkFetcher({ ResumableImageClient(this@Poster) { cache } }))
            }.build()
        var request = ImageRequest.Builder(PlatformContext.INSTANCE).data(url)
            .size(160, 80).memoryCachePolicy(CachePolicy.DISABLED).build()
        val payload = ByteArrayOutputStream().use {
            ImageIO.write(BufferedImage(160, 80, BufferedImage.TYPE_INT_RGB), "png", it)
            it.toByteArray().copyOf(total)
        }
        val ranges = mutableListOf<String?>()
        var received = 0
        var invalid = ""
        var answer = 206
        private var stopAfter: Int? = null

        suspend fun interrupt(bytes: Int) {
            stopAfter = bytes
            assertFailsWith<CancellationException> { loader.execute(request) }
            assertNull(cache.openSnapshot(url))
            stopAfter = null
        }

        suspend fun load() {
            assertIs<SuccessResult>(loader.execute(request))
        }

        suspend fun verifyDisk() {
            cache.openSnapshot(url)!!.use { snapshot ->
                assertContentEquals(payload, cache.fileSystem.read(snapshot.data) { readByteArray() })
            }
            assertNull(cache.openSnapshot("partial-v1:$url"))
            val count = ranges.size
            load()
            assertEquals(count, ranges.size)
        }

        override suspend fun <T> executeRequest(request: NetworkRequest, block: suspend (NetworkResponse) -> T): T {
            if (request.url != url) return block(NetworkResponse(code = 422))
            val range = request.headers["Range"]
            ranges.add(range)
            if (range != null) {
                assertEquals("\"v1\"", request.headers["If-Range"])
                if (invalid == "416") return block(NetworkResponse(code = 416))
            }
            val code = if (range == null) 200 else answer
            val offset = if (code == 206) range!!.removePrefix("bytes=").removeSuffix("-").toInt() else 0
            val length = payload.size - offset
            val headers = NetworkHeaders.Builder().apply {
                set("Content-Type", "image/png")
                set("Content-Length", length.toString())
                set("ETag", when {
                    invalid == "weak" -> "W/\"v1\""
                    range != null && (invalid == "etag" || code == 200) -> "\"v2\""
                    else -> "\"v1\""
                })
                if (invalid == "no-store") set("Cache-Control", "no-store")
                if (code == 206) {
                    val start = if (invalid == "offset") offset + 1 else offset
                    set("Content-Range", "bytes $start-${payload.lastIndex}/${payload.size}")
                }
            }.build()
            val body = object : NetworkResponseBody {
                override suspend fun writeTo(sink: BufferedSink) {
                    val bytes = stopAfter ?: length
                    sink.write(payload, offset, bytes)
                    received += bytes
                    if (stopAfter != null) throw CancellationException("Left viewport")
                }
                override suspend fun writeTo(fileSystem: FileSystem, path: Path) {
                    fileSystem.write(path) { writeTo(this) }
                }
                override fun close() = Unit
            }
            return block(NetworkResponse(code = code, headers = headers, body = body))
        }

        override fun close() {
            loader.shutdown()
            cache.shutdown()
            dir.deleteRecursively()
        }
    }
}
