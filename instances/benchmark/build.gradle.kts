import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

plugins {
    id("com.android.test")
}

android {
    namespace = "com.markettwits.benchmark"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    targetProjectPath = ":instances:app-android"
    experimentalProperties["android.experimental.self-instrumenting"] = true
    defaultConfig {
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        missingDimensionStrategy("environment", "dev")
        missingDimensionStrategy("distribution", "github")
    }
    for (type in listOf("profile", "benchmark")) {
        buildTypes.create(type) {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
}

androidComponents {
    beforeVariants { it.enable = it.buildType == "profile" || it.buildType == "benchmark" }
}

dependencies {
    add("profileImplementation", libs.androidx.benchmark.macro)
    // Keep the working Perfetto query engine for frame timing on Pixel 8.
    add("benchmarkImplementation", libs.androidx.benchmark.timing)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.ext.junit)
}

val generatedProfiles = layout.buildDirectory.dir("outputs/connected_android_test_additional_output/profile")
    .map { it.asFileTree.matching { include("**/*-baseline-prof.txt") } }

val prepareProfile = tasks.register<Delete>("prepareProfile") {
    // Never import a previous run if instrumentation was skipped or produced no output.
    delete(generatedProfiles)
    val adb = androidComponents.sdkComponents.adb
    val device = providers.exec {
        commandLine(adb.get().asFile, "shell", "getprop", "ro.build.version.sdk")
        isIgnoreExitValue = true
    }
    doFirst {
        val api = device.standardOutput.asText.get().trim().toIntOrNull()
        checkNotNull(api) {
            "Connect one unlocked Android device or select one with ANDROID_SERIAL. " +
                device.standardError.asText.get().trim()
        }
        check(api >= 33) { "Profile generation requires Android 13 or later (found API $api)." }
    }
}

tasks.matching { it.name == "connectedProfileAndroidTest" }.configureEach {
    dependsOn(prepareProfile)
    outputs.upToDateWhen { false }
}

tasks.register("replaceBaselineProfile") {
    dependsOn(prepareProfile, "connectedProfileAndroidTest")
    val destination = rootProject.layout.projectDirectory.file("instances/app-android/src/main/baseline-prof.txt").asFile
    val candidates = generatedProfiles
    doLast {
        val profile = candidates.get().files.singleOrNull()
            ?: error("Expected one fresh Baseline Profile. Check the connected test results and ANDROID_SERIAL.")
        val rules = profile.readLines().filter(String::isNotBlank).toSet()
        val type = """\[*(?:[ZBCSIFJD]|L[^;\s()]+;)"""
        val rule = Regex("""H?S?P?Lcom/markettwits/[^;\s]+;(?:->[^\s(]+\((?:$type)*\)(?:V|$type))?""")
        check(rules.all(rule::matches)) { "Invalid or foreign Baseline Profile rule in $profile" }
        for (area in listOf("app/MainActivity;", "review/", "starts/")) {
            check(rules.any { "Lcom/markettwits/sportsouce/$area" in it.substringBefore("->") && "->" in it }) {
                "Missing methods for $area in $profile. Check the Dev feed and navigation."
            }
        }

        val previous = if (destination.exists()) destination.readLines().toSet() else emptySet()
        if (previous != rules) {
            val temp = File.createTempFile(".baseline-", ".tmp", destination.parentFile).toPath()
            try {
                Files.writeString(temp, rules.joinToString("\n", postfix = "\n"))
                Files.move(temp, destination.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(temp)
            }
        }
        logger.lifecycle("Baseline Profile: ${rules.size} rules (+${(rules - previous).size}, -${(previous - rules).size})")
    }
}
