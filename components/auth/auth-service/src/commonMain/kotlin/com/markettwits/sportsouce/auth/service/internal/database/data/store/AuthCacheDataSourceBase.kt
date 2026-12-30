package com.markettwits.sportsouce.auth.service.internal.database.data.store


import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.service.internal.database.data.entities.CredentialRealmCache

internal class AuthCacheDataSourceBase(
    private val userCache: CredentialStore,
) : AuthCacheDataSource {

    override suspend fun write(data: CredentialRealmCache) {
        userCache.set(value = data)
    }

    override suspend fun read(): CredentialRealmCache =
        userCache.get() ?: throw AuthException("Для продолжения авторизуйтесь в приложении")


    override suspend fun clearAll() {
        userCache.clear()
    }
}
