package com.markettwits.sportsouce.auth.flow.api

import android.content.ActivityNotFoundException
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.browser.auth.AuthTabIntent
import androidx.browser.customtabs.CustomTabsIntent
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkBrowserCallback
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.vkAuthError

internal class VkAuthTabActivity : ComponentActivity() {
    private val attempt get() = intent.getStringExtra(ATTEMPT).orEmpty()
    private val host get() = SportsauceRuntime.environment.websiteHost

    private val launcher = AuthTabIntent.registerActivityResultLauncher(this) { result ->
        when (result.resultCode) {
            AuthTabIntent.RESULT_OK -> {
                val uri = result.resultUri
                if (uri == null || uri.scheme != "https" || uri.encodedAuthority != host ||
                    uri.encodedPath != "/" || uri.fragment != null ||
                    !VkBrowserCallback.receive(uri.encodedQuery.orEmpty())
                ) VkBrowserCallback.close(attempt, vkAuthError())
            }
            AuthTabIntent.RESULT_CANCELED -> VkBrowserCallback.close(attempt)
            else -> VkBrowserCallback.close(attempt, vkAuthError())
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = VkBrowserCallback.url(attempt) ?: return finish()
        if (savedInstanceState != null) return

        try {
            if (isWebsiteVerified()) {
                AuthTabIntent.Builder().build().launch(launcher, Uri.parse(url), host, "/")
            } else {
                // Older Android versions and unverified domains use the website's return link.
                launcher.launch(CustomTabsIntent.Builder().build().intent.setData(Uri.parse(url)))
            }
        } catch (_: ActivityNotFoundException) {
            VkBrowserCallback.close(attempt, AuthException("Установите браузер для входа через VK ID."))
            finish()
        }
    }

    private fun isWebsiteVerified(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val manager = getSystemService(DomainVerificationManager::class.java) ?: return false
        val domains = manager.getDomainVerificationUserState(packageName) ?: return false
        return domains.hostToStateMap[host] == DomainVerificationUserState.DOMAIN_STATE_VERIFIED
    }

    companion object {
        const val ATTEMPT = "vkAttempt"
    }
}
