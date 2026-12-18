package com.markettwits.selfupdater.thirdparty.api

import com.markettwits.core_cloud.provider.defaultHttpClientEngine
import com.markettwits.selfupdater.api.SelfUpdaterSourceApi
import com.markettwits.selfupdater.models.ReleaseVersion
import com.markettwits.selfupdater.models.SelfUpdateResult
import com.markettwits.selfupdater.models.UpdateTarget
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.readBuffer
import kotlinx.io.readByteArray
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal class DevUpdatesDisabled(private val target: UpdateTarget) : SelfUpdaterSourceApi {
    override fun updateTarget() = target
    override suspend fun checkUpdate(manual: Boolean) = SelfUpdateResult.Unsupported
    override fun getInstallSourceName() = "Dev"
    override fun isSelfUpdateCanManualCheck() = false
}

internal class LocalDevUpdateFeed(port: Int) : SelfUpdateParserApi, DesktopReleaseParserApi {
    private val baseUrl = "http://127.0.0.1:$port"

    override fun getName(): String = "Dev"

    override suspend fun getLastUpdate(): SelfUpdate? = fetch("android", "apk")

    override suspend fun getLatestDesktopUpdate(
        platform: DesktopPlatform,
        architecture: DesktopArchitecture,
    ): SelfUpdate? {
        val extension = when (platform) {
            DesktopPlatform.MacOS -> "dmg"
            DesktopPlatform.Windows -> "exe"
        }
        return fetch("${platform.name.lowercase()}-${architecture.name.lowercase()}", extension)
    }

    fun packageUrl(fileName: String): String = "$baseUrl/$fileName"

    private suspend fun fetch(target: String, extension: String): SelfUpdate? {
        val bytes = readManifest(target) ?: return null
        require(bytes.size <= 65_536) { "Dev update metadata exceeds the size limit" }
        val manifest = Json.decodeFromString<DevManifest>(bytes.decodeToString())
        val version = requireNotNull(ReleaseVersion.fromTag(manifest.version))
        require(manifest.environment == "dev" && manifest.target == target)
        require(manifest.sizeBytes > 0 && manifest.sha256.length == 64 && manifest.sha256.all { it in '0'..'9' || it in 'a'..'f' })

        val name = "Sportsauce-${version.versionName}-${version.buildNumber}.$extension"
        return SelfUpdate(manifest.version, packageUrl(name), name, manifest.description, manifest.sizeBytes, manifest.sha256)
    }

    private suspend fun readManifest(target: String): ByteArray? = HttpClient(defaultHttpClientEngine()) {
        followRedirects = false
        install(HttpTimeout) { requestTimeoutMillis = 5_000 }
    }.use { client ->
        val response = client.get("$baseUrl/$target.json")
        val channel = response.bodyAsChannel()
        try {
            if (response.status == HttpStatusCode.NotFound) return@use null
            check(response.status == HttpStatusCode.OK) { "Dev update metadata is unavailable" }
            channel.readBuffer(65_537L).readByteArray()
        } finally {
            channel.cancel(null)
        }
    }

    @Serializable
    private data class DevManifest(
        val environment: String,
        val target: String,
        val version: String,
        val sizeBytes: Long,
        val sha256: String,
        val description: String = "",
    )
}
