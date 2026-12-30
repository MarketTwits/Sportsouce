plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {

    android {
        namespace = "com.markettwits.auth.auth_service"
    }

    applyDefaultHierarchyTemplate()
    sourceSets {
        val kstoreMain = create("kstoreMain") {
            dependsOn(commonMain.get())
        }
        androidMain.get().dependsOn(kstoreMain)
        jvmMain.get().dependsOn(kstoreMain)
        jsMain.get().dependsOn(kstoreMain)
        commonMain.dependencies {
            api(projects.components.auth.authCloud)
            implementation(projects.components.core.cache)
            implementation(projects.components.core.time)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
        }
    }

    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.ktor.client.mock)
        implementation(libs.kotlinx.coroutines.test)
        implementation(projects.components.core.cloud)
    }
}

// A standalone simulator test process has no application identifier for Security.framework.
if (providers.gradleProperty("sportsauce.ios").orNull == "true") {
    kotlin.iosSimulatorArm64().binaries.getTest("DEBUG").linkerOpts(
        "-sectcreate", "__TEXT", "__entitlements", file("src/iosTest/KeychainTests.entitlements").absolutePath
    )
}
