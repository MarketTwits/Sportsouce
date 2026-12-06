package com.markettwits.sportsouce.start.cloud.model.start

import com.markettwits.sportsouce.start.cloud.model.start.fields.*
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
data class StartRemoteNew(
    @SerialName("conditionFile")
    val conditionFile: ConditionFile?,
    @SerialName("averageLocationScore")
    val averageLocationScore: String? = null,
    @SerialName("averageReviewScore")
    val averageReviewScore: String? = null,
    @SerialName("averageRoadScore")
    val averageRoadScore: String? = null,
    @SerialName("averageTeamScore")
    val averageTeamScore: String? = null,
    @SerialName("criteria_list")
    val reviewCriteria: List<ReviewCriterionRemote>? = null,
    val averageCriteriaScores: List<AverageCriterionScoreRemote>? = null,
    val reviewsCount: Int? = null,
    @SerialName("condition_short")
    val conditionShort: String?,
    @SerialName("coordinates")
    val coordinates: String?,
    @SerialName("description")
    val description: String?,
    @SerialName("extract_statement")
    val extractStatement: String? = "",
    @SerialName("regulation")
    val regulation: String? = "",
    @SerialName("series")
    val series: Series? = null,
    @SerialName("archive")
    val archive: Archive? = null,
    @SerialName("sponsors")
    val sponsors: List<Sponsor>?,
    @SerialName("kindOfSports")
    val kindOfSports: List<KindOfSport>? = null,
    @SerialName("distances")
    val distances: List<Distance>,
    @SerialName("distinctDistances")
    val distinctDistances: Map<Int, DistinctDistance>,
    @SerialName("id")
    val id: Int,
    @SerialName("name")
    val name: String,
    @SerialName("organizers")
    val organizers: List<Organizer>,
    @SerialName("payment_disabled")
    val paymentDisabled: Boolean?,
    @SerialName("payment_type")
    val paymentType: String?,
    @SerialName("posterLinkFile")
    val posterLinkFile: PosterLinkFile?,
    @SerialName("reg_on_site")
    val regOnSite: Boolean? = null,
    @SerialName("short_name")
    val shortName: String?,
    @SerialName("slug")
    val slug: String?,
    @SerialName("start_date")
    val startDate: String,
    @SerialName("end_date")
    val endDate: String? = null,
    @SerialName("start_status")
    val startStatus: StartStatus,
    @SerialName("start_time")
    val startTime: String?,
    @SerialName("reg_link")
    val regLink : String?,
    @SerialName("useful_links")
    val usefulLinks: List<UsefulLinks>?,
    @SerialName("results")
    val results: List<Result>?,
) : StartRemote {

    @Deprecated("Use for isOpen field, don't use now")
    object BooleanAsStringOrBooleanSerializer : KSerializer<Boolean> {
        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BooleanAsStringOrBoolean", PrimitiveKind.STRING)
        override fun deserialize(decoder: Decoder): Boolean {
            return when (val value = decoder.decodeString()) {
                "true", "1" -> true
                "false", "0" -> false
                else -> throw IllegalArgumentException("Unexpected value: $value")
            }
        }
        override fun serialize(encoder: Encoder, value: Boolean) {
            encoder.encodeString(value.toString())
        }
    }
}

@Serializable
data class ReviewCriterionRemote(val title: String = "", val description: String? = null)

@Serializable
data class AverageCriterionScoreRemote(val title: String = "", val averageScore: Double? = null)
