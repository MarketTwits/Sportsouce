package com.markettwits.core_ui.items.image

import coil3.size.Size
import io.ktor.http.Url
import kotlin.test.*

class WebImageUrlTest {
    private val source = "https://cdn.sportsauce.ru/photo.jpg"

    @Test fun physicalWidthsShareVariantsAndKeepTheSourceQuery() {
        val url = "$source?v=2&name=a%20b"
        val small = webImageUrl(url, Size(321, 180))
        assertEquals(small, webImageUrl(url, Size(479, 225)))
        val params = Url(small).parameters
        assertEquals(url, params["url"])
        assertEquals("480", params["w"])
        assertEquals("webp", params["output"])
        assertEquals("800", Url(webImageUrl(url, Size(800, 480))).parameters["w"])
        assertEquals(small, webImageUrl(small, Size(320, 120)))
    }

    @Test fun originalsAndPreprocessedImagesAreNotResized() {
        val thumbnail = Size(160, 160)
        for (request in listOf(
            webImageUrl(source, Size.ORIGINAL),
            webImageUrl(source, Size(3000, 1500)),
            webImageUrl(albumImageUrl(source, AlbumImageSize.Grid), thumbnail),
            webImageUrl("https://cdn.sportsauce.ru/file.gif", thumbnail),
            webImageUrl("https://example.org/a.jpg", thumbnail),
        )) {
            assertNull(Url(request).parameters["w"])
            assertNull(Url(request).parameters["output"])
        }
        assertEquals("file:///cache/a", webImageUrl("file:///cache/a", thumbnail))
    }
}
