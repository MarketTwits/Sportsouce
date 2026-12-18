package com.markettwits.sportsouce.start.presentation.result.model

import kotlinx.serialization.Serializable

@Serializable
data class MemberResult(
    val bodyNumber: String,
    val circles: Map<Int, String>,
    val distance: String,
    val group: String,
    val id: Int,
    val name: String,
    val place: Int,
    val result: String,
    val sex: String,
    val shift: String,
    val startId: Int,
    val team: String,
    val legacy: Boolean = false,
    val status: String? = null,
    val distanceId: Int? = null,
    val checkpoints: List<ResultCheckpoint> = emptyList(),
    val finishers: Int? = null,
    val groupPlace: Int? = null,
    val groupFinishers: Int? = null,
)

@Serializable
data class ResultCheckpoint(val label: String, val elapsed: String, val split: String)
