package com.markettwits.sportsouce.start.cloud.model.start.fields

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class AdditionalField(
    @SerialName("id")
    val id: Int,
    @SerialName("stage_id")
    val stage_id: Int?,
    @SerialName("parent_id")
    val parent_id : Int?,
    @SerialName("parent_uuid")
    val parent_uuid : String?,
    @SerialName("dependent_fields")
    val dependent_fields: List<AdditionalField>? = null,
    @SerialName("distance_id")
    val distance_id: Int?,
    @SerialName("expected_answer_id")
    val expected_answer_id: Int?,
    @SerialName("expected_answer_uuid")
    val expected_answer_uuid: String?,
    @SerialName("is_optional")
    val is_optional: Boolean,
    @SerialName("is_public")
    val is_public: Boolean,
    @SerialName("name")
    val name: String,
    @SerialName("options")
    val options: List<Option>,
    @SerialName("price")
    val price: Int?,
    @SerialName("type")
    val type: String,
    @SerialName("uuid")
    val uuid: String,
    @SerialName("description")
    val description: String? = null,
    @SerialName("images")
    @Serializable(with = AdditionalFieldImagesSerializer::class)
    val images: List<Image> = emptyList(),
) {
    @Serializable
    data class Image(val fullPath: String)
}

private object AdditionalFieldImagesSerializer : KSerializer<List<AdditionalField.Image>> by additionalFieldImages {
    override fun deserialize(decoder: Decoder): List<AdditionalField.Image> {
        if (decoder !is JsonDecoder) return additionalFieldImages.deserialize(decoder)

        // The distances endpoint serializes file IDs as a string. Only start details provide URLs.
        val images = decoder.decodeJsonElement() as? JsonArray ?: return emptyList()
        return images.mapNotNull { image ->
            val path = (image as? JsonObject)?.get("fullPath") as? JsonPrimitive
            path?.contentOrNull?.let { AdditionalField.Image(it) }
        }
    }
}

private val additionalFieldImages = ListSerializer(AdditionalField.Image.serializer())
