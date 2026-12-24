package com.markettwits.core_ui.items.image

import coil3.disk.DiskCache
import coil3.network.NetworkClient
import coil3.network.NetworkHeaders
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.NetworkResponseBody
import okio.BufferedSink
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.buffer

// Only public CDN originals opt in, including zoom and resize fallbacks. Incomplete files live in
// Coil's LRU under a separate key and can never be decoded as a finished image.
internal class ResumableImageClient(
    private val delegate: NetworkClient,
    private val diskCache: () -> DiskCache?,
) : NetworkClient {
    override suspend fun <T> executeRequest(request: NetworkRequest, block: suspend (NetworkResponse) -> T): T {
        if (request.extras[resumeOriginal] != true || request.method != "GET" ||
            request.headers["Range"] != null || request.headers["Authorization"] != null ||
            request.headers["Cookie"] != null || request.headers.noStore()
        ) return delegate.executeRequest(request, block)
        val cache = diskCache() ?: return delegate.executeRequest(request, block)
        val key = "partial-v1:${request.url}"
        val prefix = cache.readPrefix(key)
        suspend fun fetch(part: Prefix?): T {
            val headers = request.headers.newBuilder().apply {
                set("Accept-Encoding", "identity")
                if (part != null) {
                    set("Range", "bytes=${part.size}-")
                    set("If-Range", part.tag)
                }
            }.build()
            return delegate.executeRequest(request.copy(headers = headers)) { response ->
                val h = response.headers
                val tag = h["ETag"]
                val length = h["Content-Length"]?.toLongOrNull()
                val identity = (h["Content-Encoding"] ?: "identity").equals("identity", true)
                val body = response.body
                val complete = when (response.code) {
                    206 -> {
                        if (part == null || body == null || !identity || h.noStore() || tag != part.tag ||
                            h["Content-Range"] != "bytes ${part.size}-${part.total - 1}/${part.total}" ||
                            (length != null && length != part.total - part.size)
                        ) throw InvalidRange()
                        val merged = NetworkHeaders.Builder().apply {
                            h.asMap().forEach { (name, values) -> if (name != "content-range") set(name, values) }
                            set("Content-Length", part.total.toString())
                        }.build()
                        response.copy(code = 200, headers = merged,
                            body = OriginalBody(body, cache, key, tag, part.total, part))
                    }
                    416 -> if (part != null) throw InvalidRange() else response
                    200 -> {
                        // The file changed or the server ignored Range. Never append a full response.
                        if (part != null) cache.discard(part.snapshot, key)
                        if (identity && body != null && tag != null && strongTag.matches(tag) &&
                            length != null && length in MIN_TOTAL..cache.maxSize && !h.noStore()
                        ) response.copy(body = OriginalBody(body, cache, key, tag, length, null))
                        else response
                    }
                    else -> response
                }
                val result = block(complete)
                if (response.code == 206 && part != null) cache.discard(part.snapshot, key)
                result
            }
        }
        if (prefix == null) return fetch(null)
        return try {
            prefix.snapshot.use { fetch(prefix) }
        } catch (_: InvalidRange) {
            cache.discard(prefix.snapshot, key)
            fetch(null)
        }
    }
}

private const val MIN_TOTAL = 1_048_576L
private const val MIN_PREFIX = 128L * 1024
private val strongTag = Regex("\"[!#-~]{1,256}\"")
private fun NetworkHeaders.noStore() = getAll("Cache-Control").any { it.contains("no-store", true) }
private class InvalidRange : IOException("Invalid CDN byte range")
private class Prefix(val snapshot: DiskCache.Snapshot, val size: Long, val tag: String, val total: Long)

private fun DiskCache.discard(snapshot: DiskCache.Snapshot, key: String) {
    snapshot.close()
    try {
        remove(key)
    } catch (_: IOException) {
        // A stale prefix is still validated with If-Range if it survives eviction.
    }
}

private fun DiskCache.readPrefix(key: String): Prefix? {
    val snapshot = runCatching { openSnapshot(key) }.getOrNull() ?: return null
    return runCatching {
        val size = fileSystem.metadata(snapshot.data).size ?: 0L
        fileSystem.read(snapshot.metadata) {
            val total = readLong()
            val tag = readUtf8()
            require(total in MIN_TOTAL..maxSize && size in MIN_PREFIX until total && strongTag.matches(tag))
            Prefix(snapshot, size, tag, total)
        }
    }.getOrElse {
        discard(snapshot, key)
        null
    }
}

private class OriginalBody(
    private val body: NetworkResponseBody,
    private val cache: DiskCache,
    private val key: String,
    private val tag: String,
    private val total: Long,
    private val prefix: Prefix?,
) : NetworkResponseBody by body {
    override suspend fun writeTo(sink: BufferedSink) {
        if (prefix != null) cache.fileSystem.source(prefix.snapshot.data).use {
            if (sink.writeAll(it) != prefix.size) throw InvalidRange()
        }
        body.writeTo(sink)
    }

    override suspend fun writeTo(fileSystem: FileSystem, path: Path) {
        try {
            if (prefix == null) body.writeTo(fileSystem, path)
            else fileSystem.sink(path).buffer().use { writeTo(it) }
            if (fileSystem.metadata(path).size != total) throw IOException("Incomplete CDN image")
        } catch (failure: Exception) {
            // Recover Coil's temporary file before its editor aborts. No second copy on cancellation.
            try {
                savePrefix(fileSystem, path)
            } catch (cacheError: Exception) {
                failure.addSuppressed(cacheError)
            }
            throw failure
        }
    }

    private fun savePrefix(fileSystem: FileSystem, path: Path) {
        val size = fileSystem.metadata(path).size ?: return
        if (size !in MIN_PREFIX until total || size <= (prefix?.size ?: 0L)) return
        prefix?.snapshot?.close()
        val editor = cache.openEditor(key) ?: return
        try {
            fileSystem.write(editor.metadata) { writeLong(total).writeUtf8(tag) }
            fileSystem.atomicMove(path, editor.data)
            editor.commit()
        } catch (error: Exception) {
            editor.abort()
            throw error
        }
    }
}
