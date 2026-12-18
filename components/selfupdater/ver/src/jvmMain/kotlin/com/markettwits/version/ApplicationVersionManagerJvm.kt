package com.markettwits.version

import com.markettwits.buildkonfig.BuildKonfig
import com.markettwits.buildkonfig.SportsauceRuntime

class ApplicationVersionManagerJvm : ApplicationVersionManager {

    override fun currentDistribution(): ApplicationVersion =
        ApplicationVersion(
            installSource = if (SportsauceRuntime.environment.isDev) null else InstallSource.GitHub,
            versionName = BuildKonfig.APP_VERSION,
            versionBuildNumber = BuildKonfig.APP_VERSION_NUMBER.toString()
        )
}