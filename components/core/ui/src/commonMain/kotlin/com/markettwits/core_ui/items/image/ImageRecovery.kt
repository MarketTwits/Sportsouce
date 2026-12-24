package com.markettwits.core_ui.items.image

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalWindowInfo
import coil3.PlatformContext
import coil3.compose.LocalPlatformContext
import coil3.network.HttpException
import coil3.request.ImageRequest
import io.ktor.http.fromHttpToGmtDate
import io.ktor.util.date.GMTDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okio.IOException
import kotlin.random.Random
import kotlin.time.TimeSource

internal data class ImageNetwork(
    val online: Boolean = true,
    val generation: Long = 0,
    // Focus changes on desktop may resume failures, but must never interrupt a healthy download.
    val handover: Boolean = false,
    val metered: Boolean = false,
    val initialRate: ImageRate = ImageRate.Normal,
)
internal expect fun imageNetwork(context: PlatformContext): State<ImageNetwork>

// A parked feed can remain composed for 30 seconds without being placed.
// One live signal per retained tab. Outside the tab host, skip observing visibility altogether.
val LocalImageTabActive = staticCompositionLocalOf<State<Boolean>?> { null }

@Composable
internal fun imageRequestsActive() = LocalImageTabActive.current?.value != false
private val recoverySlots = Semaphore(3)

internal fun Throwable.retryableImageFailure(offline: Boolean = false): Boolean =
    imageRetryDelay(offline) != null

internal fun Throwable.imageRetryDelay(offline: Boolean, now: () -> Long = { GMTDate().timestamp }): Long? {
    // A concurrent network loss must not override a server refusal, TLS error or cancellation.
    var transient = offline
    for (cause in generateSequence(this) { it.cause }.take(8)) {
        if (cause is CancellationException) return null
        if (cause is HttpException) {
            return when (cause.response.code) {
                408, 429, 500, 502, 503, 504 -> retryAfterMillis(cause.response.headers["Retry-After"], now)
                else -> null
            }
        }
        val type = cause::class.simpleName.orEmpty()
        if ("SSL" in type || "Certificate" in type) return null
        if (cause is IOException || "Timeout" in type) transient = true
    }
    return if (transient) 0L else null
}

internal fun retryAfterMillis(header: String?, now: () -> Long = { GMTDate().timestamp }): Long {
    val value = header?.trim() ?: return 0
    value.toLongOrNull()?.let { return it.coerceIn(0, Long.MAX_VALUE / 1000) * 1000 }
    return runCatching { (value.fromHttpToGmtDate().timestamp - now()).coerceAtLeast(0) }.getOrDefault(0)
}

internal class ImageRecovery(private val network: State<ImageNetwork>) {
    private var startedOn = network.value.generation
    private var awaitingFirstResult = true
    private var retries = 0
    private var pending by mutableStateOf<Failure?>(null)
    private var visible by mutableStateOf(false)
    var attempt by mutableIntStateOf(0)
        private set

    internal class Failure(private val retryAfter: Long, clock: TimeSource = TimeSource.Monotonic) {
        private val since = clock.markNow()
        var retrying = false

        fun delayMillis(restored: Boolean, retries: Int): Long? {
            // A retry can itself outlive the connection. Give it a grace period on the
            // next validated network, but never start a second retry on the same one.
            val backoff = when {
                restored && retrying -> 1000L
                restored -> 0L
                retrying || retries >= 2 -> return null
                retries == 0 -> 1000L
                else -> 3000L
            }
            return maxOf(backoff, retryAfter - since.elapsedNow().inWholeMilliseconds)
        }
    }

    fun success() {
        awaitingFirstResult = false
        if (pending != null) visible = false
        pending = null
        retries = 0
        startedOn = network.value.generation
    }

    fun failed(error: Throwable) {
        awaitingFirstResult = false
        pending = error.imageRetryDelay(offline = !network.value.online)?.let { Failure(it) }
    }

    // The shared connection state needs no per-image collector. Observe visibility only for retries.
    @Composable
    fun watch(modifier: Modifier, restart: (() -> Unit)? = null): Modifier {
        val failure = pending
        if (failure == null && !awaitingFirstResult) return modifier
        val connection = network.value
        if (failure == null) {
            if (connection.online && connection.handover && connection.generation != startedOn) {
                // A socket on the old connection may never report an error. Reuse the
                // grace period and the same bounded queue as an interrupted retry.
                SideEffect {
                    if (awaitingFirstResult) {
                        awaitingFirstResult = false
                        pending = Failure(0).apply { retrying = true }
                    }
                }
            }
            return modifier
        }
        val currentRestart by rememberUpdatedState(restart)
        val active = imageRequestsActive() && LocalWindowInfo.current.isWindowFocused && visible
        LaunchedEffect(failure, connection, active) {
            if (!active || !connection.online) return@LaunchedEffect
            val restored = connection.generation != startedOn
            val wait = failure.delayMillis(restored, retries) ?: return@LaunchedEffect
            delay(wait + Random.nextLong(150))
            recoverySlots.withPermit {
                if (network.value != connection || failure !== pending) return@withPermit
                startedOn = connection.generation
                retries = if (restored) 0 else retries + 1
                failure.retrying = true
                currentRestart?.invoke() ?: run { attempt++ }
                awaitCancellation()
            }
        }
        return modifier.onVisibilityChanged(minFractionVisible = .01f) { visible = it }
    }
}

@Composable
internal fun rememberImageRecovery(model: Any?): ImageRecovery? {
    // A refinement already has a usable image. Do not retry an optional upgrade.
    if (model is ImageRequest && model.extras[refiningPoster] == true) return null
    val url = (if (model is ImageRequest) model.data else model) as? String ?: return null
    if (!url.startsWith("https://") && !url.startsWith("http://")) return null
    val context = LocalPlatformContext.current
    return remember(context, url) { ImageRecovery(imageNetwork(context)) }
}
