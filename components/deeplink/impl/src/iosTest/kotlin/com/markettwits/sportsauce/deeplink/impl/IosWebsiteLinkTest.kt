package com.markettwits.sportsauce.deeplink.impl

import com.markettwits.sportsauce.deeplink.model.Deeplink
import kotlin.test.*

class IosWebsiteLinkTest {
    private val host = "sport.example"
    private fun route(path: String) = iosWebsiteLink("https://$host/$path", host)

    @Test
    fun opensKnownPaths() {
        assertEquals(Deeplink.Starts.StartsList, route("starts"))
        assertEquals(Deeplink.Starts.StartDetail(42), route("starts/42?test=1"))
        assertEquals(Deeplink.Starts.StartDetail(null, "marathon"), route("starts/marathon"))
        assertEquals(Deeplink.News.NewsDetail(3), route("news/3"))
        assertEquals(Deeplink.Clubs.ClubsList, route("clubs"))
        assertEquals(Deeplink.Shop.ShopRoot, route("shop"))
        assertEquals(Deeplink.Shop.ShopProduct("item"), route("shop/product/item"))
    }

    @Test
    fun rejectsAmbiguousPathsAndInvalidIdsBeforeNavigating() {
        for (path in listOf("starts/0", "starts/-1", "starts/9999999999999", "news/-1",
            "shop//product/item", "starts/%2F42", "starts/%2e%2e", "starts/a%5Cb", "starts/a%0Ab",
            "starts/a%3Fb", "shop/product/item%23extra")) {
            assertNull(route(path), path)
        }
        assertEquals(Deeplink.Starts.StartDetail(42), route("starts/42?return=%2Fshop"))
        assertEquals(Deeplink.Starts.StartDetail(null, "забег"), route("starts/%D0%B7%D0%B0%D0%B1%D0%B5%D0%B3"))
    }

    @Test
    fun rejectsForeignHostsAndUnknownRoutes() {
        for (link in listOf("https://other.example/starts", "http://$host/starts",
            "https://guest@$host/shop", "https://$host:8443/news/1",
            "https://$host/payment?success=1", "https://$host/starts/1/other")) {
            assertNull(iosWebsiteLink(link, host))
        }
    }
}
