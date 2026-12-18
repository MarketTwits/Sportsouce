plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)

}

kotlin {
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
        implementation(projects.components.core.cloud)
        implementation(libs.ktor.client.mock)
    }


    sourceSets.jvmTest.dependencies {
        implementation(libs.haze.glass)
        runtimeOnly(libs.kotlinx.coroutines.swing)
    }

    android {
        namespace = "com.markettwits.profile"
    }

    sourceSets.commonMain.dependencies {
        implementation(projects.components.analytics.crashlytics)

        implementation(projects.components.core.cache)
        implementation(projects.components.core.buildConfig)
        implementation(projects.components.core.errors)
        implementation(projects.components.core.koin)
        implementation(projects.components.core.time)
        implementation(libs.kotlinx.datetime)
        implementation(projects.components.core.ui)
            implementation(projects.components.notification.api)
            implementation(projects.components.notification.impl)
        implementation(projects.components.deeplink.api)

        implementation(projects.components.core.intent.api)
        implementation(projects.components.core.intent.composable)
        implementation(projects.components.core.intent.impl)

        implementation(projects.components.auth.authService)

        implementation(projects.components.profile.editProfile)
        implementation(projects.components.profile.members)
        implementation(projects.components.profile.registrations)
        implementation(projects.components.profile.results)
        implementation(projects.components.profile.cloud)
        
        implementation(projects.components.club.dashboard)
        implementation(projects.components.settings.impl)
        implementation(projects.components.selfupdater.components)
        implementation(projects.components.shop.orders)
        implementation(projects.components.start.start)
        implementation(projects.components.starts.startsCommon)
        implementation(projects.components.starts.startsFavorites)
        implementation(projects.components.starts.startsRecent)

        implementation(libs.bundles.decompose.compose)
        implementation(libs.bundles.mviKotlin)
        implementation(libs.koin.core)
        implementation(libs.kotlinx.serialization.json)
    }
}
