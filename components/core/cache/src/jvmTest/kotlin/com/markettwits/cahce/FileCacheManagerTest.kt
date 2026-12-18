package com.markettwits.cahce

import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FileCacheManagerTest {
    @Test
    fun measuresAndClearsOnlyTemporaryFilesWithoutFollowingLinks() = runBlocking {
        val storage = createTempDirectory().toFile()
        try {
            val root = storage.resolve("cache").apply { mkdir() }
            val account = storage.resolve("account").apply { writeText("account") }
            Files.createSymbolicLink(root.resolve("external").toPath(), account.toPath())
            val temporary = root.resolve("web").apply { mkdir() }
            temporary.resolve("snapshot").writeBytes(ByteArray(120))
            val data = root.resolve("sportsouce.review").apply { writeBytes(ByteArray(340)) }
            val pending = root.resolve("sportsouce.review.temp").apply { writeText("pending write") }
            val coil = root.resolve(IMAGE_CACHE_DIRECTORY).apply { mkdir() }
            coil.resolve("entry").writeBytes(ByteArray(512))
            val cart = root.resolve("sportsouce.shop.cart").apply { writeText("cart") }
            val history = root.resolve("sportsouce.start.search").apply { writeText("history") }
            val filter = root.resolve("filterCached").apply { writeText("filter") }
            val cache = FileCacheManager(root)

            assertEquals(CachedFiles(340, 120), cache.measure())
            cache.clear()
            assertEquals(CachedFiles(0, 0), cache.measure())
            assertFalse(temporary.exists())
            assertFalse(data.exists())
            assertTrue(coil.resolve("entry").exists())
            assertEquals("cart", cart.readText())
            assertEquals("history", history.readText())
            assertEquals("filter", filter.readText())
            assertEquals("pending write", pending.readText())
            assertEquals("account", account.readText())
        } finally {
            storage.deleteRecursively()
        }
    }
}
