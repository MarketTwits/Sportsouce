import com.markettwits.sportsouce.extensions.appVersion
import com.markettwits.sportsouce.extensions.sportsauceDevUpdatePort
import com.markettwits.sportsouce.extensions.sportsauceConfig
import java.net.URI

plugins {
    id("android.application.convention")
    id("org.jetbrains.kotlin.plugin.compose")
}

val devSigning = android.signingConfigs.findByName("dev")
val localDevSigning = devSigning ?: android.signingConfigs.getByName("debug")
val devConfig = sportsauceConfig("dev")
val devWebsiteHost = URI(devConfig.getProperty("com.sportsauce.website")).host.lowercase()
val prodWebsiteHost = URI(sportsauceConfig("prod").getProperty("com.sportsauce.website")).host.lowercase()

android {
    buildFeatures.buildConfig = true
    flavorDimensions += listOf("environment", "distribution")

    productFlavors {
        create("dev") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            manifestPlaceholders["sportsauceDevUpdatePort"] = devConfig.sportsauceDevUpdatePort.toString()
            signingConfig = localDevSigning
            manifestPlaceholders["sportsauceWebsiteHost"] = devWebsiteHost
        }
        create("prod") {
            dimension = "environment"
            signingConfig = signingConfigs.findByName("release")
            manifestPlaceholders["sportsauceWebsiteHost"] = prodWebsiteHost
        }
        create("googlePlay") { dimension = "distribution" }
        create("github") { dimension = "distribution" }
    }

    productFlavors.filter { it.dimension == "environment" }.forEach { flavor ->
        val version = project.appVersion(flavor.name)
        flavor.versionName = version.displayName
        flavor.versionCode = version.code
    }
}

androidComponents {
    // Universal GitHub APKs ship every ABI. Extract only the device's libraries at install time.
    // Play delivers ABI splits and keeps its default page-aligned packaging.
    onVariants(selector().withBuildType("release").withFlavor("distribution" to "github")) {
        it.packaging.jniLibs.useLegacyPackaging.set(true)
    }
    beforeVariants(selector().withFlavor("environment" to "dev").withFlavor("distribution" to "googlePlay")) {
        it.enable = it.buildType == "release" && devSigning != null
    }
    onVariants(selector().withFlavor("environment" to "dev")) {
        it.signingConfig?.from(localDevSigning)
    }
}

dependencies {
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
