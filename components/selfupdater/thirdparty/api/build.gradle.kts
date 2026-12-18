plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {
    js { browser { testTask { useKarma { useChromeHeadless() } } } }

    android {
        namespace = "com.markettwits.selfupdater.thirdparty.api"
        androidResources { enable = true }
        withHostTestBuilder {}.configure { isIncludeAndroidResources = true }
        withDeviceTestBuilder {}.configure { instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(projects.components.selfupdater.googleplay)
            implementation(projects.components.core.activityholder)
            implementation(libs.androidx.core)
        }
        commonMain.dependencies {
            implementation(projects.components.selfupdater.api)
            implementation(projects.components.selfupdater.ver)
            implementation(projects.components.core.cloud)
            implementation(projects.components.core.buildConfig)
            implementation(libs.kotlinx.serialization.json)
            implementation(projects.components.inappnotification.api)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit4)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.test.ext.junit)
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.core)
        }
        jsMain.dependencies {
            implementation(project.dependencies.enforcedPlatform(libs.jetbrains.kotlinWrappers.kotlinWrappersBom))
            implementation(libs.kotlin.browser)
        }
    }
}
