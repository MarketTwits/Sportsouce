package com.markettwits.sportsouce.app.desktop

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DesktopStorageTest {
    @Test
    fun migrationPreservesNewDataAndDoesNotRestoreSignedOutCredentials() {
        val root = Files.createTempDirectory("sportsauce-migration-test")
        try {
            val legacy = Files.createDirectory(root.resolve("legacy"))
            val data = Files.createDirectory(root.resolve("data"))
            val cache = Files.createDirectory(root.resolve("cache"))
            val credentials = "sportsouce.auth.credential"
            val settings = "sportsouce.settings"
            val cart = "sportsouce.shop.cart"

            Files.writeString(legacy.resolve(credentials), "legacy credentials")
            Files.writeString(legacy.resolve(settings), "legacy settings")
            Files.writeString(legacy.resolve(cart), "legacy cart")
            Files.writeString(legacy.resolve("unrelated"), "unrelated")
            Files.writeString(data.resolve(settings), "new settings")

            val owner = Files.getOwner(root)
            migrateDesktopStorage(legacy, data, cache, owner)

            assertEquals("legacy credentials", Files.readString(data.resolve(credentials)))
            assertEquals("new settings", Files.readString(data.resolve(settings)))
            assertEquals("legacy cart", Files.readString(cache.resolve(cart)))
            assertFalse(Files.exists(data.resolve("unrelated")))
            assertEquals("unrelated", Files.readString(legacy.resolve("unrelated")))

            Files.delete(data.resolve(credentials))
            migrateDesktopStorage(legacy, data, cache, owner)
            assertFalse(Files.exists(data.resolve(credentials)))
        } finally {
            root.toFile().deleteRecursively()
        }
    }
}
