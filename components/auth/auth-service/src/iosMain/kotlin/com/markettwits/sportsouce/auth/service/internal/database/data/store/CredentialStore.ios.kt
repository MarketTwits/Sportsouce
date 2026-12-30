@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.markettwits.sportsouce.auth.service.internal.database.data.store

import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache
import kotlinx.cinterop.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import platform.CoreFoundation.*
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults
import platform.Security.*

internal actual val credentialStore: CredentialStore by lazy {
    KeychainCredentialStore(requireNotNull(NSBundle.mainBundle.bundleIdentifier) + ".session")
}

internal class KeychainCredentialStore(private val service: String) : CredentialStore {
    private val lock = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    // Keychain entries can survive removal of the app. A new container must start signed out.
    private suspend fun <T> access(block: (CFMutableDictionaryRef) -> T): T = withContext(Dispatchers.IO) {
        lock.withLock {
            withQuery { query ->
                val marker = "$service.initialized"
                val defaults = NSUserDefaults.standardUserDefaults
                if (!defaults.boolForKey(marker)) {
                    delete(query)
                    defaults.setBool(true, marker)
                }
                block(query)
            }
        }
    }

    override suspend fun get(): CredentialRealmCache? = access { query ->
        memScoped {
            CFDictionarySetValue(query, kSecReturnData, kCFBooleanTrue)
            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)
            if (status == errSecItemNotFound) return@memScoped null
            checkStatus(status)
            val data: CFDataRef = checkNotNull(result.value).reinterpret()
            try {
                val size = CFDataGetLength(data).toInt()
                val encoded = checkNotNull(CFDataGetBytePtr(data)).readBytes(size).decodeToString()
                json.decodeFromString<CredentialRealmCache>(encoded)
            } finally {
                CFRelease(data)
            }
        }
    }

    override suspend fun set(value: CredentialRealmCache) = access { query ->
        val bytes = json.encodeToString(CredentialRealmCache.serializer(), value).encodeToByteArray()
        val data = bytes.usePinned { checkNotNull(CFDataCreate(null, it.addressOf(0).reinterpret(), bytes.size.toLong())) }
        try {
            val status = dictionary { changes ->
                CFDictionarySetValue(changes, kSecValueData, data)
                SecItemUpdate(query, changes)
            }
            if (status == errSecItemNotFound) {
                CFDictionarySetValue(query, kSecValueData, data)
                CFDictionarySetValue(query, kSecAttrAccessible, kSecAttrAccessibleWhenUnlockedThisDeviceOnly)
                checkStatus(SecItemAdd(query, null))
            } else checkStatus(status)
        } finally {
            bytes.fill(0)
            CFRelease(data)
        }
    }

    override suspend fun clear() = access(::delete)

    private fun delete(query: CFMutableDictionaryRef) {
        val status = SecItemDelete(query)
        if (status != errSecItemNotFound) checkStatus(status)
    }

    private fun checkStatus(status: Int) {
        check(status == errSecSuccess) { "Keychain error ($status)" }
    }

    private inline fun <T> withQuery(block: (CFMutableDictionaryRef) -> T): T = dictionary { query ->
        val name = checkNotNull(CFStringCreateWithCString(null, service, kCFStringEncodingUTF8))
        val account = checkNotNull(CFStringCreateWithCString(null, "active", kCFStringEncodingUTF8))
        try {
            CFDictionarySetValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(query, kSecAttrService, name)
            CFDictionarySetValue(query, kSecAttrAccount, account)
            CFDictionarySetValue(query, kSecAttrSynchronizable, kCFBooleanFalse)
            block(query)
        } finally {
            CFRelease(account)
            CFRelease(name)
        }
    }

    // No retaining callbacks. All keys are constants and values live for the duration of the call.
    private inline fun <T> dictionary(block: (CFMutableDictionaryRef) -> T): T {
        val dictionary = checkNotNull(CFDictionaryCreateMutable(null, 0, null, null))
        return try { block(dictionary) } finally { CFRelease(dictionary) }
    }
}
