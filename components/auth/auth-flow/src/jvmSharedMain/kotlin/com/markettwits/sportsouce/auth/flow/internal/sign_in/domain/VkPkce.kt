package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

import java.security.MessageDigest
import java.security.SecureRandom

internal fun VkClient.newAuthorization(statePrefix: String): VkAuthorization {
    val random = SecureRandom()
    fun nonce() = ByteArray(32).also(random::nextBytes).toPkceString()

    val verifier = nonce()
    val challenge = MessageDigest.getInstance("SHA-256").digest(verifier.encodeToByteArray()).toPkceString()
    return VkAuthorization(id, redirectUri, statePrefix + nonce(), verifier, challenge)
}
