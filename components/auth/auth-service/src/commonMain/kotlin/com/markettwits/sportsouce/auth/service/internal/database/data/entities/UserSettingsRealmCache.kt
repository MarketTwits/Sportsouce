package com.markettwits.sportsouce.auth.service.internal.database.data.entities

import kotlinx.serialization.Serializable


@Serializable
internal data class CredentialRealmCache(
    val userId: Long,
    val email: String,
    val password: String? = null,
    val accessToken: String,
    val refreshToken: String,
)


