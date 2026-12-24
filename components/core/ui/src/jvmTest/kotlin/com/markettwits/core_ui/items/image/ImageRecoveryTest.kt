package com.markettwits.core_ui.items.image

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import coil3.network.HttpException
import coil3.network.NetworkHeaders
import coil3.network.NetworkResponse
import java.io.IOException
import javax.net.ssl.SSLHandshakeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

class ImageRecoveryTest {
    @Test fun retryAfterSurvivesAChangeOfConnectionAndNeverResetsTheTimer() {
        val clock = TestTimeSource()
        val date = retryAfterMillis("Sun, 06 Nov 1994 08:49:37 GMT") { 784111772000L }
        assertEquals(5000L, date)
        assertEquals(date, retryAfterMillis("5"))
        val failure = ImageRecovery.Failure(date, clock)
        assertEquals(5000L, failure.delayMillis(restored = false, retries = 0))
        clock += 1500.milliseconds
        assertEquals(3500L, failure.delayMillis(restored = true, retries = 0))
        clock += 3500.milliseconds
        assertEquals(0L, failure.delayMillis(restored = true, retries = 0))
        assertEquals(1000L, failure.delayMillis(restored = false, retries = 0))
        assertEquals(3000L, failure.delayMillis(restored = false, retries = 1))
        assertNull(failure.delayMillis(restored = false, retries = 2))
        failure.retrying = true
        assertNull(failure.delayMillis(restored = false, retries = 0))
        assertEquals(1000L, failure.delayMillis(restored = true, retries = 0))
    }

    @Test fun wrappedRateLimitKeepsBothFormsOfRetryAfter() {
        for (code in listOf(429, 503)) {
            for (value in listOf("5", "Sun, 06 Nov 1994 08:49:37 GMT")) {
                val headers = NetworkHeaders.Builder().add("Retry-After", value).build()
                val response = HttpException(NetworkResponse(code = code, headers = headers))
                assertEquals(5000L, IOException("wrapped", response).imageRetryDelay(true) { 784111772000L })
            }
        }
        assertEquals(0L, java.net.SocketTimeoutException().imageRetryDelay(false))
    }

    @Test fun initialRegistrationAndFocusChangesNeverRestartAnUnfinishedPhoto() = runBlocking {
        Scene().use {
            it.frame()
            it.online(1)
            it.frames(1300)
            it.online(2)
            it.frames(1300)
            assertEquals(0, it.attempts)
        }
    }

    @Test fun hiddenPhotoOnlyRestartsOnceAfterReturningToTheNewConnection() = runBlocking {
        Scene().use {
            it.active = false
            it.frame()
            it.online(2, handover = true)
            it.frames(1300)
            assertEquals(0, it.attempts)
            it.active = true
            it.frames(1500)
            assertEquals(1, it.attempts)
            it.online(2, handover = true)
            it.frames(1300)
            assertEquals(1, it.attempts)
        }
    }

    @Test fun offlineStateDoesNotMaskPermanentErrors() {
        for (code in listOf(401, 403, 404, 410)) {
            assertFalse(HttpException(NetworkResponse(code = code)).retryableImageFailure(offline = true))
        }
        for (code in listOf(429, 503, 504)) {
            assertTrue(HttpException(NetworkResponse(code = code)).retryableImageFailure(offline = true))
        }
        assertFalse(IOException("wrapped", SSLHandshakeException("bad certificate")).retryableImageFailure(true))
        assertFalse(IOException("wrapped", CancellationException()).retryableImageFailure(true))
    }

    @Test fun connectionChangeWhileRetryIsStalledCanRecoverAgain() = runBlocking {
        Scene().use {
            it.recovery.failed(IOException("offline"))
            it.frame()
            it.online(1)
            it.frames(500)
            assertEquals(1, it.attempts)
            it.disconnect(1)
            it.online(2)
            it.frames(1800)
            assertEquals(2, it.attempts)
            it.recovery.success()
            it.disconnect(2)
            it.online(3)
            it.frames(500)
            assertEquals(2, it.attempts)
        }
    }

    @Test fun successfulRetryDuringHandoverCancelsThePendingRestart() = runBlocking {
        Scene().use {
            it.recovery.failed(IOException("offline"))
            it.online(1)
            it.frames(500)
            assertEquals(1, it.attempts)
            it.disconnect(1)
            it.online(2)
            it.frames(200)
            it.recovery.success()
            it.frames(1100)
            assertEquals(1, it.attempts)
        }
    }

    @Test fun permanentFailureReportedDuringOutageStaysPermanent() = runBlocking {
        Scene().use {
            it.recovery.failed(SSLHandshakeException("bad certificate"))
            it.frame()
            it.online(1)
            it.frames(500)
            assertEquals(0, it.attempts)
            it.disconnect(1)
            it.recovery.failed(HttpException(NetworkResponse(code = 410)))
            it.online(2)
            it.frames(500)
            assertEquals(0, it.attempts)
        }
    }

    @Test fun inactiveOrSuccessfulPhotoIsNeverReplaced() = runBlocking {
        Scene().use {
            it.active = false
            it.recovery.failed(IOException("offline"))
            it.frame()
            it.online(1)
            it.frames(450)
            assertEquals(0, it.attempts)
            it.recovery.success()
            it.active = true
            it.frames(450)
            assertEquals(0, it.attempts)
        }
    }

    private class Scene : AutoCloseable {
        private val connection = mutableStateOf(ImageNetwork(online = false))
        val recovery = ImageRecovery(connection)
        var active by mutableStateOf(true)
        var attempts = 0
        private val scene = ImageComposeScene(140, 140) {
            CompositionLocalProvider(LocalImageTabActive provides rememberUpdatedState(active)) {
                Box(recovery.watch(Modifier.fillMaxSize()) { attempts++ })
            }
        }
        suspend fun frame() {
            delay(10)
            scene.render(System.nanoTime()).close()
        }
        suspend fun frames(millis: Int) = repeat(millis / 20) {
            delay(10)
            frame()
        }
        suspend fun disconnect(generation: Long) {
            connection.value = ImageNetwork(online = false, generation = generation)
            frame()
            frame()
        }
        fun online(generation: Long, handover: Boolean = false) {
            connection.value = ImageNetwork(online = true, generation = generation, handover = handover)
        }
        override fun close() = scene.close()
    }
}
