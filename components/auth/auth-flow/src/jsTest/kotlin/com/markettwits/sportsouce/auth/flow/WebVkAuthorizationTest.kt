package com.markettwits.sportsouce.auth.flow

import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.Auth
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkClient
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.WebVkSignInProvider
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class WebVkAuthorizationTest {
    @Test
    fun immediateRetryDoesNotLeaveThePreviousSdkTimerRunning() = runTest {
        if (js("typeof window === 'undefined'") as Boolean) return@runTest
        val browser = window.asDynamic()
        val open = browser.open
        val fetch = browser.fetch
        val clear = browser.clearInterval
        val cleared = mutableSetOf<Int>()
        try {
            browser.fetch = { _: dynamic, _: dynamic -> js("Promise.resolve(Response.json({ response: 1 }))") }
            browser.clearInterval = { id: Int ->
                cleared.add(id)
                clear.call(window, id)
            }
            val provider = WebVkSignInProvider()
            repeat(2) {
                val popup = js("({ closed: false, close: function() { this.closed = true; } })")
                browser.open = { _: dynamic, _: dynamic, _: dynamic -> popup }
                val attempt = launch(start = CoroutineStart.UNDISPATCHED) {
                    provider.authorize(VkClient("42", "https://sportsauce.ru/"))
                }
                val timer = Auth.interval as Int
                attempt.cancelAndJoin()
                assertTrue(popup.closed as Boolean)
                assertTrue(timer in cleared)
            }
        } finally {
            browser.open = open
            browser.fetch = fetch
            browser.clearInterval = clear
        }
    }
}
