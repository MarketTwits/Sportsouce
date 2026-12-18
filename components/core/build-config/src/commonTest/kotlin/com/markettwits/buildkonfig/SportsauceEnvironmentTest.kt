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

        val product = "01230254-b608-11ef-0a80-0c2c00324e2a"
        assertEquals("https://example.com/shop/product/$product", prod.shopProductUrl(product))
        assertEquals("https://preview.example.com:8443/shop/product/123", dev.shopProductUrl("123"))
        assertEquals("https://preview.example.com:8443/shop/product/a%2Fb", dev.shopProductUrl("a/b"))
        assertEquals("https://example.com/shop/product/a%3Fb%23c", prod.shopProductUrl("a?b#c"))
    }
}
