plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {

    android {
        namespace = "com.markettwits.cache"
    }

    sourceSets{
        commonMain.dependencies {
            api(libs.kstore)
            api(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.core)
            implementation(projects.components.core.koin)
            implementation(libs.koin.core)
        }
        jvmMain.dependencies {
            api(libs.kstore.file)
        }
        androidMain.dependencies {
            api(libs.kstore.file)
        }
        jsMain.dependencies {
            api(libs.kstore.storage)
            implementation(projects.components.core.buildConfig)
        }
    }
}
