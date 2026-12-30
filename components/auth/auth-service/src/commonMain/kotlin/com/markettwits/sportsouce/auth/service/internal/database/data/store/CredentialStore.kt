package com.markettwits.sportsouce.auth.service.internal.database.data.store

import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache

internal interface CredentialStore {
    suspend fun get(): CredentialRealmCache?
    suspend fun set(value: CredentialRealmCache)
    suspend fun clear()
}

internal expect val credentialStore: CredentialStore
