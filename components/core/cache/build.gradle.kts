plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {

    android {
        namespace = "com.markettwits.cache"
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(libs.kstore)
            api(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.core)
            implementation(projects.components.core.koin)
            implementation(libs.koin.core)
        }
        val fileMain = create("fileMain") {
            dependsOn(commonMain.get())
            dependencies {
                api(libs.kstore.file)
                // KStore's stream codec calls JSON internals. Keep both artifacts on the same ABI.
                implementation(libs.kotlinx.serialization.io)
            }
        }
        findByName("iosMain")?.dependsOn(fileMain)
        findByName("iosTest")?.dependencies { implementation(libs.kotlin.test) }
        val jvmSharedMain = create("jvmSharedMain") {
            dependsOn(fileMain)
        }
        androidMain.get().dependsOn(jvmSharedMain)
        jvmMain.get().dependsOn(jvmSharedMain)
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        jsMain.dependencies {
            api(libs.kstore.storage)
            implementation(projects.components.core.buildConfig)
        }
    }
}
