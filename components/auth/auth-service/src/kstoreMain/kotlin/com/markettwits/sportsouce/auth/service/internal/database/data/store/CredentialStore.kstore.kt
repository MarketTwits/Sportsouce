package com.markettwits.sportsouce.auth.service.internal.database.data.store

import com.markettwits.cahce.InStorageFileDirectory
import com.markettwits.cahce.store_wrapper.storeOfWrapper
import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache

private const val FILE_NAME = "sportsouce.auth.credential"

private val userCredentialStore = storeOfWrapper<CredentialRealmCache>(
    path = InStorageFileDirectory.path,
    fileName = FILE_NAME
)

internal actual val credentialStore: CredentialStore = object : CredentialStore {
    override suspend fun get() = userCredentialStore.get()
    override suspend fun set(value: CredentialRealmCache) {
        userCredentialStore.set(value)
    }
    override suspend fun clear() {
        userCredentialStore.delete()
    }
}
