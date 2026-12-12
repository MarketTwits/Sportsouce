package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

import com.markettwits.sportsouce.auth.cloud.VkAuthorizationCode
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.VkLoginConfig
import io.ktor.http.URLBuilder
import io.ktor.http.URLDecodeException
import io.ktor.http.parseQueryString
import kotlin.io.encoding.Base64
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.module.Module

internal expect val vkSignInModule: Module

internal const val VK_SCOPE = "phone email"

internal fun vkAuthError() = AuthException("VK ID не подтвердил вход. Попробуйте ещё раз.")

internal fun interface VkSignInProvider {
    val nativeClient: VkClient? get() = null

    suspend fun authorize(client: VkClient): String?
}

internal class VkClient(val id: String, val redirectUri: String)

internal fun VkLoginConfig.toVkClient(websiteUrl: String): VkClient {
    val root = websiteUrl.removeSuffix("/") + "/"
    val id = appId
    // VK compares the exact redirect URI, including the trailing slash.
    if (id == null || !root.startsWith("https://") || (redirectUri != root && redirectUri != root.dropLast(1))) {
        throw AuthException("Вход через VK ID сейчас недоступен.")
    }
    return VkClient(id, root)
}

internal class VkAuthorization(
    val clientId: String,
    val redirectUri: String,
    val state: String,
    val verifier: String,
    challenge: String,
) {
    val url: String = URLBuilder("https://id.vk.ru/authorize").apply {
        parameters.append("client_id", clientId)
        parameters.append("redirect_uri", redirectUri)
        parameters.append("response_type", "code")
        parameters.append("scope", VK_SCOPE)
        parameters.append("state", state)
        parameters.append("code_challenge", challenge)
        parameters.append("code_challenge_method", "s256")
    }.buildString()

    fun receive(query: String): Result<VkAuthorizationCode?>? {
        // An Auth Tab returns VK's full query, including optional fields such as expires_in.
        // Bound it before parsing so duplicate parameters can never be truncated.
        if (query.length > 8192 || query.count { it == '&' } >= 32) return null
        val parameters = try {
            parseQueryString(query)
        } catch (_: URLDecodeException) {
            return null
        }
        if (parameters.getAll("state")?.singleOrNull() != state) return null
        if (parameters.getAll("error")?.singleOrNull() == "access_denied" &&
            "code" !in parameters && "device_id" !in parameters
        ) return Result.success(null)
        val code = parameters.getAll("code")?.singleOrNull()?.takeIf(String::isNotBlank)
        val deviceId = parameters.getAll("device_id")?.singleOrNull()?.takeIf(String::isNotBlank)
        if (code == null || deviceId == null || "error" in parameters) {
            return Result.failure(vkAuthError())
        }
        return Result.success(VkAuthorizationCode(clientId, redirectUri, code, deviceId, verifier, state))
    }
}

internal fun ByteArray.toPkceString(): String =
    Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(this)

internal suspend fun <T> awaitVkAuthorization(
    timeoutMillis: Long = 180_000,
    receive: suspend () -> Result<T>,
): T {
    val result = withTimeoutOrNull(timeoutMillis) { receive() }
        ?: throw AuthException("Время ожидания входа через VK ID истекло. Попробуйте ещё раз.")
    return result.getOrThrow()
}
