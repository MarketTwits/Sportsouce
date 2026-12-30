import com.markettwits.sportsouce.extensions.SPORTSAUCE_DEV_VERSION_SUFFIX
import com.markettwits.sportsouce.extensions.sportsauceDevUpdatePort
import com.markettwits.sportsouce.extensions.sportsauceConfig
import com.android.build.api.dsl.ApplicationProductFlavor
import java.net.URI
import java.util.Properties

plugins {
    id("android.application.convention")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localDevSigning = android.signingConfigs.findByName("dev") ?: android.signingConfigs.getByName("debug")
val devConfig = sportsauceConfig("dev")
val prodConfig = sportsauceConfig("prod")
val devWebsiteHost = URI(devConfig.getProperty("com.sportsauce.website")).host.lowercase()
val prodWebsiteHost = URI(prodConfig.getProperty("com.sportsauce.website")).host.lowercase()

fun ApplicationProductFlavor.configureVkId(config: Properties) {
    val prefix = "SPORTSAUCE_${name.uppercase()}_VK_ID"
    val envId = providers.environmentVariable("${prefix}_CLIENT_ID").orNull
    val envSecret = providers.environmentVariable("${prefix}_CLIENT_SECRET").orNull
    val useEnv = envId != null || envSecret != null
    val clientId = (if (useEnv) envId else config.getProperty("vkid.client.id")).orEmpty().trim()
    val secret = (if (useEnv) envSecret else config.getProperty("vkid.client.secret")).orEmpty().trim()
    require(clientId.isEmpty() == secret.isEmpty()) {
        "Set both vkid.client.id and vkid.client.secret for $name, or leave both empty"
    }
    val enabled = clientId.isNotEmpty()
    require(!enabled || clientId.toIntOrNull()?.let { it > 0 && it.toString() == clientId } == true) {
        "Invalid vkid.client.id for $name"
    }
    manifestPlaceholders["VKIDClientID"] = clientId
    manifestPlaceholders["VKIDClientSecret"] = secret
    manifestPlaceholders["VKIDRedirectScheme"] = if (enabled) "vk$clientId" else "vk-disabled"
    manifestPlaceholders["VKIDRedirectHost"] = "vk.ru"
    manifestPlaceholders["sportsauceVkSdkEnabled"] = enabled.toString()
    buildConfigField("boolean", "VK_ID_SDK_ENABLED", enabled.toString())
}

android {
    buildFeatures.buildConfig = true
    flavorDimensions += listOf("environment", "distribution")

    productFlavors {
        create("dev") {
            dimension = "environment"
            configureVkId(devConfig)
            applicationIdSuffix = ".dev"
            versionNameSuffix = SPORTSAUCE_DEV_VERSION_SUFFIX
            manifestPlaceholders["sportsauceDevUpdatePort"] = devConfig.sportsauceDevUpdatePort.toString()
            signingConfig = localDevSigning
            manifestPlaceholders["sportsauceWebsiteHost"] = devWebsiteHost
            manifestPlaceholders["sportsauceShopHost"] = "shop.$devWebsiteHost"
            manifestPlaceholders["sportsauceAppLabel"] = "SportSauce Dev"
        }
        create("prod") {
            dimension = "environment"
            configureVkId(prodConfig)
            signingConfig = signingConfigs.findByName("release")
            manifestPlaceholders["sportsauceWebsiteHost"] = prodWebsiteHost
            manifestPlaceholders["sportsauceShopHost"] = "shop.$prodWebsiteHost"
            manifestPlaceholders["sportsauceAppLabel"] = "@string/app_name"
        }
        create("googlePlay") { dimension = "distribution" }
        create("github") { dimension = "distribution" }
    }
}

androidComponents {
    beforeVariants(selector().withFlavor("environment" to "dev").withFlavor("distribution" to "googlePlay")) {
        it.enable = false
    }
    onVariants(selector().withFlavor("environment" to "dev")) {
        it.signingConfig?.from(localDevSigning)
    }
}

dependencies {
    implementation(projects.components.auth.authFlow)
    implementation(projects.components.core.theme)
    implementation(projects.components.core.ui)
    implementation(projects.components.root)
    implementation(projects.components.core.cache)
    implementation(projects.components.analytics.crashlytics)
    implementation(projects.components.core.activityholder)
    implementation(projects.components.core.log)
    implementation(projects.components.deeplink.api)
    implementation(projects.components.deeplink.impl)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.compose.activity)
    implementation(libs.bundles.decompose.compose)
    implementation(libs.tracer.crash.report)
    implementation(libs.koin.android)
    implementation(projects.components.core.koin)
    implementation(projects.components.core.buildConfig)
    implementation(projects.components.selfupdater.thirdparty.api)
    add("githubImplementation", projects.components.selfupdater.api)
    add("githubImplementation", projects.components.inappnotification.api)
}
