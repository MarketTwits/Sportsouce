package com.markettwits.sportsouce.auth.flow

import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkBrowserCallback
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkClient
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.newAuthorization
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.runTest

class VkBrowserCallbackTest {
    private val client = VkClient("42", "https://dev.sportsauce.ru/")

    @Test
    fun acceptsOnlyTheCurrentAttemptOnce() = runTest {
        val first = client.newAuthorization("a_")
        val pending = async(start = CoroutineStart.UNDISPATCHED) { VkBrowserCallback.await(first) {} }
        assertEquals(first.url, VkBrowserCallback.url(first.state))
        pending.cancelAndJoin()
        assertNull(VkBrowserCallback.url(first.state))

        val next = client.newAuthorization("a_")
        val query = "state=${next.state}&code=ok&device_id=device"
        val code = VkBrowserCallback.await(next) {
            VkBrowserCallback.close(first.state)
            assertFalse(VkBrowserCallback.receive("state=${first.state}&error=access_denied"))
            assertTrue(VkBrowserCallback.receive(query))
            assertFalse(VkBrowserCallback.receive(query))
            VkBrowserCallback.close(next.state)
        }
        assertEquals("ok", code?.code)
        assertFalse(VkBrowserCallback.receive(query))
    }

    @Test
    fun launchFailureTimeoutAndBrowserBackAllReleaseTheAttempt() = runTest {
        val request = client.newAuthorization("a_")
        assertFailsWith<IllegalStateException> {
            VkBrowserCallback.await(request) { error("Browser unavailable") }
        }
        assertNull(VkBrowserCallback.url(request.state))
        assertFailsWith<AuthException> { VkBrowserCallback.await(request) {} }
        assertNull(VkBrowserCallback.url(request.state))
        assertNull(VkBrowserCallback.await(request) { VkBrowserCallback.close(request.state) })
        assertNull(VkBrowserCallback.url(request.state))
    }
}
