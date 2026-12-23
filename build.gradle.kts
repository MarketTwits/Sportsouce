plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.kmp.compose) apply false
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.kotlin.kmp) apply false
}

tasks.withType<Wrapper>().configureEach {
    distributionType = Wrapper.DistributionType.BIN
    gradleVersion = libs.versions.gradle.get()
}

tasks.register("updateBaselineProfile") {
    group = "verification"
    description = "Collect and validate the Android Baseline Profile on one connected Android 13+ device."
    dependsOn(":instances:benchmark:replaceBaselineProfile")
}
