package com.markettwits.sportsouce.start.data.start.mapper.start

import com.markettwits.sportsouce.start.cloud.model.start.StartData
import kotlinx.serialization.json.*

/** Older editions kept distance labels in nested arrays inside a JSON-encoded string. */
internal fun StartData.programSummary(): String {
    conditionShort?.trim()?.takeIf(String::isNotBlank)?.let { return it }
    val choices = runCatching { Json.parseToJsonElement(selectKindsSport) }.getOrNull() as? JsonArray
        ?: return ""
    return choices.flatMap { day ->
        when (day) {
            is JsonArray -> day.filterIsInstance<JsonObject>().flatMap { sport ->
                (sport["distances"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>().map { it["description"] }
            }
            is JsonObject -> listOf(day["value"])
            else -> emptyList()
        }
    }.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }
        .distinct().joinToString()
}
