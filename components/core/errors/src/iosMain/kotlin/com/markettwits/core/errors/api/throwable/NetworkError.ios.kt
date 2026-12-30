package com.markettwits.core.errors.api.throwable

import io.ktor.client.engine.darwin.DarwinHttpRequestException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import platform.Foundation.*

actual fun Throwable.isNetworkConnectionError(): Boolean {
    for (error in generateSequence(this) { it.cause }.take(8)) {
        when (error) {
            is CancellationException -> return false
            is HttpRequestTimeoutException, is SocketTimeoutException -> return true
            is DarwinHttpRequestException -> return error.origin.domain == NSURLErrorDomain &&
                when (error.origin.code) {
                    NSURLErrorNotConnectedToInternet, NSURLErrorNetworkConnectionLost,
                    NSURLErrorTimedOut, NSURLErrorCannotFindHost, NSURLErrorDNSLookupFailed,
                    NSURLErrorCannotConnectToHost, NSURLErrorDataNotAllowed -> true
                    else -> false
                }
        }
    }
    return false
}
