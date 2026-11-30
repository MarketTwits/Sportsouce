package com.markettwits.sportsouce.start.domain

data class StartParticipantInfo(
    val guide: List<GuideSection> = emptyList(),
    val program: List<ProgramDay> = emptyList(),
    val medicalNote: String? = null,
    val faq: List<FaqEntry> = emptyList(),
    val updates: List<Update> = emptyList(),
    val updatedDate: String? = null,
) {
    data class GuideSection(val title: String, val html: String)
    data class ProgramDay(val date: String, val items: List<ProgramItem>)
    data class ProgramItem(val time: String, val title: String, val place: String?)
    data class FaqEntry(val question: String, val answer: String)
    data class Update(val date: String, val text: String, val section: String?)
}
