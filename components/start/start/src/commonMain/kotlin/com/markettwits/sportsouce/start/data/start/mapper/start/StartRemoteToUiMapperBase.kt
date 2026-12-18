package com.markettwits.sportsouce.start.data.start.mapper.start

import com.markettwits.core.time.TimeMapper
import com.markettwits.sportsouce.start.cloud.model.comments.response.Comment
import com.markettwits.sportsouce.start.cloud.model.members.StartMember
import com.markettwits.sportsouce.start.cloud.model.members.StartMemberItem
import com.markettwits.sportsouce.start.cloud.model.result.v1.StartMemberResultV1
import com.markettwits.sportsouce.start.cloud.model.result.v2.StartMemberResultV2
import com.markettwits.sportsouce.start.cloud.model.start.StartRemote
import com.markettwits.sportsouce.start.cloud.model.start.StartRemoteNew
import com.markettwits.sportsouce.start.cloud.model.start.StartRemoteOld
import com.markettwits.sportsouce.start.cloud.model.start.fields.Result as RemoteResult
import com.markettwits.sportsouce.start.cloud.model.start.fields.UsefulLinks
import com.markettwits.sportsouce.start.cloud.model.start.fields.album.StartAlbum
import com.markettwits.sportsouce.start.data.start.mapper.albums.StartAlbumsToUiMapper
import com.markettwits.sportsouce.start.data.start.mapper.comments.StartCommentsToUiMapper
import com.markettwits.sportsouce.start.data.start.mapper.members.StartMembersNewToUiMapper
import com.markettwits.sportsouce.start.data.start.mapper.members.StartMembersToUiMapper
import com.markettwits.sportsouce.start.data.start.mapper.result.StartMembersResultsToUiMapper
import com.markettwits.sportsouce.start.data.start.mapper.review.StartReviewToUiMapper
import com.markettwits.sportsouce.start.data.start.mapper.time.StartTimesMapper
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.StartReviewCriterion
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult
import com.markettwits.sportsouce.starts.common.domain.mapStartCalendarDate

internal class StartRemoteToUiMapperBase(
    private val timeMapper: TimeMapper,
    private val membersMapper: StartMembersToUiMapper,
    private val membersResultsMapper: StartMembersResultsToUiMapper,
    private val commentsMapper: StartCommentsToUiMapper,
    private val albumsMapper: StartAlbumsToUiMapper,
    private val startTimesMapper: StartTimesMapper,
    private val reviewMapper: StartReviewToUiMapper,
) : StartRemoteToUiMapper {
    override fun map(
        startRemote: StartRemote,
        startMembers: List<StartMember>,
        startMemberResults: List<MemberResult>,
        startAlbum: List<StartAlbum>,
        commentsRemote: List<Comment>?,
        legacyMembers: List<StartMemberItem>,
    ): StartItem {
        val comments = mapComments(startRemote, commentsRemote)
        return when (startRemote) {
            is StartRemoteNew -> {
                StartItem(
                    id = startRemote.id,
                    title = startRemote.name,
                    startPlace = startRemote.coordinates ?: "",
                    image = startRemote.posterLinkFile?.fullPath ?: "",
                    startStatus = StartItem.StartStatus(
                        code = startRemote.startStatus.code,
                        name = startRemote.startStatus.name
                    ),
                    startTime = timeMapper.mapStartCalendarDate(startRemote.startDate, startRemote.endDate),
                    slug = startRemote.slug ?: "",
                    startData = timeMapper.mapStartCalendarDate(startRemote.startDate),
                    description = startRemote.description ?: "",
                    paymentDisabled = startRemote.paymentDisabled ?: false,
                    organizers = startRemote.organizers,
                    commentsRemote = comments,
                    conditionFile = startRemote.conditionFile?.fullPath?.trim()?.takeIf { it.isNotEmpty() }
                        ?.let { StartItem.ConditionFile.Base(it) } ?: StartItem.ConditionFile.Empty,
                    paymentType = startRemote.paymentType ?: "",
                    result = startRemote.results.orEmpty().mapNotNull { it.toProtocol() },
                    usefulLinks = startRemote.usefulLinks.orEmpty().mapNotNull { it.toLink() },
                    startAlbum = albumsMapper.map(startAlbum),
                    regLink = startRemote.regLink ?: "",
                    startTimes = startTimesMapper.map(
                        beginningRegistry = "",
                        endRegistry = "",
                        beginningStart = startRemote.startDate,
                        endStart = ""
                    ),
                    startSeries = startRemote.series?.let {
                        StartItem.StartSeries.Value(
                            id = it.id,
                            name = it.name,
                            description = it.description,
                        )
                    } ?: StartItem.StartSeries.Empty,
                    startArchive = startRemote.archive?.takeIf { it.id > 0 }?.let {
                        StartItem.StartArchive(it.id, it.name, it.description)
                    },
                    distanceInfoNew = startRemote.distinctDistances.values.toList(),
                    kindOfSports = startRemote.kindOfSports?.map {
                        StartItem.KindOfSport(
                            id = it.id,
                            name = it.name
                        )
                    } ?: emptyList(),
                    sponsors = startRemote.sponsors?.map {
                        StartItem.Sponsor(
                            id = it.id,
                            name = it.name,
                            imageUrl = it.file.fullPath,
                            link = it.site
                        )
                    } ?: emptyList(),
                    distanceMapNew = startRemote.distances,
                    membersResults = startMemberResults,
                    startMembersUi = StartMembersNewToUiMapper().map(startMembers),
                    reviewState = comments.reviewSummary ?: StartItem.ReviewState.NoReviews,
                    regOnSite = startRemote.regOnSite ?: false,
                    conditionDetails = buildList {
                        val regulation = startRemote.regulation
                        val statement = startRemote.extractStatement
                        if (!regulation.isNullOrBlank())
                            add(StartItem.ConditionDetail.Regulation(regulation))
                        if (!statement.isNullOrBlank())
                            add(StartItem.ConditionDetail.Statement(statement))
                    }
                )
            }

            is StartRemoteOld -> {
                val data = startRemote.startData
                val place = data.coordinates.orEmpty().trim()
                val city = data.city?.name.orEmpty().trim()
                val hasCity = place.startsWith(city, ignoreCase = true) ||
                    listOf("г. ", "г.", "г ", "город ").any { place.contains(it + city, ignoreCase = true) }
                StartItem(
                    id = data.id,
                    title = data.name.trim(),
                    legacy = StartItem.Legacy(data.programSummary()),
                    startPlace = if (city.isBlank() || hasCity) place
                        else listOf(city, place).filter(String::isNotBlank).joinToString(),
                    image = data.posterLinkFile?.fullPath ?: "",
                    startStatus = StartItem.StartStatus(
                        code = data.startStatus.code,
                        name = data.startStatus.name
                    ),
                    startTime = timeMapper.mapStartCalendarDate(data.startDate, data.endDate),
                    startData = timeMapper.mapStartCalendarDate(data.startDate),
                    description = data.description ?: "",
                    paymentDisabled = data.paymentDisabled ?: false,
                    organizers = data.organizers,
                    commentsRemote = comments,
                    conditionFile = data.conditionFile?.fullPath?.trim()?.takeIf { it.isNotEmpty() }
                        ?.let { StartItem.ConditionFile.Base(it) } ?: StartItem.ConditionFile.Empty,
                    paymentType = data.paymentType ?: "",
                    result = data.results.mapNotNull { it.toProtocol() },
                    kindOfSports = data.kindOfSports?.map {
                        StartItem.KindOfSport(
                            id = it.id,
                            name = it.name
                        )
                    } ?: emptyList(),
                    usefulLinks = data.usefulLinks.orEmpty().mapNotNull { it.toLink() },
                    startAlbum = albumsMapper.map(startAlbum),
                    regLink = data.regLink ?: "",
                    startTimes = startTimesMapper.map(
                        beginningRegistry = data.registrationStartDate,
                        endRegistry = data.registrationEndDate,
                        beginningStart = data.startDate,
                        endStart = data.endDate
                    ),
                    distanceInfoNew = emptyList(),
                    startSeries = data.seriesId?.takeIf { it > 0 }?.let {
                        StartItem.StartSeries.Value(it, data.name, "")
                    } ?: StartItem.StartSeries.Empty,
                    startArchive = data.archiveId?.takeIf { it > 0 }?.let { StartItem.StartArchive(it, data.name, "") },
                    distanceMapNew = emptyList(),
                    membersResults = startMemberResults,
                    startMembersUi = mapLegacyMembers(legacyMembers),
                    sponsors = emptyList(),
                    conditionDetails = emptyList(),
                    reviewState = StartItem.ReviewState.NoReviews,
                    regOnSite = data.regOnSite ?: false,
                    // Historical slugs such as TBZ_2024 no longer resolve on the public site.
                    slug = ""
                )
            }
        }
    }

    override fun mapR1(startMemberResultsV1: List<StartMemberResultV1>): List<MemberResult> {
        return membersResultsMapper.mapV1(startMemberResultsV1)
    }

    override fun mapR2(startMembersResultsV2: List<StartMemberResultV2>): List<MemberResult> {
        return membersResultsMapper.mapV2(startMembersResultsV2)
    }


    override fun map(e: Exception): String = e.message.toString()

    override fun mapComments(startRemote: StartRemote, commentsRemote: List<Comment>?): StartItem.Comments {
        val current = startRemote as? StartRemoteNew
        return commentsMapper.map(commentsRemote.orEmpty()).copy(
            postingAvailable = current != null && commentsRemote != null,
            reviewCriteria = current?.reviewCriteria.orEmpty().filter { it.title.isNotBlank() }.map {
                StartReviewCriterion(it.title, it.description?.trim()?.takeIf(String::isNotEmpty))
            },
            reviewSummary = current?.let(reviewMapper::map),
        )
    }

    override fun mapLegacyMembers(members: List<StartMemberItem>) = membersMapper.map(members)
}

private fun RemoteResult.toProtocol(): StartItem.Result? {
    val url = file?.fullPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return StartItem.Result(id, name.trim().ifBlank { "Протокол" }, url)
}

private fun UsefulLinks.toLink(): StartItem.Result? {
    val target = url.trim().ifBlank { return null }
    return StartItem.Result(id, text.trim().ifBlank { target.substringAfter("://").substringBefore('/') }, target)
}
