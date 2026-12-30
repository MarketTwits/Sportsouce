import com.markettwits.sportsouce.extensions.appVersion
import com.markettwits.sportsouce.extensions.sportsauceConfig
import com.markettwits.sportsouce.extensions.sportsauceEnvironmentName
import java.net.URI

plugins {
    alias(libs.plugins.kotlin.kmp.convention) apply false
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val version = project.appVersion(project.sportsauceEnvironmentName)
if (providers.environmentVariable("XCODE_VERSION_ACTUAL").isPresent) {
    require(providers.environmentVariable("MARKETING_VERSION").orNull == version.name &&
        providers.environmentVariable("CURRENT_PROJECT_VERSION").orNull == version.code.toString()) {
        "Update iOS xcconfig version numbers to match gradle/libs.versions.toml"
    }
    // Validate the same decoded Properties used by BuildKonfig. Xcode sets ACTION=install
    // for archives, including those started directly from Organizer's project scheme.
    val environment = project.sportsauceEnvironmentName
    require(providers.environmentVariable("SPORTSAUCE_ENV").orNull == environment) {
        "Gradle and Xcode disagree on the SportSauce environment"
    }
    val config = project.sportsauceConfig(environment)
    val api = URI(config.getProperty("com.sportsauce.api.path"))
    val site = URI(config.getProperty("com.sportsauce.website"))
    val guest = URI(config.getProperty("com.sportsauce.guest.profile"))
    require(listOf(api, site, guest).all { it.scheme == "https" }) {
        "SportSauce for iOS requires HTTPS for all endpoints"
    }
    val production = environment == "prod"
    val expectedApi = if (production) "api.sportsauce.ru" else "api-dev.sportsauce.ru"
    val expectedSite = if (production) "sportsauce.ru" else "dev.sportsauce.ru"
    val knownHosts = setOf("api.sportsauce.ru", "api-dev.sportsauce.ru", "sportsauce.ru", "dev.sportsauce.ru")
    require((api.host.lowercase() !in knownHosts || api.host.equals(expectedApi, true)) &&
        (site.host.lowercase() !in knownHosts || site.host.equals(expectedSite, true))) {
        "Check Dev and Prod API and website settings for the selected scheme"
    }
    if (providers.environmentVariable("ACTION").orNull == "install") {
        fun URI.isOrigin(hostname: String) = host.equals(hostname, true) && port in setOf(-1, 443) &&
            rawPath in setOf("", "/") && rawQuery == null && rawFragment == null
        require(api.isOrigin(expectedApi) && site.isOrigin(expectedSite) &&
            !guest.host.endsWith(".invalid", ignoreCase = true) && guest.host != "127.0.0.1" &&
            !guest.host.equals("localhost", true) && guest.host != "[::1]") {
            "Archive requires the official endpoints and a non-fixture guest profile"
        }
    }
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "SportSauceShared"
            binaryOption("bundleId", "com.markettwits.sportsouce.shared")
            isStatic = true
            export(projects.components.core.intent.api)
        }
    }

    sourceSets {
        iosMain.dependencies {
            implementation(projects.components.core.buildConfig)
            implementation(projects.components.core.cache)
            implementation(projects.components.core.theme)
            implementation(projects.components.core.ui)
            api(projects.components.core.intent.api)
            implementation(projects.components.core.log)
            implementation(projects.components.deeplink.api)
            implementation(projects.components.deeplink.impl)
            implementation(projects.components.root)
            implementation(projects.components.core.koin)
            implementation(libs.koin.core)
            implementation(libs.bundles.decompose.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
        }
        iosTest.dependencies { implementation(libs.kotlin.test) }
    }
}
