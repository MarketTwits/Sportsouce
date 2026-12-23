import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.BuildConfigField
import com.markettwits.sportsouce.extensions.androidPerformanceEnabled
import com.markettwits.sportsouce.extensions.propertyDecodedString
import com.markettwits.sportsouce.extensions.sportsauceConfig
import com.markettwits.sportsouce.sources.ApkConfig
import ru.ok.tracer.mapping_plugin.TracerConfig
import java.util.Properties

plugins {
    id("com.android.application")
    id("ru.ok.tracer")
}

val prodConfig = project.sportsauceConfig("prod")
val devConfig = project.sportsauceConfig("dev")
private val prodTracer = prodConfig.tracerTokens("secrets.properties")
private val devTracer = devConfig.tracerTokens("secrets.dev.properties")
private val performanceTypes = if (project.androidPerformanceEnabled) {
    listOf("profile", "benchmark")
} else {
    emptyList()
}
private val releaseTracer = mapOf(
    "prodGithubRelease" to prodTracer,
    "prodGooglePlayRelease" to prodTracer,
    "devGithubRelease" to devTracer,
    "devGooglePlayRelease" to devTracer,
)

configure<ApplicationExtension> {
    commonAndroid(project)
    namespace = ApkConfig.APPLICATION_ID
    configureSigning("release", prodConfig, "secrets.properties")
    configureSigning("dev", devConfig, "secrets.dev.properties")
    configureBuildTypes()
    for (type in performanceTypes) {
        buildTypes.create(type) {
            initWith(buildTypes.getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".perf"
            isProfileable = true
            // Collect readable rules, then benchmark the minified app.
            isMinifyEnabled = type == "benchmark"
            isShrinkResources = type == "benchmark"
        }
    }
}

tracer {
    create("defaultConfig") {
        appToken = "0".repeat(43)
        uploadMapping = false
        uploadNativeSymbols = false
    }
    // A Tracer disable flag on defaultConfig would disable every variant, including Release.
    create("debug") { isDisabled = true }
    for (type in performanceTypes) {
        create("devGithub${type.replaceFirstChar { it.uppercase() }}") { isDisabled = true }
    }
    releaseTracer.forEach { (variant, tokens) -> create(variant) { applyTokens(tokens) } }
}

configure<ApplicationAndroidComponentsExtension> {
    for (type in performanceTypes) {
        beforeVariants(selector().withBuildType(type)) { variant ->
            variant.enable = variant.flavorName == "devGithub"
        }
    }
    onVariants { variant ->
        requireNotNull(variant.buildConfigFields).put(
            "TRACER_ENABLED",
            BuildConfigField("boolean", (releaseTracer[variant.name] != null).toString(), null),
        )
        variant.outputs.forEach { output ->
            output.outputFileName.set(output.versionName.zip(output.versionCode) { name, code ->
                "Sportsauce-$name-$code.apk"
            })
        }
    }
}

private fun ApplicationExtension.configureSigning(
    name: String,
    config: Properties,
    configFile: String,
) {
    val signingKeys = listOf("storePassword64", "keyAlias64", "keyPassword64")
    val missing = signingKeys.filter { config.getProperty(it).isNullOrBlank() }
    val path = config.getProperty("storeFile")?.takeIf { it.isNotBlank() }
    if (path == null) {
        require(missing.size == signingKeys.size) { "Set storeFile in $configFile to use the configured signing credentials" }
        return
    }
    val keystore = rootProject.file(path)
    require(keystore.isFile) { "storeFile in $configFile must point to an existing keystore" }
    require(missing.isEmpty()) { "Fill in ${missing.joinToString()} in $configFile to use storeFile" }

    signingConfigs.create(name) {
        storeFile = keystore
        storePassword = config.propertyDecodedString("storePassword64")
        keyAlias = config.propertyDecodedString("keyAlias64")
        keyPassword = config.propertyDecodedString("keyPassword64")
    }
}

private data class TracerTokens(val application: String, val plugin: String)

private fun Properties.tracerTokens(configFile: String): TracerTokens? {
    val application = getProperty("tracer.application.token")?.trim()?.takeIf { it.isNotEmpty() }
    val plugin = getProperty("tracer.plugin.token")?.trim()?.takeIf { it.isNotEmpty() }
    if (application == null && plugin == null) return null
    require(application != null && plugin != null) { "Set both Tracer tokens in $configFile" }
    return TracerTokens(application, plugin)
}

private fun TracerConfig.applyTokens(tokens: TracerTokens?) {
    isDisabled = tokens == null
    // Tracer 1.6.1 resolves the token for a disabled variant during Gradle configuration.
    appToken = tokens?.application ?: "0".repeat(43)
    pluginToken = tokens?.plugin
    uploadMapping = tokens != null
    uploadNativeSymbols = false
}

private fun ApplicationExtension.configureBuildTypes() {
    androidResources {
        localeFilters.addAll(listOf("en", "ru"))
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
