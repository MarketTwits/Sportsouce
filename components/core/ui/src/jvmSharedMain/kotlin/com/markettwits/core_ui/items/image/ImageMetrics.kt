package com.markettwits.core_ui.items.image

import coil3.EventListener
import coil3.Extras
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.intercept.Interceptor
import coil3.network.NetworkClient
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.NetworkResponseBody
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.Options
import coil3.request.SuccessResult
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.BufferedSink
import okio.FileSystem
import okio.ForwardingSink
import okio.Path
import okio.buffer

// One transfer can serve multiple attempts. Only process-local ordinal numbers leave the probe.
internal class ImageMetrics(
    private val emit: (String) -> Unit,
    private val trace: (name: String, id: Int, begin: Boolean) -> Unit = { _, _, _ -> },
) : EventListener(), Interceptor {
    private val next = AtomicInteger()
    private val variants = ConcurrentHashMap<ByteString, Int>()
    private val attempt = Extras.Key(0)
    private val decoding = ConcurrentHashMap<Int, Long>()

    fun newSlot() = ImageFrameProbe(next.incrementAndGet(), emit)

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val url = request.data as? String ?: return chain.proceed()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return chain.proceed()
        val key = variants.computeIfAbsent(url.encodeUtf8().sha256()) { next.incrementAndGet() }
        val id = next.incrementAndGet()
        val tagged = request.newBuilder().apply { extras[attempt] = id }.build()
        val started = System.nanoTime()
        emit("request id=$id slot=${request.extras[consumerId] ?: 0} key=$key")
        var outcome = "error"
        try {
            val result = chain.withRequest(tagged).proceed()
            if (result is SuccessResult) {
                outcome = "${result.dataSource} width=${result.image.width} height=${result.image.height}"
            }
            return result.forSource(request)
        } catch (e: CancellationException) {
            outcome = "cancel"
            throw e
        } finally {
            if (decoding.remove(id) != null) trace("image.decode", id, false)
            emit("result id=$id us=${(System.nanoTime() - started) / 1000} source=$outcome")
        }
    }

    override fun decodeStart(request: ImageRequest, decoder: Decoder, options: Options) {
        val id = request.extras[attempt] ?: return
        trace("image.decode", id, true)
        decoding[id] = System.nanoTime()
    }

    override fun decodeEnd(request: ImageRequest, decoder: Decoder, options: Options, result: DecodeResult?) {
        val id = request.extras[attempt] ?: return
        val start = decoding.remove(id) ?: return
        trace("image.decode", id, false)
        emit("decode id=$id us=${(System.nanoTime() - start) / 1000}")
    }

    fun observe(client: NetworkClient) = object : NetworkClient {
        override suspend fun <T> executeRequest(request: NetworkRequest, block: suspend (NetworkResponse) -> T): T {
            val id = request.extras[attempt] ?: 0
            val start = System.nanoTime()
            trace("image.network", id, true)
            var headers = -1L
            var code = 0
            var bytes = 0L
            var outcome = "error"
            try {
                val result = client.executeRequest(request) responseBlock@{ response ->
                    headers = (System.nanoTime() - start) / 1000
                    code = response.code
                    val body = response.body ?: return@responseBlock block(response)
                    block(response.copy(body = MeasuredBody(body) { bytes += it }))
                }
                outcome = "ok"
                return result
            } catch (e: CancellationException) {
                outcome = "cancel"
                throw e
            } finally {
                trace("image.network", id, false)
                val elapsed = (System.nanoTime() - start) / 1000
                emit("network id=$id code=$code bytes=$bytes headers_us=$headers us=$elapsed outcome=$outcome")
            }
        }
    }
}

// Count body bytes consumed by Coil, not the advertised size. Include the last buffered
// fragment on cancellation. The caller retains ownership of its memory sink.
private class MeasuredBody(
    private val body: NetworkResponseBody,
    private val record: (Long) -> Unit,
) : NetworkResponseBody by body {
    override suspend fun writeTo(sink: BufferedSink) {
        val measured = object : ForwardingSink(sink) {
            override fun write(source: Buffer, byteCount: Long) {
                record(byteCount)
                super.write(source, byteCount)
            }
        }.buffer()
        try {
            body.writeTo(measured)
            measured.emit()
        } finally {
            record(measured.buffer.size)
        }
    }

    override suspend fun writeTo(fileSystem: FileSystem, path: Path) {
        fileSystem.sink(path).buffer().use { writeTo(it) }
    }
}
