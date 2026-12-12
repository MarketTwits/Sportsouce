plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {

    android {
        namespace = "com.markettwits.auth_flow"
        withHostTest {}
    }

    applyDefaultHierarchyTemplate()
    sourceSets {
        val jvmSharedMain = create("jvmSharedMain") {
            dependsOn(commonMain.get())
        }
        androidMain.get().dependsOn(jvmSharedMain)
        jvmMain.get().dependsOn(jvmSharedMain)
    }

    sourceSets.commonMain.dependencies {
        implementation(projects.components.analytics.crashlytics)
        implementation(projects.components.auth.authService)
        implementation(projects.components.core.ui)
        implementation(projects.components.core.buildConfig)
        implementation(projects.components.core.koin)
        implementation(projects.components.core.errors)
        implementation(libs.koin.core)
        implementation(libs.ktor.http)
        implementation(libs.compose.components.resources)
        implementation(libs.bundles.decompose.compose)
        implementation(libs.bundles.mviKotlin)
        implementation(projects.components.core.time)
    }

    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.serialization.json)
        implementation(libs.kotlinx.coroutines.test)
    }

    sourceSets.jsMain.dependencies {
        npm("@vkid/sdk", libs.versions.vkidWeb.get())
    }

    sourceSets.androidMain.dependencies {
        implementation(projects.components.core.activityholder)
        implementation(libs.compose.activity)
        implementation(libs.androidx.browser)
        implementation(libs.vkid)
        implementation(libs.androidx.credentials)
        implementation(libs.androidx.credentials.play.services.auth)
    }
}
