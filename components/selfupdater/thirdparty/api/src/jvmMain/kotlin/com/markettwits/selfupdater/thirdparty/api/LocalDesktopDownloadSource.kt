package com.markettwits.selfupdater.thirdparty.api

import java.io.FilterInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI

internal class LocalDesktopDownloadSource(private val assetUrl: String) : DesktopDownloadSource {
    override fun open(): InputStream {
        val url = URI(assetUrl)
        require(url.scheme == "http" && url.host == "127.0.0.1" && url.port in 1024..65535)
        val connection = url.toURL().openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 5_000
        connection.readTimeout = 15_000
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "Local Dev package is unavailable" }
            return object : FilterInputStream(connection.inputStream) {
                override fun close() {
                    try {
                        super.close()
                    } finally {
                        connection.disconnect()
                    }
                }
            }
        } catch (failure: Exception) {
            connection.disconnect()
            throw failure
        }
    }
}
