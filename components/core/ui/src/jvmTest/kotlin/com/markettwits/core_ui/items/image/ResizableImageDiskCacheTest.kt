package com.markettwits.core_ui.items.image

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ResizableImageDiskCacheTest {
    @Test
    fun waitsForAnOpenImageAndTrimsTheLeastRecentEntryWithoutRestart() = runBlocking {
        val folder = createTempDirectory().toFile()
        var limit: Long? = null
        val cache = ResizableImageDiskCache(folder.toOkioPath()) { limit }
        try {
            assertNull(cache.openEditor("unconfigured"))
            limit = 1_000
            cache.put("older", 300)
            cache.put("newer", 300)
            assertEquals(602L, cache.measure())

            val reader = assertNotNull(cache.openSnapshot("newer"))
            limit = 450
            val measurement = async(start = CoroutineStart.UNDISPATCHED) { cache.measure() }
            try {
                assertFalse(measurement.isCompleted)
                assertNull(cache.openEditor("while-resizing"))
                assertEquals(300, cache.fileSystem.read(reader.data) { readByteArray().size })
            } finally {
                reader.close()
            }
            assertEquals(301L, measurement.await())
            assertNull(cache.openSnapshot("older"))
            assertNotNull(cache.openSnapshot("newer")).close()

            limit = 1_000
            cache.put("extra", 300)
            assertEquals(602L, cache.measure())
            cache.clear()
            assertEquals(0L, cache.measure())
        } finally {
            cache.shutdown()
            folder.deleteRecursively()
        }
    }

    private fun ResizableImageDiskCache.put(key: String, size: Int) {
        val entry = assertNotNull(openEditor(key))
        fileSystem.write(entry.data) { write(ByteArray(size)) }
        fileSystem.write(entry.metadata) { writeUtf8("m") }
        entry.commit()
    }
}
