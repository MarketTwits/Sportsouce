package com.markettwits.core_ui.items.image

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ImageTransferTest {
    @Test fun initialBandwidthIsOnlyAHintUntilTheFirstMeasurements() = runBlocking {
        val link = ImageThroughput()
        val network = ImageNetwork(initialRate = initialImageRate(500))
        assertEquals(320, link.initialSizeRate(network).edge(800, false))
        assertEquals(ImageRate.Normal, initialImageRate(0))
        assertEquals(ImageRate.Slow, initialImageRate(900))
        assertEquals(ImageRate.Normal, initialImageRate(20000))
        assertFalse(link.slow(network.generation))
        repeat(2) { link.record(network.generation, 65536, 40) }
        assertEquals(ImageRate.Normal, link.initialSizeRate(network))
        assertEquals(ImageRate.VerySlow, link.initialSizeRate(network.copy(generation = 1)))
    }

    @Test fun speculativePosterWaitsForVisibleWorkButPromotionIsImmediate() = runBlocking {
        withTimeout(3000) {
            val demand = PosterDemand()
            val started = CompletableDeferred<Unit>()
            val finish = CompletableDeferred<Unit>()
            val visible = async {
                demand.load("visible", { ImageViewport.Visible }) {
                    started.complete(Unit)
                    finish.await()
                }
            }
            started.await()
            val next = async { demand.awaitApproach({ ImageViewport.Ahead }) { true } }
            val position = mutableStateOf(ImageViewport.Ahead)
            val promoted = async { demand.awaitApproach({ position.value }) { false } }
            kotlinx.coroutines.delay(120)
            assertFalse(next.isCompleted)
            assertFalse(promoted.isCompleted)
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            promoted.await()
            assertFalse(next.isCompleted)
            finish.complete(Unit)
            visible.await()
            Snapshot.sendApplyNotifications()
            next.await()
        }
    }

    @Test fun sizesNeverExceedThePhysicalTargetAndChangesRequireTwoSamples() = runBlocking {
        val link = ImageThroughput()
        suspend fun sample(ms: Long) = link.record(1, 65536, ms)
        fun edges() = link.rate(1).let { listOf(it.edge(800, false), it.edge(1600, true), it.edge(160, false)) }
        sample(500)
        assertEquals(listOf(800, 1600, 160), edges())
        sample(500)
        assertEquals(listOf(480, 960, 160), edges())
        sample(1600)
        sample(1600)
        assertEquals(listOf(320, 640, 160), edges())
        sample(40)
        sample(450)
        assertEquals(listOf(320, 640, 160), edges())
        sample(40)
        sample(40)
        assertEquals(listOf(800, 1600, 160), edges())
    }

    @Test fun requiresConsistentBodyRatesAndResetsOnHandover() = runBlocking {
        val link = ImageThroughput()
        repeat(5) { link.record(1, 1024, 500) }
        link.record(1, 65536, 1000)
        assertFalse(link.slow(1))
        link.record(1, 65536, 1000)
        assertTrue(link.slow(1))
        link.record(1, 65536, 50)
        assertTrue(link.slow(1))
        link.record(1, 65536, 50)
        assertFalse(link.slow(1))
        repeat(2) { link.record(1, 65536, 1000) }
        assertFalse(link.slow(2))
        link.record(2, 65536, 80)
        repeat(2) { link.record(1, 65536, 1000) }
        assertFalse(link.slow(2))
    }

    @Test fun upgradesRecheckVisibilityAfterWaitingForThePreviousPhoto() = runBlocking {
        withTimeout(2500) {
            val link = ImageThroughput()
            val active = mutableStateOf(true)
            val started = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val first = async { link.refine({ 1L }) { started.complete(Unit); release.await() } }
            started.await()
            val waiting = CompletableDeferred<Unit>()
            val second = async {
                link.refine({
                    waiting.complete(Unit)
                    if (active.value) 1L else null
                }) { "settled" }
            }
            waiting.await()
            Snapshot.withMutableSnapshot { active.value = false }
            release.complete(Unit)
            first.await()
            kotlinx.coroutines.yield()
            assertFalse(second.isCompleted)
            Snapshot.withMutableSnapshot { active.value = true }
            assertEquals("settled", second.await())
        }
    }

    @Test fun visibleLoadStopsWhenTheLastMatchingConsumerLeaves() = runBlocking {
        withTimeout(2500) {
            val demand = PosterDemand()
            val position = mutableStateOf(ImageViewport.Fast)
            val started = CompletableDeferred<Unit>()
            val cancelled = CompletableDeferred<Unit>()
            val opened = CompletableDeferred<Unit>()
            var attempts = 0
            val card = async {
                demand.load("poster-800", { position.value }) {
                    if (++attempts == 1) {
                        started.complete(Unit)
                        try { awaitCancellation() } finally { cancelled.complete(Unit) }
                    }
                    "restored"
                }
            }
            started.await()
            val detail = async {
                demand.load("poster-800", { ImageViewport.Detail }) {
                    opened.complete(Unit)
                    awaitCancellation()
                }
            }
            opened.await()
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Hidden }
            repeat(3) { kotlinx.coroutines.yield() }
            assertFalse(cancelled.isCompleted)
            detail.cancel()
            detail.join()
            // No Compose scene is running to dispatch the registry mutation.
            Snapshot.sendApplyNotifications()
            cancelled.await()
            assertFalse(card.isCompleted)
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            assertEquals("restored", card.await())
            assertEquals(2, attempts)
        }
    }

    @Test fun reversalCancelsSpeculationAndVisibleConsumerResumes() = runBlocking {
        withTimeout(2500) {
            val position = mutableStateOf(ImageViewport.Ahead)
            val viewport = { position.value }
            val started = CompletableDeferred<Unit>()
            val cancelled = CompletableDeferred<Unit>()
            var calls = 0
            val result = async {
                PosterDemand().load("poster", viewport, { true }) {
                    if (++calls == 1) {
                        started.complete(Unit)
                        try { awaitCancellation() } finally { cancelled.complete(Unit) }
                    }
                    "photo"
                }
            }
            started.await()
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Hidden }
            cancelled.await()
            Snapshot.withMutableSnapshot { position.value = ImageViewport.Visible }
            assertEquals("photo", result.await())
            assertEquals(2, calls)
        }
    }
}
