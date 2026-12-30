package com.markettwits.version

import com.markettwits.buildkonfig.BuildKonfig

internal class ApplicationVersionManagerIos : ApplicationVersionManager {

    override fun currentDistribution(): ApplicationVersion =
        ApplicationVersion(
            installSource = InstallSource.Ios,
            versionName = BuildKonfig.APP_VERSION,
            versionBuildNumber = BuildKonfig.APP_VERSION_NUMBER.toString()
        )
}
