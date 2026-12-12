package com.markettwits.sportsouce.auth.cloud.model.sign_in.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal class VkSignInRequest(@SerialName("access_token") val accessToken: String)
