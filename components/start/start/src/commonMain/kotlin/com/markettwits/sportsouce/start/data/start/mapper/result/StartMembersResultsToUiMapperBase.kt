package com.markettwits.sportsouce.start.data.start.mapper.result

import com.markettwits.sportsouce.start.presentation.result.model.ResultCheckpoint
import com.markettwits.sportsouce.start.cloud.model.result.v1.StartMemberResultV1
import com.markettwits.sportsouce.start.cloud.model.result.v2.StartMemberResultV2
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

internal class StartMembersResultsToUiMapperBase : StartMembersResultsToUiMapper {
    override fun mapV1(membersResult: List<StartMemberResultV1>): List<MemberResult> = membersResult.map {
        val rawDistance = it.distance.orEmpty().trim()
        val division = rawDistance.substringAfterLast('_', "").uppercase().takeIf { code -> code == "М" || code == "Ж" }
        MemberResult(
            id = it.id,
            bodyNumber = it.bodyNumber.orEmpty(),
            legacy = true,
            distance = if (division == null) rawDistance else rawDistance.substringBeforeLast('_').trimEnd(),
            circles = it.circles.filterValues { time -> time.isNotBlank() && time.trim() != "-" },
            sex = it.sex.orEmpty().trim().ifBlank { division.orEmpty() },
            shift = it.shift ?: "",
            result = it.result.orEmpty(),
            startId = it.startId,
            team = it.team.orEmpty(),
            group = it.group.orEmpty(),
            place = it.place ?: 0,
            name = it.name,
        )
    }

    override fun mapV2(membersResult: List<StartMemberResultV2>): List<MemberResult> =
        membersResult.map { memberResult ->
            MemberResult(
                id = memberResult.id,
                bodyNumber = memberResult.num ?: "",
                distance = memberResult.distance ?: "",
                circles = emptyMap(),
                distanceId = memberResult.distanceId,
                status = memberResult.status,
                checkpoints = memberResult.checkpointResults.mapIndexed { index, cp ->
                    ResultCheckpoint(
                        label = cp.header.orEmpty().ifBlank { "КП ${index + 1}" },
                        elapsed = cp.time.orEmpty().ifBlank { if (cp.splitTime.isNullOrBlank()) cp.displayTime.orEmpty() else "" },
                        split = cp.splitTime.orEmpty(),
                    )
                },
                sex = memberResult.gender ?: "",
                shift = "",
                result = memberResult.result ?: "",
                startId = 0,
                team = memberResult.team ?: "",
                group = memberResult.group ?: "",
                place = memberResult.computedPlace ?: 0,
                name = "${memberResult.name ?: ""} ${memberResult.secondName ?: ""}".trim(),
            )
        }
}