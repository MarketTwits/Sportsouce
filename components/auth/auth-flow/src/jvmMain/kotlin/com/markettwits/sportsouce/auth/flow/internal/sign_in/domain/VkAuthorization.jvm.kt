package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

import com.markettwits.sportsouce.auth.cloud.VkAuthorizationCode
import com.markettwits.sportsouce.auth.cloud.VkIdTokenApi
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.awt.Desktop
import java.net.InetSocketAddress
import java.net.URI
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.dsl.module

private const val LoopbackHost = "127.0.0.1"
private const val CallbackPath = "/oauth/vk"

internal actual val vkSignInModule = module {
    single<VkSignInProvider> { DesktopVkSignInProvider(get()) }
}

private class DesktopVkSignInProvider(private val tokenApi: VkIdTokenApi) : VkSignInProvider {
    override suspend fun authorize(client: VkClient): String? {
        val code = awaitDesktopVkCode(client) { uri ->
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                throw AuthException("Не удалось открыть браузер для входа через VK ID.")
            }
            Desktop.getDesktop().browse(uri)
        }
        return code?.let { tokenApi.exchangeCode(it) }
    }
}

internal suspend fun awaitDesktopVkCode(
    client: VkClient,
    openBrowser: (URI) -> Unit,
): VkAuthorizationCode? = withContext(Dispatchers.IO) {
    val server = HttpServer.create(InetSocketAddress(LoopbackHost, 0), 0)
    try {
        val port = server.address.port
        val authorization = client.newAuthorization("d_${port}_")
        val callback = CompletableDeferred<Result<VkAuthorizationCode?>>()

        server.createContext(CallbackPath) { exchange ->
            exchange.use {
                if (exchange.requestMethod != "GET" || exchange.requestURI.rawPath != CallbackPath ||
                    exchange.requestHeaders.getFirst("Host") != "$LoopbackHost:$port"
                ) {
                    exchange.sendResponseHeaders(404, -1)
                    return@use
                }
                val query = exchange.requestURI.rawQuery.orEmpty()
                val result = if (callback.isCompleted) null else authorization.receive(query)
                try {
                    exchange.respondToVkCallback(result)
                } finally {
                    // A closed browser tab must not discard an already received code.
                    if (result != null) callback.complete(result)
                }
            }
        }
        server.start()
        openBrowser(URI.create(authorization.url))
        awaitVkAuthorization { callback.await() }
    } finally {
        server.stop(0)
    }
}

private fun HttpExchange.respondToVkCallback(result: Result<VkAuthorizationCode?>?) {
    val accepted = result?.isSuccess == true
    val message = when {
        !accepted -> "Эта попытка входа недействительна."
        result.getOrNull() == null -> "Вход отменён. Вернитесь в СпортСоюз."
        else -> "Вернитесь в СпортСоюз, чтобы продолжить."
    }.encodeToByteArray()
    responseHeaders.set("Content-Type", "text/plain; charset=utf-8")
    responseHeaders.set("Cache-Control", "no-store")
    responseHeaders.set("Referrer-Policy", "no-referrer")
    sendResponseHeaders(if (accepted) 200 else 400, message.size.toLong())
    responseBody.use { it.write(message) }
}
