plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {

    android {
        namespace = "com.markettwits.sportsouce.news"
    }

    sourceSets {
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.haze.glass)
        }

        commonMain.dependencies {
            api(projects.components.news.newsCommon)
            implementation(projects.components.core.ui)
            implementation(projects.components.core.errors)
            implementation(projects.components.core.time)
            implementation(projects.components.core.koin)
            implementation(projects.components.core.decompose)
            implementation(projects.components.core.paging)
            implementation(libs.koin.core)
            implementation(libs.bundles.mviKotlin)
        }
    }
}
