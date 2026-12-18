import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.DependencyCompatibilityExtension

plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.kmp.compose) apply false
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.kotlin.kmp) apply false
}

// Coil 3.6.3 supports Compose 1.13 while declaring an older Skiko dependency.
// Keep the exception scoped to the tested pair so dependency upgrades restore the check for Coil.
if (libs.versions.coil.get() == "3.6.3" && libs.versions.compose.asProvider().get() == "1.13.0") {
    allprojects {
        pluginManager.withPlugin("org.jetbrains.compose") {
            extensions.configure<ComposeExtension> {
                extensions.configure<DependencyCompatibilityExtension> {
                    exclude("io.coil-kt.coil3")
                }
            }
        }
    }
}

tasks.withType<Wrapper>().configureEach {
    distributionType = Wrapper.DistributionType.BIN
    gradleVersion = libs.versions.gradle.get()
}
