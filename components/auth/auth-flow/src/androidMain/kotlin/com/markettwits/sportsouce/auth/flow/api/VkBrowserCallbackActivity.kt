package com.markettwits.sportsouce.auth.flow.api

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkBrowserCallback

class VkBrowserCallbackActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val uri = intent.data ?: return
            if (intent.action != Intent.ACTION_VIEW || uri.scheme != "https" ||
                uri.encodedAuthority != SportsauceRuntime.environment.websiteHost ||
                uri.encodedPath != "/blank.html" || uri.fragment != null
            ) return

            if (VkBrowserCallback.receive(uri.encodedQuery.orEmpty())) {
                packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
                    launch.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    startActivity(launch)
                }
            }
        } finally {
            finish()
        }
    }
}
