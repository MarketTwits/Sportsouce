plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }


    android {
        namespace = "com.markettwits.edit_profile"
    }

    applyDefaultHierarchyTemplate()
    sourceSets {
        findByName("iosMain")?.dependencies { implementation(projects.components.core.intent.api) }
        commonMain.dependencies {
            implementation(projects.components.core.time)
            implementation(projects.components.profile.cloud)
            implementation(projects.components.auth.authService)
            implementation(projects.components.core.ui)
            implementation(projects.components.core.errors)
            implementation(projects.components.core.koin)
            implementation(projects.components.teamsCity)
            implementation(projects.components.starts.startsRecent)
            implementation(libs.koin.core)
            implementation(libs.krop.ui)
            implementation(libs.bundles.decompose.compose)
            implementation(libs.bundles.mviKotlin)
        }
        androidMain.dependencies {
            implementation(libs.compose.activity)
        }
    }
}
