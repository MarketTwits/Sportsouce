package com.markettwits.sportsouce.extensions

import org.gradle.api.Project
import java.net.URI
import java.util.Properties

fun Project.sportsauceConfig(environment: String): Properties {
    val directory = rootProject.layout.projectDirectory
    val localFile = if (environment == "dev") "secrets.dev.properties" else "secrets.properties"
    val contents = requireNotNull(providers.fileContents(directory.file(localFile)).asBytes.orNull) {
        "Create $localFile in the project root with com.sportsauce.api.path, com.sportsauce.website, and com.sportsauce.guest.profile."
    }
    return Properties().apply { contents.inputStream().use(::load) }.also { config ->
        val keys = listOf("com.sportsauce.api.path", "com.sportsauce.website", "com.sportsauce.guest.profile")
        val missing = keys.filter { config.getProperty(it).isNullOrBlank() }
        require(missing.isEmpty()) { "Fill in ${missing.joinToString()} in $localFile." }
        for (key in keys) {
            val url = runCatching { URI(config.getProperty(key)) }.getOrNull()
            require(url?.host != null && url.scheme in setOf("http", "https") && url.userInfo == null) {
                "$key in $localFile must be an absolute HTTP(S) URL"
            }
            if (key == "com.sportsauce.website") {
                require(url.scheme == "https" && url.path in setOf("", "/") && url.query == null && url.fragment == null) {
                    "$key in $localFile must be an HTTPS origin"
                }
            }
        }
    }
}

val Project.androidPerformanceEnabled: Boolean
    get() = findProject(":instances:benchmark") != null

val Project.sportsauceEnvironmentName: String
    get() = if (androidPerformanceEnabled) "dev" else providers.gradleProperty("sportsauce.env").orElse("prod").get()

val Properties.sportsauceDevUpdatePort: Int
    get() = getProperty("updates.localPort")?.takeIf { it.isNotBlank() }?.let { value ->
        requireNotNull(value.toIntOrNull()?.takeIf { it in 1024..65535 }) {
            "updates.localPort in secrets.dev.properties must be between 1024 and 65535"
        }
    } ?: 0
