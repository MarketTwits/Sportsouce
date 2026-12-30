package com.markettwits.sportsouce.shop.cloud

import com.markettwits.core_cloud.provider.JsonProviderBase
import com.markettwits.sportsouce.shop.cloud.model.orders.OrderStatus
import com.markettwits.sportsouce.shop.cloud.model.orders.UserOrdersRemote
import com.markettwits.sportsouce.shop.cloud.model.product.ProductRemote
import com.markettwits.sportsouce.shop.cloud.model.product.ProductToCategory
import com.markettwits.sportsouce.shop.cloud.model.products.ProductsRemote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShopApiContractTest {
    private val json = JsonProviderBase().provide()

    @Test
    fun largeCategoryLinkIdDoesNotBreakCatalogDecoding() {
        val link = json.decodeFromString<ProductToCategory>(
            """{"category_id":5,"id":152101579611493,"product_id":"example"}"""
        )
        assertEquals(152101579611493L, link.id)
    }

    @Test
    fun catalogAcceptsADevProductWithoutDescriptionAndKeepsProdDescription() {
        fun optionValue(timestamp: String) = """{"uuid":"value-id","name":"Унисекс","imageId":null,"product_option_uuid":"option-id","createdAt":$timestamp,"updatedAt":$timestamp}"""
        fun productJson(description: String, timestamp: String) = """{"id":"product-id","assortmentId":null,"brand":"SportSauce","categories":[],"code":"100","description":$description,"discountPrice":null,"isHidden":false,"model":null,"name":"Бутылка","options":[{"id":"product-option-id","product_id":"product-id","option_id":"option-id","value_id":"value-id","option":{"uuid":"option-id","name":"Пол","in_filter":true,"createdAt":$timestamp,"updatedAt":$timestamp},"value":${optionValue(timestamp)}}],"price":120000,"quantity":5,"shopDisplayName":null}"""
        val devJson = productJson("null", "null")
        val timestamp = "2026-01-01T10:00:00Z"
        val prodJson = productJson("\"Объём 500 мл\"", "\"$timestamp\"")
        val dev = json.decodeFromString<ProductsRemote>("""{"count":1,"rows":[$devJson]}""").rows.single()
        val prod = json.decodeFromString<ProductsRemote>("""{"count":1,"rows":[$prodJson]}""").rows.single()

        assertNull(dev.description)
        assertEquals("Унисекс", dev.options.single().value.name)
        assertNull(dev.options.single().option?.createdAt)
        assertEquals(120000, dev.price)
        assertEquals("Объём 500 мл", prod.description)
        assertEquals(timestamp, prod.options.single().value.createdAt)
        assertEquals(timestamp, prod.options.single().option?.createdAt)

        val detail = json.decodeFromString<ProductRemote>("""{"product":$devJson,"sizeValue":${optionValue("null")}}""")
        assertEquals("Унисекс", detail.sizeValue?.name)
    }

    @Test
    fun ordersAcceptDevOptionalFieldsAndKeepProdValues() {
        fun order(brand: String, description: String, discount: String, model: String) =
            json.decodeFromString<UserOrdersRemote>(
                """{"count":1,"rows":[{"id":1,"cost":"120000","createdAt":"2026-01-01T10:00:00Z","updatedAt":"2026-01-01T10:00:00Z","internalId":"order-id","paid_online":false,"payment_method":"cash","shipping_method":null,"status":"cancelled","userId":1,"orderItems":[{"id":"product-id","brand":$brand,"code":"100","description":$description,"discountPrice":$discount,"images":[],"model":$model,"name":"Бутылка","orderProduct":{"cost":"120000","count":1},"price":120000}]}]}"""
            ).rows.single()

        val dev = order("null", "null", "null", "null")
        val devItem = dev.orderItems.orEmpty().single()
        assertNull(devItem.brand)
        assertNull(devItem.description)
        assertNull(devItem.discountPrice)
        assertNull(devItem.model)
        assertEquals(OrderStatus.CANCELLED, dev.status)
        assertEquals(1, devItem.orderProduct.count)

        val prodItem = order("\"SportSauce\"", "\"Объём 500 мл\"", "100000", "\"A1\"").orderItems.orEmpty().single()
        assertEquals("SportSauce", prodItem.brand)
        assertEquals("Объём 500 мл", prodItem.description)
        assertEquals(100000, prodItem.discountPrice)
        assertEquals("A1", prodItem.model)
    }
}
