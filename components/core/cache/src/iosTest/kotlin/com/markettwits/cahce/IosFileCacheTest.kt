package com.markettwits.cahce

import com.markettwits.cahce.store_wrapper.storeOfWrapper
import com.markettwits.cahce.execute.loadThenRefresh
import kotlinx.coroutines.runBlocking
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import platform.Foundation.*
import kotlin.test.*

class IosFileCacheTest {
    @OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
    @Test
    fun interruptedFeedCacheIsReplacedWithoutTouchingOtherFiles() = runBlocking {
        val root = NSTemporaryDirectory() + "sportsauce-test-" + NSUUID().UUIDString
        val files = NSFileManager.defaultManager
        assertTrue(files.createDirectoryAtPath(root, true, null, null))
        try {
            val name = "sportsouce.review"
            fun store(file: String) = storeOfWrapper<String>(root, file, null, false, Json)
            val retained = listOf("sportsouce.start.search", "sportsouce.shop.cart", "filterCached")
            for (file in retained) store(file).set("saved-$file")
            for (bad in listOf("", "\"truncated", "{}")) {
                SystemFileSystem.sink(Path(root, name)).buffered().use { it.writeString(bad) }
                val feed = object : InStorageSingleCache<String>(store(name)) {}
                val seen = mutableListOf<String>()
                feed.loadThenRefresh(launch = { "fresh" }, emit = { seen.add(it) })
                assertEquals(listOf("fresh"), seen)
                assertEquals("fresh", store(name).get())
                for (file in retained) assertEquals("saved-$file", store(file).get())
            }
        } finally {
            files.removeItemAtPath(root, null)
        }
    }

    @OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
    @Test
    fun reopenKStoreAndClearOnlyDisposableData() = runBlocking {
        val root = NSTemporaryDirectory() + "sportsauce-test-" + NSUUID().UUIDString
        val files = NSFileManager.defaultManager
        assertTrue(files.createDirectoryAtPath(root, true, null, null))
        try {
            fun store(name: String) = storeOfWrapper<String>(root, name, null, false, Json)
            val disposable = "sportsouce.starts"
            val cart = "sportsouce.shop.cart"
            store(disposable).set("Новосибирск")
            store(cart).set("item")
            assertEquals("Новосибирск", store(disposable).get())
            val manager = IosCacheManager(root)
            assertTrue(manager.measure().dataBytes > 0L)
            manager.clear()
            assertNull(store(disposable).get())
            assertEquals("item", store(cart).get())
            assertEquals(0L, manager.measure().dataBytes)
        } finally {
            files.removeItemAtPath(root, null)
        }
    }
}
