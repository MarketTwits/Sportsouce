package com.markettwits.sportsauce.deeplink.impl

import com.markettwits.sportsauce.deeplink.model.Deeplink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WebsiteLinkTest {
    private val prod = "sportsauce.ru"
    private val dev = "dev.sportsauce.ru"

    @Test
    fun shopAndProductUseTheConfiguredWebsite() {
        val product = "01230254-b608-11ef-0a80-0c2c00324e2a"
        val path = listOf("shop", "product", product)
        for (host in listOf(prod, dev)) {
            assertEquals(Deeplink.Shop.ShopRoot, parseWebsiteLink(host, host, listOf("shop")))
            assertEquals(Deeplink.Shop.ShopProduct(product), parseWebsiteLink(host.uppercase(), host, path))
            assertNull(parseWebsiteLink("other.$host", host, path))
        }
        assertNull(parseWebsiteLink(dev, prod, path))
        assertNull(parseWebsiteLink(prod, dev, path))
        assertNull(parseWebsiteLink(null, prod, path))
    }

    @Test
    fun otherWebPagesDoNotOpenTheShop() {
        for (path in listOf("", "product/123", "shopping", "shop/sets", "shop/product", "shop/product/ ", "shop/product/1/2")) {
            assertNull(parseWebsiteLink(prod, prod, path.split('/')), path)
        }
    }

    @Test
    fun existingWebsiteDestinationsStillResolve() {
        fun link(path: String) = parseWebsiteLink(prod, prod, path.split('/'))
        assertEquals(Deeplink.Starts.StartsList, link("starts"))
        assertEquals(Deeplink.Starts.StartDetail(startId = 183), link("starts/183"))
        assertEquals(Deeplink.Starts.StartDetail(startSlug = "trail"), link("starts/trail"))
        assertEquals(Deeplink.News.NewsDetail(42), link("news/42"))
        assertEquals(Deeplink.Clubs.ClubsList, link("clubs"))
        assertNull(link("news/bad"))
    }
}
