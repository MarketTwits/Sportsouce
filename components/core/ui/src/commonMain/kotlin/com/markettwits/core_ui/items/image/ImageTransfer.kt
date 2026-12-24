package com.markettwits.core_ui.items.image

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import coil3.Extras
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

internal val imageTransfer = Extras.Key<ImageTransfer?>(null)
internal val reducedPoster = Extras.Key<ImageThroughput?>(null)
internal val refiningPoster = Extras.Key(false)

internal enum class ImageRate {
    Normal, Slow, VerySlow;

    fun edge(requested: Int, detail: Boolean): Int = when (this) {
        Normal -> requested
        Slow -> minOf(requested, if (detail) 960 else 480)
        VerySlow -> minOf(requested, if (detail) 640 else 320)
    }
}

// A zero or unknown Android bandwidth is not evidence of a slow connection.
internal fun initialImageRate(kbps: Int): ImageRate = when (kbps) {
    in 1..640 -> ImageRate.VerySlow
    in 641..1536 -> ImageRate.Slow
    else -> ImageRate.Normal
}

// One estimate per loader. Ignore small bodies, header latency and ambiguous samples.
internal class ImageThroughput {
    private data class Estimate(
        val generation: Long,
        val rate: ImageRate = ImageRate.Normal,
        val previous: ImageRate? = null,
    )

    // PosterDemand observes both scroll and connection changes in the same snapshot.
    private val estimate = mutableStateOf(Estimate(-1))
    private val samples = Mutex()
    private val upgrades = Semaphore(1)

    fun rate(generation: Long): ImageRate =
        estimate.value.takeIf { it.generation == generation }?.rate ?: ImageRate.Normal

    // A platform hint only affects the initial size. It must not permanently block refinement.
    fun initialSizeRate(link: ImageNetwork): ImageRate =
        estimate.value.takeIf { it.generation == link.generation && it.previous != null }?.rate ?: link.initialRate

    fun slow(generation: Long): Boolean = rate(generation) != ImageRate.Normal

    suspend fun record(generation: Long, bytes: Long, bodyMillis: Long) {
        if (bytes < 32 * 1024 || bodyMillis < 0) return
        val perSecond = bytes.toDouble() * 1000 / bodyMillis.coerceAtLeast(1)
        samples.withLock {
            val previous = estimate.value
            if (previous.generation > generation) return
            val old = if (previous.generation == generation) previous else Estimate(generation)
            val sample = when {
                perSecond < 80 * 1024 -> ImageRate.VerySlow
                perSecond < 192 * 1024 -> ImageRate.Slow
                perSecond > 384 * 1024 -> ImageRate.Normal
                else -> null
            }
            val rate = when {
                sample == null || old.previous == null -> old.rate
                sample == old.previous -> sample
                sample != ImageRate.Normal && old.previous != ImageRate.Normal -> ImageRate.Slow
                else -> old.rate
            }
            val next = Estimate(generation, rate, sample)
            if (previous != next) Snapshot.withMutableSnapshot { estimate.value = next }
        }
    }

    // Optional refinements cannot crowd out first frames when several cards settle together.
    suspend fun <T> refine(visibleNetwork: () -> Long?, load: suspend () -> T): T {
        while (true) {
            awaitUpgrade(visibleNetwork)
            upgrades.withPermit {
                val generation = visibleNetwork()
                if (generation != null && !slow(generation)) return load()
            }
        }
    }

    // A handover invalidates the old estimate. Never start a refinement in a parked tab.
    suspend fun awaitUpgrade(visibleNetwork: () -> Long?) {
        snapshotFlow { visibleNetwork()?.let { !slow(it) } == true }.first { it }
    }
}

internal class ImageTransfer(val throughput: ImageThroughput, val generation: Long) {
    // When the transport has finished, decoding alone is no reason to spend another GET.
    val received = MutableStateFlow(false)
}
