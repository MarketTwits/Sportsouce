package com.markettwits.sportsouce.start.cloud.model.start

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StartParticipantInfoRemote(
    @SerialName("start_id") val startId: Int,
    val guide: List<GuideSection>? = null,
    val program: List<ProgramDay>? = null,
    @SerialName("medical_note") val medicalNote: String? = null,
    val faq: List<FaqEntry>? = null,
    val updates: List<Update>? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    @Serializable
    data class GuideSection(val title: String, val html: String)

    @Serializable
    data class ProgramDay(val date: String, val items: List<ProgramItem>)

    @Serializable
    data class ProgramItem(val time: String, val title: String, val place: String? = null)

    @Serializable
    data class FaqEntry(val question: String, val answer: String)

    @Serializable
    data class Update(val date: String, val text: String, val section: String? = null)
}
