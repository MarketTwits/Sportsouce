package com.markettwits.buildkonfig

import kotlin.test.Test
import kotlin.test.assertEquals

class SportsauceEnvironmentTest {
    @Test
    fun websiteLinksUseTheConfiguredOriginAndAppLinksUseItsHost() {
        val prod = SportsauceEnvironment("prod", "https://api.example.com", "https://www.example.com", "")
        val dev = prod.copy(name = "dev", websiteBaseUrl = "https://Preview.example.com:8443/")

        for (page in listOf("contacts", "payment", "confidentiality", "insurance", "starts/test", "order/success?orderId=5")) {
            assertEquals("https://www.example.com/$page", prod.websiteUrl(page))
            assertEquals("https://Preview.example.com:8443/$page", dev.websiteUrl("/$page"))
        }
        assertEquals("preview.example.com", dev.websiteHost)
    }

    @Test
    fun productSharingUsesTheShopForEachEnvironment() {
        val prod = SportsauceEnvironment("prod", "https://api.example.com", "https://example.com", "")
        val dev = SportsauceEnvironment("dev", "https://api-dev.example.com", "https://preview.example.com:8443/", "")

        assertEquals("shop.example.com", prod.shopHost)
        assertEquals("https://shop.example.com/product/123", prod.shopProductUrl("123"))
        assertEquals("shop.preview.example.com", dev.shopHost)
        assertEquals("https://shop.preview.example.com:8443/product/123", dev.shopProductUrl("123"))
        assertEquals("https://shop.preview.example.com:8443/product/a%2Fb", dev.shopProductUrl("a/b"))
    }
}
