package com.markettwits

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class OrderUrlTest {
    @Test
    fun orderLinksRequireAnUnambiguousHttpsDestination() {
        val url = "https://gateway.example:8443/checkout?return=%2Fshop"
        assertEquals(url, webUrl(url, httpsOnly = true)?.absoluteString)
        assertNotNull(webUrl("http://example.test", httpsOnly = false))
        for (bad in listOf("http://example.test", "https:///empty", "mailto:test@example.invalid",
            "https://user@example.test", "https://user:pass@example.test", "https://example.test:0",
            "https://example.test:65536", "https://example.test/path\nextra", "https://example.test\\path")) {
            assertNull(webUrl(bad, httpsOnly = true), bad)
        }
    }
}
