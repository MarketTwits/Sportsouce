plugins {
    alias(libs.plugins.kotlin.kmp.convention)
}

kotlin {
    android {
        namespace = "com.markettwits.selfupdater.googleplay"
        withHostTestBuilder {}.configure { isIncludeAndroidResources = true }
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(libs.junit4)
        implementation(libs.robolectric)
        implementation(libs.androidx.test.core)
    }
}



dependencies {
    kotlin{
        sourceSets{
            androidMain.dependencies {
                implementation(projects.components.selfupdater.api)
                implementation(projects.components.inappnotification.api)
                implementation(projects.components.core.buildConfig)
                implementation(projects.components.core.activityholder)
                implementation(libs.play.app.update)
                implementation(libs.kotlinx.coroutines.play.services)
            }
        }
    }
}
