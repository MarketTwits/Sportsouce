package com.markettwits.sportsouce.auth.cloud.model.sign_in.response

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

@Serializable
class VkLoginConfig(
    val clientId: JsonPrimitive? = null,
    val redirectUri: String? = null,
) {
    val appId: String?
        get() = clientId?.content?.toIntOrNull()?.takeIf { it > 0 }?.toString()
}
