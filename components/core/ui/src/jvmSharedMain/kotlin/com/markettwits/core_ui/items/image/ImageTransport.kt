package com.markettwits.core_ui.items.image

import coil3.network.NetworkClient
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.ktor3.asNetworkClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** Android only. Separate dispatch queues share one HTTP/2 connection pool and TLS sessions. */
internal class ImageTransport(log: ((String) -> Unit)? = null) {
    private val base = OkHttpClient.Builder().apply {
        if (log != null) eventListenerFactory { ImageCallMetrics(log) }
    }.build()
    private val started = AtomicBoolean()

    fun connect() {
        if (!started.compareAndSet(false, true) || base.connectionPool.connectionCount() != 0) return
        val request = Request.Builder().url("https://img.sportsauce.ru/health").head().build()
        val call = base.newCall(request)
        call.timeout().timeout(2, TimeUnit.SECONDS)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = Unit
            override fun onResponse(call: Call, response: Response) = response.close()
        })
    }

    private fun client(limit: Int) = HttpClient(OkHttp) {
        engine {
            preconfigured = base.newBuilder()
                .dispatcher(Dispatcher().apply { maxRequestsPerHost = limit })
                .build()
        }
    }

    val primary by lazy { client(5) }
    private val previews by lazy { client(3).asNetworkClient() }
    private val neighbours by lazy { client(1).asNetworkClient() }

    fun prioritize(main: NetworkClient) = object : NetworkClient {
        override suspend fun <T> executeRequest(
            request: NetworkRequest,
            block: suspend (NetworkResponse) -> T,
        ): T {
            val client = when {
                request.url.startsWith(PREVIEW_PREFIX) -> previews
                request.extras[imageViewport]?.invoke() == ImageViewport.Ahead -> neighbours
                else -> main
            }
            return client.executeRequest(request, block)
        }
    }
}
