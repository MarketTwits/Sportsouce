package com.markettwits.sportsouce.start.cloud

import com.markettwits.sportsouce.start.cloud.model.start.fields.Discount
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartDiscountContractTest {
    @Test
    fun archivedStartMayContainAnEmptyDiscountRecord() {
        val discount = Json.decodeFromString<Discount>(
            """{"id":12,"start_id":40,"type":null,"c_from":null,"c_to":null,"value":null,"percent":null}"""
        )

        assertEquals(40, discount.startId)
        assertNull(discount.cFrom)
        assertNull(discount.cTo)
        assertNull(discount.value)
    }
}
