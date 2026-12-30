import com.markettwits.sportsouce.extensions.appVersion
import com.markettwits.sportsouce.extensions.sportsauceEnvironmentName
import groovy.json.JsonOutput
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpack
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig

plugins {
    alias(libs.plugins.kotlin.kmp.convention) apply false
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

abstract class GenerateWebDeploymentMetadata : DefaultTask() {
    @get:Input abstract val sequence: Property<Long>
    @get:Input abstract val versionName: Property<String>
    @get:Input abstract val buildNumber: Property<Long>
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val notesDirectory: DirectoryProperty
    @get:OutputDirectory abstract val destination: DirectoryProperty

    @TaskAction
    fun generate() {
        val changes = mapOf("ru" to "ru-RU", "en" to "en-US").mapValues { (_, locale) ->
            notesDirectory.file("whatsnew-$locale").get().asFile.readText().replace("\$APP_VERSION", versionName.get())
        }
        val metadata = mapOf(
            "schemaVersion" to 1, "sequence" to sequence.get(),
            "versionName" to versionName.get(), "buildNumber" to buildNumber.get(), "changes" to changes,
        )
        destination.get().asFile.apply { mkdirs() }.resolve("version.json")
            .writeText(JsonOutput.toJson(metadata), Charsets.UTF_8)
    }
}

val environment = project.sportsauceEnvironmentName
val applicationVersion = project.appVersion(environment)
val isDevWeb = environment == "dev"
val webPort = if (isDevWeb) 8081 else 8080
val faviconName = if (isDevWeb) "sportsauce-dev.svg" else "favicon.png"
val faviconType = if (isDevWeb) "image/svg+xml" else "image/png"

val generateWebDeploymentMetadata = tasks.register<GenerateWebDeploymentMetadata>("generateWebDeploymentMetadata") {
    val deploymentSequence = if (isDevWeb) providers.provider { 0L }
        else providers.environmentVariable("SPORTSAUCE_WEB_DEPLOYMENT_SEQUENCE").orElse("0").map(String::toLong)
    sequence.set(deploymentSequence)
    versionName.set(applicationVersion.name)
    buildNumber.set(applicationVersion.code.toLong())
    notesDirectory.set(rootProject.layout.projectDirectory.dir(".github/whatsnew"))
    destination.set(layout.buildDirectory.dir("generated/webDeployment"))
}

kotlin {
    js {
        useEsModules()
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    sourceSets.jsMain { resources.srcDir(generateWebDeploymentMetadata) }

    sourceSets.jsMain.dependencies {
        implementation(projects.components.core.theme)
        implementation(projects.components.core.time)
        implementation(projects.components.core.ui)
        implementation(projects.components.root)
        implementation(projects.components.deeplink.api)
        implementation(projects.components.core.cache)
        implementation(libs.compose.components.resources)
        implementation(libs.bundles.decompose.compose)
        implementation(libs.koin.core)
        implementation(projects.components.core.koin)
        implementation(projects.components.core.buildConfig)
        implementation(project.dependencies.enforcedPlatform(libs.jetbrains.kotlinWrappers.kotlinWrappersBom))
        implementation(libs.kotlin.browser)
    }
}

tasks.named<Copy>("jsProcessResources") {
    if (isDevWeb) {
        exclude("favicon.png")
        from(layout.projectDirectory.file("src/dev/resources/sportsauce-dev.svg"))
    }
    val proxy = if (isDevWeb) "" else providers.environmentVariable("SPORTSAUCE_WEB_PROXY_ORIGIN")
        .orNull.orEmpty().trimEnd('/')
    require(proxy.isEmpty() || proxy.matches(Regex("https://sportsauce-web-proxy[.][a-z0-9-]+[.]workers[.]dev")) ||
        proxy == "http://127.0.0.1:8787") { "Invalid SportSauce Worker origin" }
    val parameters = mapOf(
        "pageTitle" to if (isDevWeb) "Спорт Союз Дев" else "Спорт Союз",
        "faviconName" to faviconName,
        "faviconType" to faviconType,
        "webProxyOrigin" to proxy,
    )
    inputs.properties(parameters)
    filesMatching("index.html") { expand(parameters) }
}

tasks.withType<KotlinWebpack>().configureEach {
    if (name == "jsBrowserDevelopmentRun") {
        devServerProperty.set((devServerProperty.orNull ?: KotlinWebpackConfig.DevServer()).copy(port = webPort))
    }

    mode = when {
        name.contains("development", ignoreCase = true) -> KotlinWebpackConfig.Mode.DEVELOPMENT
        name.contains("production", ignoreCase = true) ||
                name.contains("distribution", ignoreCase = true) -> KotlinWebpackConfig.Mode.PRODUCTION

        else -> mode
    }
}

// Compose fetches both resources as bytes. Preload only webpack's hashed copy of Skiko.
if (!isDevWeb) {
    tasks.named<Sync>("jsBrowserDistribution") {
        doLast {
            val root = destinationDir
            val wasm = root.listFiles().orEmpty().singleOrNull {
                it.isFile && it.name.matches(Regex("[a-f0-9]+[.]wasm"))
            }
            val font = root.resolve("composeResources/sportsouce.components.core.ui.generated.resources/font/roboto_regular.ttf")
            val tags = listOfNotNull(wasm, font.takeIf { it.isFile }).joinToString("") {
                val path = it.relativeTo(root).invariantSeparatorsPath
                """        <link rel="preload" as="fetch" href="$path" crossorigin>
"""
            }
            val index = root.resolve("index.html")
            val html = index.readText()
            index.writeText(html.replace("    </head>", "${tags}    </head>"))
        }
    }
}
