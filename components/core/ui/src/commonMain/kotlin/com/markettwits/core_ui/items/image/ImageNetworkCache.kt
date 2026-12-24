@file:OptIn(coil3.annotation.ExperimentalCoilApi::class)

package com.markettwits.core_ui.items.image

import coil3.network.CacheStrategy
import coil3.network.DeDupeConcurrentRequestStrategy
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.HttpException
import coil3.network.NetworkClient
import coil3.network.NetworkFetcher
import coil3.network.ktor3.asNetworkClient
import coil3.request.Options
import io.ktor.client.HttpClient
import kotlin.time.TimeSource

// Share a download through the existing disk cache. Do not retain negative responses
// (including a 404 for an upload that has not propagated to the CDN yet).
internal fun imageNetworkFetcher(
    wrap: ((NetworkClient) -> NetworkClient)? = null,
    client: () -> HttpClient = { HttpClient() },
) =
    NetworkFetcher.Factory(
        networkClient = {
            val network = client().asNetworkClient()
            ImageClient(wrap?.invoke(network) ?: network)
        },
        cacheStrategy = { PhotoCacheStrategy },
        concurrentRequestStrategy = { DeDupeConcurrentRequestStrategy() },
    )

// Coil has already checked its disk cache. Ktor without HttpCache would otherwise
// forward only-if-cached to the server even for a request explicitly marked offline.
private class ImageClient(private val delegate: NetworkClient) : NetworkClient {
    override suspend fun <T> executeRequest(request: NetworkRequest, block: suspend (NetworkResponse) -> T): T {
        if (request.headers["Cache-Control"]?.contains("only-if-cached") == true) {
            throw HttpException(NetworkResponse(code = 504))
        }
        val transfer = request.extras[imageTransfer] ?: return delegate.executeRequest(request, block)
        return delegate.executeRequest(request) consume@{ response ->
            if (response.code != 200 || response.body == null) return@consume block(response)
            // Measure only the body consumed by Coil. An exception or cancellation skips the sample.
            val start = TimeSource.Monotonic.markNow()
            val result = block(response)
            transfer.received.value = true
            val bytes = response.headers["Content-Length"]?.toLongOrNull()
            if (bytes != null) {
                transfer.throughput.record(transfer.generation, bytes, start.elapsedNow().inWholeMilliseconds)
            }
            result
        }
    }
}

internal object PhotoCacheStrategy : CacheStrategy {
    override suspend fun read(cacheResponse: NetworkResponse, networkRequest: NetworkRequest, options: Options) =
        if (cacheResponse.code >= 400) CacheStrategy.ReadResult(networkRequest)
        else CacheStrategy.DEFAULT.read(cacheResponse, networkRequest, options)

    override suspend fun write(
        cacheResponse: NetworkResponse?, networkRequest: NetworkRequest,
        networkResponse: NetworkResponse, options: Options,
    ) = if (networkResponse.code >= 400) CacheStrategy.WriteResult.DISABLED
        else CacheStrategy.DEFAULT.write(cacheResponse, networkRequest, networkResponse, options)
}
