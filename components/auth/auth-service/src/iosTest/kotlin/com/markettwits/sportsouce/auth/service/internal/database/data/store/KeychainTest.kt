package com.markettwits.sportsouce.auth.service.internal.database.data.store

import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache
import kotlinx.coroutines.runBlocking
import kotlin.test.*
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults

class KeychainTest {
    @Test
    fun twoInstallationsHaveIndependentCredentials() = runBlocking {
        val base = "com.markettwits.tests." + NSUUID().UUIDString
        val names = listOf("$base.dev", base)
        val (dev, prod) = names.map { KeychainCredentialStore(it) }
        val a = CredentialRealmCache(7L, "a@example.invalid", "a", "fixture", "A")
        val b = CredentialRealmCache(8L, "b@example.invalid", "b", "fixture", "B")
        try {
            dev.set(a)
            assertNull(prod.get())
            prod.set(b)
            assertEquals(a, KeychainCredentialStore(names.first()).get())
            dev.clear()
            assertEquals(b, KeychainCredentialStore(names.last()).get())
        } finally {
            dev.clear()
            prod.clear()
            for (name in names) NSUserDefaults.standardUserDefaults.removeObjectForKey("$name.initialized")
        }
    }

    @Test
    fun isolatedSessionSurvivesRecreationAndClearsOnReinstall() = runBlocking {
        val service = "com.markettwits.tests." + NSUUID().UUIDString
        val credentials = CredentialRealmCache(7L, "fixture@example.invalid", "проверка", "example", "sample")
        val store = KeychainCredentialStore(service)
        try {
            assertNull(store.get())
            store.set(credentials)
            val reopened = KeychainCredentialStore(service)
            assertEquals(credentials, reopened.get())
            val changed = credentials.copy(password = "другой")
            reopened.set(changed)
            assertEquals(changed, store.get())
            reopened.clear()
            assertNull(store.get())
            store.set(credentials)
            NSUserDefaults.standardUserDefaults.removeObjectForKey("$service.initialized")
            assertNull(KeychainCredentialStore(service).get())
        } finally {
            store.clear()
            NSUserDefaults.standardUserDefaults.removeObjectForKey("$service.initialized")
        }
    }
}
