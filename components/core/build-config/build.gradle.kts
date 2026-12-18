import com.markettwits.sportsouce.extensions.appVersion
import com.markettwits.sportsouce.extensions.sportsauceDevUpdatePort
import com.markettwits.sportsouce.extensions.sportsauceConfig
import com.markettwits.sportsouce.extensions.sportsauceEnvironmentName

private val androidNamespace = "com.markettwits.buildkonfig"

plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.build.konfig)
}

kotlin {
    android {
        namespace = androidNamespace
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koin.core)
            implementation(libs.ktor.http)
        }
        commonTest.dependencies { implementation(libs.kotlin.test) }
        androidMain.dependencies {
            implementation(projects.components.core.activityholder)
        }
    }
}

buildConfig {
    className("BuildKonfig")

    packageName(androidNamespace)

    useKotlinOutput { internalVisibility = false }

    val environment = project.sportsauceEnvironmentName
    val version = project.appVersion(environment)
    val webDeploymentSequence = if (environment == "dev") 0L else {
        providers.environmentVariable("SPORTSAUCE_WEB_DEPLOYMENT_SEQUENCE").orElse("0").get().toLong()
    }

    generateAtSync = false
    buildConfigField("APP_VERSION", version.displayName)
    buildConfigField("APP_VERSION_NUMBER", version.code)
    buildConfigField("WEB_DEPLOYMENT_SEQUENCE", webDeploymentSequence)
    buildConfigField("ENVIRONMENT", environment)
    val devConfig = project.sportsauceConfig("dev")
    val prodConfig = project.sportsauceConfig("prod")
    buildConfigField("DEV_UPDATE_PORT", if (environment == "dev") devConfig.sportsauceDevUpdatePort else 0)
    for (name in listOf("prod", "dev")) {
        val prefix = name.uppercase()
        val config = if (name == "dev") devConfig else prodConfig
        buildConfigField("${prefix}_API_URL", config.getProperty("com.sportsauce.api.path"))
        buildConfigField("${prefix}_WEBSITE_URL", config.getProperty("com.sportsauce.website"))
        buildConfigField("${prefix}_GUEST_PROFILE_URL", config.getProperty("com.sportsauce.guest.profile"))
    }
}
