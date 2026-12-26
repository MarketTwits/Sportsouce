package com.markettwits.core_ui.items.image

import coil3.ColorImage
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.Uri
import coil3.decode.DataSource
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.network.HttpException
import coil3.network.NetworkResponse
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import coil3.size.Scale
import coil3.size.Size
import io.ktor.http.Url
import java.io.IOException
import kotlin.test.*
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource
import kotlinx.coroutines.runBlocking

class WebImageUrlTest {
    private val worker = "https://proxy.example"
    private fun webImageUrl(url: String, size: Size) = webImageUrl(url, size, worker)
    private val source = "https://cdn.sportsauce.ru/photo.jpg"

    @Test fun physicalWidthsShareVariantsAndKeepTheSourceQuery() {
        val url = "$source?v=2&name=a%20b"
        val small = webImageUrl(url, Size(321, 180))
        assertEquals(small, webImageUrl(url, Size(479, 225)))
        assertEquals(url, Url(small).parameters["src"])
        assertEquals("/images/480", Url(small).encodedPath)
        assertEquals("/images/800", Url(webImageUrl(url, Size(800, 480))).encodedPath)
        assertEquals(small, webImageUrl(small, Size(320, 120)))
    }

    @Test fun originalsAndPreprocessedImagesAreNotResized() {
        val thumbnail = Size(160, 160)
        assertEquals(source, webImageUrl(source, Size.ORIGINAL))
        assertEquals(source, webImageUrl(source, Size(3000, 1500)))
        val grid = albumImageUrl(source, AlbumImageSize.Grid)
        val resized = webImageUrl(grid, thumbnail)
        assertEquals("/images/480", Url(resized).encodedPath)
        assertEquals(source, Url(resized).parameters["src"])
        assertEquals(source, webImageUrl(grid, thumbnail, null))
        assertEquals(source, webImageUrl(source, thumbnail, null))
        assertEquals("$source.gif", webImageUrl("$source.gif", thumbnail))
        assertFalse(webImageUrl("https://example.org/a.jpg", thumbnail).startsWith(worker))
        assertEquals("file:///cache/a", webImageUrl("file:///cache/a", thumbnail))
    }

    @Test fun blockedBrowserFetchFallsBackOnceAndSkipsTheBlockedHostOnFollowingCards() = runBlocking {
        val requests = mutableListOf<String>()
        val clock = TestTimeSource()
        val loader = browserLoader(requests, IOException("Failed to fetch"), ProxyInterceptor(worker, clock))
        try {
            for (url in listOf(source, "$source?v=2")) {
                val result = assertIs<SuccessResult>(loader.execute(card(url)))
                assertEquals(url, result.request.data)
            }
            assertEquals(listOf(webImageUrl(source, thumbnail), source, "$source?v=2"), requests)
            clock += 1.minutes
            val next = "$source?v=3"
            assertIs<SuccessResult>(loader.execute(card(next)))
            assertEquals(listOf(webImageUrl(next, thumbnail), next), requests.takeLast(2))
        } finally { loader.shutdown() }
    }

    @Test fun albumFallsBackToItsCdnSourceButNeverForAnOptionalPreview() = runBlocking {
        val requests = mutableListOf<String>()
        val loader = browserLoader(requests, HttpException(NetworkResponse(403)))
        try {
            val tiny = albumImageUrl(source, AlbumImageSize.Preview)
            val grid = albumImageUrl(source, AlbumImageSize.Grid)
            assertIs<ErrorResult>(loader.execute(card(tiny)))
            assertEquals(grid, assertIs<SuccessResult>(loader.execute(card(grid))).request.data)
            assertEquals(listOf(webImageUrl(tiny, thumbnail), webImageUrl(grid, thumbnail), source), requests)
        } finally { loader.shutdown() }
    }

    @Test fun successfulProxyAndRateLimitsDoNotTriggerOriginalDownloads() = runBlocking {
        for (failure in listOf(null, HttpException(NetworkResponse(429)))) {
            val requests = mutableListOf<String>()
            val loader = browserLoader(requests, failure)
            try {
                val result = loader.execute(card(source))
                assertEquals(failure == null, result is SuccessResult)
                assertEquals(listOf(webImageUrl(source, thumbnail)), requests)
            } finally { loader.shutdown() }
        }
    }

    private val thumbnail = Size(320, 160)
    private fun card(url: String) = ImageRequest.Builder(PlatformContext.INSTANCE)
        .data(url).size(thumbnail).scale(Scale.FIT).build()

    private fun browserLoader(
        requests: MutableList<String>,
        failure: Throwable?,
        proxy: ProxyInterceptor = ProxyInterceptor(worker),
    ): ImageLoader =
        ImageLoader.Builder(PlatformContext.INSTANCE).components {
            add(ImageVariantInterceptor(webProxy = proxy))
            add(proxy)
            add(object : Fetcher.Factory<Uri> {
                override fun create(data: Uri, options: Options, imageLoader: ImageLoader) = Fetcher {
                    requests += data.toString()
                    if (failure != null && data.toString().startsWith("$worker/")) throw failure
                    ImageFetchResult(ColorImage(0xff000000.toInt(), 320, 160), false, DataSource.NETWORK)
                }
            })
        }.build()
}
