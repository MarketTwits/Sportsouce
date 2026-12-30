package com.markettwits.core.errors.api.throwable

import io.ktor.client.engine.darwin.DarwinHttpRequestException
import kotlinx.coroutines.CancellationException
import platform.Foundation.*
import kotlin.test.*

class IosNetworkErrorTest {
    private fun failure(code: Long) = DarwinHttpRequestException(NSError(NSURLErrorDomain, code, null))

    @Test
    fun offlineAndTimeoutAreRetryableButTlsAndCancellationAreNot() {
        assertTrue(failure(NSURLErrorNotConnectedToInternet).isNetworkConnectionError())
        assertTrue(IllegalStateException(failure(NSURLErrorTimedOut)).isNetworkConnectionError())
        assertFalse(failure(NSURLErrorServerCertificateUntrusted).isNetworkConnectionError())
        assertFalse(CancellationException("cancelled").isNetworkConnectionError())
    }
}
