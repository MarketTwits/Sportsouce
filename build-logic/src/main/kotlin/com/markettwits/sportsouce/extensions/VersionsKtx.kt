package com.markettwits.sportsouce.extensions

import org.gradle.api.Project

data class AppVersion(val name: String, val code: Int, val displayName: String)

private val versionNamePattern = Regex("""(0|[1-9][0-9]*)(\.(0|[1-9][0-9]*)){2}""")

fun Project.appVersion(environment: String): AppVersion {
    val versions = libs.versions
    val name = versions.versionName.get()
    require(versionNamePattern.matches(name)) { "versionName must be a major.minor.patch string" }
    val rawCode = when (environment) {
        "prod" -> versions.versionCode.get()
        "dev" -> versions.devVersionCode.get()
        else -> error("Unknown app environment: $environment")
    }
    val code = rawCode.toIntOrNull()
    require(code != null && code in 1..65535 && rawCode == code.toString()) {
        "Invalid $environment build number. Expected an integer from 1 to 65535."
    }
    return AppVersion(name, code, if (environment == "dev") "$name-dev" else name)
}
