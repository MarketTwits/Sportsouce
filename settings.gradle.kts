enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
pluginManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
        maven("https://jitpack.io")
        maven("https://artifactory-external.vkpartner.ru/artifactory/maven/")
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
        maven("https://artifactory-external.vkpartner.ru/artifactory/maven/")
    }
}

val updateProfile = gradle.startParameter.taskNames.any { it == "updateBaselineProfile" || it == ":updateBaselineProfile" }
val sportsauceEnvironment = providers.gradleProperty("sportsauce.env").orElse(if (updateProfile) "dev" else "prod").get()
require(sportsauceEnvironment == "dev" || sportsauceEnvironment == "prod") {
    "sportsauce.env must be dev or prod"
}
rootProject.name = "Sportsouce"
includeBuild("build-logic")

include(
    ":instances:app-android",
    ":instances:app-browser",
    ":instances:app-desktop",

    ":components:auth:auth-service",
    ":components:auth:auth-flow",
    ":components:auth:auth-cloud",
    ":components:profile:root",
    ":components:profile:cloud",
    ":components:profile:unauthorized",
    ":components:profile:authorized",
    ":components:profile:members",
    ":components:profile:edit-profile",
    ":components:profile:registrations",
    ":components:profile:upcoming-starts",
    ":components:profile:results",
    ":components:news:news",
    ":components:news:news-cloud",
    ":components:news:news-common",
    ":components:shop:catalog",
    ":components:shop:cloud",
    ":components:shop:item",
    ":components:shop:filter",
    ":components:shop:search",
    ":components:shop:cart",
    ":components:shop:order",
    ":components:shop:domain",
    ":components:shop:orders",
    ":components:start:start",
    ":components:start:start-register",
    ":components:start:start-search",
    ":components:start:start-support",
    ":components:start:start-cloud",
    ":components:starts:starts",
    ":components:starts:starts-albums",
    ":components:starts:starts-random",
    ":components:starts:starts-popular",
    ":components:starts:starts-common",
    ":components:starts:starts-cloud",
    ":components:starts:starts-favorites",
    ":components:starts:starts-recent",
    ":components:club:cloud",
    ":components:club:dashboard",
    ":components:teams-city",
    ":components:selfupdater:api",
    ":components:selfupdater:impl",
    ":components:selfupdater:unknown",
    ":components:selfupdater:ver",
    ":components:selfupdater:thirdparty:api",
    ":components:selfupdater:thirdparty:github",
    ":components:selfupdater:components",
    ":components:selfupdater:googleplay",
    ":components:settings:api",
    ":components:settings:impl",
    ":components:notification:api",
    ":components:notification:impl",
    ":components:inappnotification:api",
    ":components:inappnotification:impl",
    ":components:analytics:crashlytics",
    ":components:core:intent:api",
    ":components:core:intent:impl",
    ":components:core:intent:composable",
    ":components:core:ui",
    ":components:core:time",
    ":components:core:theme",
    ":components:core:activityholder",
    ":components:core:build-config",
    ":components:core:errors",
    ":components:core:log",
    ":components:core:cloud",
    ":components:core:cache",
    ":components:core:capturable",
    ":components:core:koin",
    ":components:core:paging",
    ":components:core:decompose",
    ":components:review",
    ":components:bottombar",
    ":components:deeplink:api",
    ":components:deeplink:impl",
    ":components:root"
)

// Keep Android benchmark variants out of normal builds and release automation.
if (updateProfile || providers.gradleProperty("sportsauce.performance").orNull == "true") {
    if (updateProfile) {
        require(gradle.startParameter.taskNames.size == 1) { "Run updateBaselineProfile separately from other builds." }
    }
    require(sportsauceEnvironment == "dev") {
        "Use -Psportsauce.env=dev for Android benchmarks"
    }
    include(":instances:benchmark")
}

if (providers.gradleProperty("sportsauce.ios").orNull == "true") {
    include(":instances:app-ios")
}
