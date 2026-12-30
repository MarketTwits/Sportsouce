plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
}

// Architecture tests protect every production source set, including platform entry points.
// Track these inputs so a change in another module cannot leave this test incorrectly up to date.
tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach {
    systemProperty("sportsauce.repositoryRoot", rootProject.projectDir.absolutePath)
    inputs.file(rootProject.file("settings.gradle.kts"))
        .withPropertyName("architectureSettings")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(rootProject.fileTree(rootProject.projectDir) {
        include("components/**/src/**/*.kt", "instances/**/src/**/*.kt")
        include("**/*.gradle.kts", "**/*.gradle", "**/*.toml")
        exclude("**/build/**", "**/.gradle/**", "**/node_modules/**", "tmp/**", ".git/**", ".kotlin/**", ".idea/**")
    }).withPropertyName("architectureSources").withPathSensitivity(PathSensitivity.RELATIVE)
}

kotlin {

    android {
        namespace = "org.markettwits.core.core.ui"
    }

    applyDefaultHierarchyTemplate()

    sourceSets {

        all {
            languageSettings {
                optIn("org.jetbrains.compose.resources.ExperimentalResourceApi")
            }
        }

        androidMain.dependencies {
            api(libs.ktor.client.okhttp)
            implementation(libs.compose.activity)
        }

        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.material3)
            api(libs.compose.ui.tooling.preview)
            api(libs.compose.ui)
            api(libs.haze)
            api(libs.haze.blur)
            implementation(libs.haze.glass)
            api(libs.coil.compose)
            api(libs.coil.network)
            api(libs.coil.mp)
            api(libs.richeditor)
            api(libs.composeMaterial3Adaptive)
            implementation(libs.bundles.decompose.compose)
            implementation(libs.compose.components.resources)
            implementation(libs.kotlinx.serialization.json)
            implementation(projects.components.core.time)
        }
        
        val fileMain = create("fileMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(projects.components.core.cache)
                implementation(libs.atomicfu)
            }
        }
        findByName("iosMain")?.apply {
            dependsOn(fileMain)
            dependencies { implementation(libs.ktor.client.darwin) }
        }
        val jvmSharedMain = create("jvmSharedMain") {
            dependsOn(fileMain)
        }
        androidMain.get().dependsOn(jvmSharedMain)
        jvmMain.get().dependsOn(jvmSharedMain)

        jvmMain.dependencies {
            api(libs.compose.animation)
            api(libs.ktor.client.okhttp)
        }

        jsMain.dependencies {
            api(libs.ktor.client.js)
        }
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
    }

}
