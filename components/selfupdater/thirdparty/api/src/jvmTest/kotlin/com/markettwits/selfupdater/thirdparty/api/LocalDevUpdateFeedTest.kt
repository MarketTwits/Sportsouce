package com.markettwits.selfupdater.thirdparty.api

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LocalDevUpdateFeedTest {
    @Test
    fun loopbackFeedAcceptsMatchingTargetsAndRejectsCrossChannelMetadata() = runBlocking<Unit> {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val digest = "a".repeat(64)
        server.createContext("/android.json") { exchange ->
            val json = """{"environment":"dev","target":"android","version":"2.1.0.18","sizeBytes":100,"sha256":"$digest"}"""
            val bytes = json.toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.createContext("/macos-arm64.json") { exchange ->
            val json = """{"environment":"prod","target":"macos-arm64","version":"2.1.0.18","sizeBytes":100,"sha256":"$digest"}"""
            val bytes = json.toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val feed = LocalDevUpdateFeed(server.address.port)
            val update = assertNotNull(feed.getLastUpdate())
            val metadata = assertNotNull(update.androidDownloadMetadata(feed::packageUrl))
            assertEquals(18L, metadata.version.buildNumber)
            assertEquals("Sportsauce-2.1.0-18.apk", metadata.fileName)
            assertNull(update.androidDownloadMetadata())
            assertNull(feed.getLatestDesktopUpdate(DesktopPlatform.Windows, DesktopArchitecture.X64))
            assertFailsWith<IllegalArgumentException> {
                feed.getLatestDesktopUpdate(DesktopPlatform.MacOS, DesktopArchitecture.Arm64)
            }
        } finally {
            server.stop(0)
        }
    }
}
