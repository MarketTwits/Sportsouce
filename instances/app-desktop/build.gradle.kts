import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties

plugins {
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose.hot-reload")
}

val desktopMainClass = "com.markettwits.sportsouce.app.desktop.MainKt"
val isDevDesktop = providers.gradleProperty("sportsauce.env").orElse("prod").get() == "dev"
val devDesktopIcons = layout.projectDirectory.dir("desktopAppIcons/dev")
val desktopPackageName = if (isDevDesktop) "SportSauce Dev" else "SportSauce"
val desktopPackageVersion = libs.versions.versionName
val desktopBuildNumber = libs.versions.versionCode.get()
val windowsPackageVersion = providers.provider {
    val version = desktopPackageVersion.get().split('.')
    require(version.size == 3 && version.all { it.toIntOrNull() != null }) { "Desktop version must be major.minor.patch" }
    val (major, minor, patch) = version.map { it.toInt() }
    val build = desktopBuildNumber.toIntOrNull()
    require(major in 0..255 && minor in 0..255 && patch >= 0 && build != null && build in 1..65535 && build > patch) {
        "Desktop Windows version exceeds MSI limits or would not upgrade the previous package"
    }
    "$major.$minor.$build"
}
val desktopVendor = "MarketTwits"
val desktopDescription = "SportSauce Desktop Application"
val desktopWindowsMenuGroup = desktopPackageName
val desktopWindowsUpgradeUuid = if (isDevDesktop) "3d216a99-8ce9-49e9-8eac-a154778caf96" else "9ec0a591-801b-4bf9-92ad-97d887e046dd"
val desktopMacBundleId = "com.markettwits.sportsouce.desktop" + if (isDevDesktop) ".dev" else ""
val desktopConfigFile = if (isDevDesktop) "secrets.dev.properties" else "secrets.properties"
val desktopConfig = providers.fileContents(rootProject.layout.projectDirectory.file(desktopConfigFile)).asBytes.map { contents ->
    Properties().apply { contents.inputStream().use(::load) }
}
fun packagingProperty(name: String) = desktopConfig.map { it.getProperty(name, "") }.filter(String::isNotBlank)

tasks {
    withType<Jar> {
        manifest {
            attributes["Main-Class"] = desktopMainClass
        }
    }
}

configurations.configureEach {
    if (name.endsWith("jvmRuntimeClasspath")) {
        exclude(group = "org.jetbrains.compose.components", module = "components-ui-tooling-preview")
        exclude(group = "org.jetbrains.compose.ui", module = "ui-tooling-preview-desktop")
    }
}

kotlin {
    jvm()
    jvmToolchain(21)

    sourceSets.jvmTest.dependencies {
        implementation(libs.kotlin.test)
    }

    sourceSets.jvmMain.dependencies {
        implementation(libs.compose.ui)
        implementation(libs.compose.foundation)
        implementation(libs.compose.material3)
        implementation(projects.components.core.ui)
        implementation(libs.koin.core)
        implementation(projects.components.core.koin)
        implementation(projects.components.core.buildConfig)
        implementation(projects.components.deeplink.api)
        implementation(projects.components.root)
        implementation(projects.components.selfupdater.components)
        implementation(projects.components.selfupdater.thirdparty.api)
        implementation(projects.components.selfupdater.thirdparty.github)
        implementation(projects.components.selfupdater.api)
        implementation(libs.kotlinx.serialization.json)
        implementation(projects.components.core.theme)
        implementation(libs.bundles.decompose.compose)
        implementation(projects.components.core.cache)
        implementation(libs.kotlinx.coroutines.swing)
        implementation(libs.ktor.client.okhttp)
        implementation(libs.reaktive)
        implementation(libs.coroutines.interop)
    }
}

if (isDevDesktop) {
    tasks.named<Copy>("jvmProcessResources") {
        from(devDesktopIcons.file("sportsauce-dev.png"))
    }
}

compose.desktop {
    application {

        mainClass = desktopMainClass
        jvmArgs(
            "-Dfile.encoding=UTF-8",
            "-Xms256m",
            "-Xmx1536m"
        )

        nativeDistributions {
            modules(
                "java.instrument",
                "java.management",
                "java.scripting",
                "jdk.httpserver",
                "jdk.unsupported"
            )

            targetFormats(TargetFormat.Dmg, TargetFormat.Exe, TargetFormat.Msi, TargetFormat.Deb)

            packageName = desktopPackageName
            packageVersion = desktopPackageVersion.get()
            description = desktopDescription
            copyright = "© 2024 Sportsauce."
            vendor = desktopVendor

            linux {
                if (isDevDesktop) packageName = "sportsauce-dev"
                packageVersion = "${desktopPackageVersion.get()}.$desktopBuildNumber"
                iconFile.set(
                    if (isDevDesktop) devDesktopIcons.file("sportsauce-dev.png")
                    else layout.projectDirectory.file("desktopAppIcons/LinuxSportSauceIcon.png")
                )
            }
            windows {
                // MSI compares only three fields; the release build must participate in ordering.
                packageVersion = windowsPackageVersion.get()
                iconFile.set(
                    if (isDevDesktop) devDesktopIcons.file("sportsauce-dev.ico")
                    else layout.projectDirectory.file("desktopAppIcons/WindowsSportSauceIcon.ico")
                )
                shortcut = true
                menuGroup = desktopWindowsMenuGroup
                upgradeUuid = desktopWindowsUpgradeUuid
                perUserInstall = true
            }
            macOS {
                iconFile.set(
                    if (isDevDesktop) devDesktopIcons.file("sportsauce-dev.icns")
                    else layout.projectDirectory.file("desktopAppIcons/MacSportSauceIcon.icns")
                )
                packageName = desktopPackageName
                dockName = desktopPackageName
                bundleID = desktopMacBundleId
                packageBuildVersion = desktopBuildNumber
                dmgPackageBuildVersion = desktopBuildNumber

                signing {
                    sign.set(packagingProperty("mac.sign").map(String::toBoolean).orElse(false))
                    identity.set(packagingProperty("mac.sign.identity"))
                    keychain.set(packagingProperty("mac.sign.keychain"))
                }

                notarization {
                    appleID.set(packagingProperty("mac.notary.appleId"))
                    password.set(packagingProperty("mac.notary.password"))
                    teamID.set(packagingProperty("mac.notary.teamId"))
                }
            }
            appResourcesRootDir.set(project.layout.projectDirectory.dir("src/jvmMain/resources"))
        }

        buildTypes.release.proguard {
            version.set(libs.versions.desktopProguard)
            configurationFiles.from(project.file("compose-desktop.pro"))
        }
    }
}

val catalogCompilation = kotlin.targets.getByName("jvm").compilations.getByName("main")
tasks.register<JavaExec>("renderDesignSystemCatalog") {
    group = "verification"
    description = "Render shared Compose components in light and dark themes without network access"
    dependsOn("jvmMainClasses")
    mainClass.set("com.markettwits.sportsouce.app.desktop.DesignSystemCatalogKt")
    classpath = catalogCompilation.output.allOutputs + catalogCompilation.runtimeDependencyFiles!!
    args(layout.buildDirectory.dir("design-system").get().asFile.absolutePath)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
}
