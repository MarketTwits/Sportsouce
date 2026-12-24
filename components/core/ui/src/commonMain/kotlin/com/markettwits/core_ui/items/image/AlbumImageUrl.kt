package com.markettwits.core_ui.items.image

import io.ktor.http.Url
import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLParameter

/** Stable sizes keep CDN and Coil caches shared between albums, grids and the viewer. */
enum class AlbumImageSize(val pixels: Int, internal val quality: Int) {
    Preview(48, 40),
    Filmstrip(160, 65),
    Grid(480, 72),
    Cover(960, 78),
    Full(1600, 82),
}

/** Presentation-only transformation; repositories and navigation retain the original photo URL. */
fun albumImageUrl(original: String, size: AlbumImageSize): String = AlbumPhoto(original).url(size)

// One resolution per mounted photo, shared by its placeholders, requests and cache lookups.
internal class AlbumPhoto(private val input: String) {
    val original = albumOriginalUrl(input)
    private val variants = if (runCatching { Url(original).isPublicPhoto() }.getOrDefault(false))
        PhotoVariants(original) else null

    fun url(size: AlbumImageSize) = variants?.url(size.pixels, size.quality) ?: input

    fun originalKey(size: AlbumImageSize) = originalKeyForSize(original, size)

    fun placeholder(size: AlbumImageSize, tiny: String, cached: (String) -> Boolean): String {
        fun candidate(other: AlbumImageSize): String? =
            originalKey(other).takeIf(cached) ?: url(other).takeIf(cached)

        originalKey(AlbumImageSize.Full).takeIf(cached)?.let { return it }
        if (size != AlbumImageSize.Full) originalKey(size).takeIf(cached)?.let { return it }
        if (size == AlbumImageSize.Grid) {
            url(AlbumImageSize.Full).takeIf(cached)?.let { return it }
        } else {
            candidate(AlbumImageSize.Grid)?.let { return it }
            if (size == AlbumImageSize.Full) candidate(AlbumImageSize.Filmstrip)?.let { return it }
        }
        return originalKey(AlbumImageSize.Preview).takeIf(cached) ?: tiny
    }
}

internal fun originalKeyForSize(original: String, size: AlbumImageSize) =
    "$original#album-${if (size == AlbumImageSize.Full) "original" else size.pixels}"

internal class PhotoVariants(val original: String) {
    // All sizes share the same escaped source, including its version query.
    private val escaped = original.encodeURLParameter().replace("%3A", ":").replace("%2F", "/")

    fun url(edge: Int, quality: Int = when {
        edge <= 160 -> 65
        edge <= 480 -> 72
        edge <= 960 -> 78
        else -> 82
    }): String = "https://img.sportsauce.ru/insecure/rs:fit:$edge:$edge/q:$quality/plain/$escaped@webp"
}

/** Resolve the independent CDN source for full quality and proxy failover. */
internal fun albumOriginalUrl(original: String): String {
    val url = runCatching { Url(original) }.getOrNull() ?: return original
    if (url.protocol.name !in listOf("https", "http")) return original
    return when {
        url.host.equals("cdn.sportsauce.ru", ignoreCase = true) -> original.substringBefore('#')
        url.host.equals("img.sportsauce.ru", ignoreCase = true) && "/plain/" in url.encodedPath -> {
            val nested = runCatching {
                url.encodedPath.substringAfter("/plain/").substringBefore('@').decodeURLPart()
            }.getOrNull() ?: return original
            val parsed = runCatching { Url(nested) }.getOrNull()
            if (parsed?.host?.equals("cdn.sportsauce.ru", ignoreCase = true) != true) return original
            nested
        }
        else -> return original
    }
}

internal val PREVIEW_PREFIX = PhotoVariants("").url(AlbumImageSize.Preview.pixels, AlbumImageSize.Preview.quality)
    .removeSuffix("@webp")
