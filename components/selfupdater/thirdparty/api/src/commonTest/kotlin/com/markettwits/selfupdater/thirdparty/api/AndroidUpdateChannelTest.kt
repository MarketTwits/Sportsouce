package com.markettwits.selfupdater.thirdparty.api

import com.markettwits.version.InstallSource
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidUpdateChannelTest {
    @Test
    fun playInstallerTakesPrecedenceAndLegacyDefaultsToPlay() {
        assertEquals(AndroidUpdateChannel.GooglePlay, selectAndroidUpdateChannel("github", InstallSource.GooglePlay))
        assertEquals(AndroidUpdateChannel.GooglePlay, selectAndroidUpdateChannel("googlePlay", null))
        assertEquals(AndroidUpdateChannel.GooglePlay, selectAndroidUpdateChannel(null, null))
    }

    @Test
    fun onlyAnExplicitGithubBuildUsesGithubForSideloads() {
        assertEquals(AndroidUpdateChannel.GitHub, selectAndroidUpdateChannel("github", null))
        assertEquals(AndroidUpdateChannel.GooglePlay, selectAndroidUpdateChannel("unknown", InstallSource.RuStore))
    }
}
