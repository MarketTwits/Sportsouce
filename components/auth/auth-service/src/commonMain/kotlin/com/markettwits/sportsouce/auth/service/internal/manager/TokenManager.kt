package com.markettwits.sportsouce.auth.service.internal.manager


internal interface TokenManager {

    fun decode(token: String): Payload

    fun isValidUntil(expiresAt: Long) : Boolean

}