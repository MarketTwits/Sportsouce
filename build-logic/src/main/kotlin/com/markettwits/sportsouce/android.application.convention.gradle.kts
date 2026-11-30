import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.markettwits.sportsouce.extensions.loadProperties
import com.markettwits.sportsouce.extensions.propertyDecodedString
import com.markettwits.sportsouce.extensions.propertyString
import com.markettwits.sportsouce.sources.ApkConfig
import ru.ok.tracer.mapping_plugin.TracerConfig

plugins {
    id("com.android.application")
    id("ru.ok.tracer")
}

configure<ApplicationExtension> {
    commonAndroid(project)
    namespace = ApkConfig.APPLICATION_ID
    configureSigning()
    configureBuildTypes()
}

tracer {
    configureTracer()
}

configure<ApplicationAndroidComponentsExtension> {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName.set(output.versionName.zip(output.versionCode) { name, code ->
                "Sportsauce-$name-$code.apk"
            })
        }
    }
}

private fun ApplicationExtension.configureSigning() {
    val keystoreFile = rootProject.file("key-store.jks")
    val secretsFile = rootProject.file("secrets.properties")

    if (!keystoreFile.exists() || !secretsFile.exists()) {
        project.logger.lifecycle(
            "Release signing config is skipped: key-store.jks or secrets.properties was not found."
        )
        return
    }

    val secretsProps = rootProject.loadProperties("secrets.properties")

    signingConfigs {
        if (findByName("release") == null) {
            create("release") {
                storeFile = keystoreFile
                storePassword = secretsProps.propertyDecodedString("storePassword64")
                keyAlias = secretsProps.propertyDecodedString("keyAlias64")
                keyPassword = secretsProps.propertyDecodedString("keyPassword64")
            }
        }
    }
}

private fun NamedDomainObjectContainer<TracerConfig>.configureTracer() {
    val secretsProps = rootProject.loadProperties("secrets.properties")

    val applicationToken = secretsProps.propertyString("tracer.application.token")
    val pluginToken = secretsProps.propertyString("tracer.plugin.token")

    create("defaultConfig") {
        this.pluginToken = pluginToken
        this.appToken = applicationToken
    }
}

private fun ApplicationExtension.configureBuildTypes() {
    val releaseSigning = signingConfigs.findByName("release")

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
            if (releaseSigning != null) {
                signingConfig = releaseSigning
            }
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
