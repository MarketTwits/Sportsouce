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
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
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
                    conditionFile = if (startRemote.conditionFile != null) {
                        StartItem.ConditionFile.Base(startRemote.conditionFile?.fullPath ?: "")
                    } else {
                        StartItem.ConditionFile.Empty
                    },
                    paymentType = startRemote.paymentType ?: "",
                    result = startRemote.results?.filter {
                        it.file != null
                    }?.map {
                        StartItem.Result(
                            id = it.id,
                            name = it.name,
                            url = it.file?.fullPath ?: ""
                        )
                    } ?: emptyList(),
                    usefulLinks = startRemote.usefulLinks?.map {
                        StartItem.Result(
                            id = it.id,
                            name = it.text,
                            url = it.url,
                        )
                    } ?: emptyList(),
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
                StartItem(
                    id = startRemote.startData.id,
                    title = startRemote.startData.name,
                    startPlace = startRemote.startData.coordinates ?: "",
                    image = startRemote.startData.posterLinkFile?.fullPath ?: "",
                    startStatus = StartItem.StartStatus(
                        code = startRemote.startData.startStatus.code,
                        name = startRemote.startData.startStatus.name
                    ),
                    startTime = timeMapper.mapStartCalendarDate(startRemote.startData.startDate, startRemote.startData.endDate),
                    startData = timeMapper.mapStartCalendarDate(startRemote.startData.startDate),
                    description = startRemote.startData.description ?: "",
                    paymentDisabled = startRemote.startData.paymentDisabled ?: false,
                    organizers = startRemote.startData.organizers,
                    commentsRemote = comments,
                    conditionFile = if (startRemote.startData.conditionFile != null) {
                        StartItem.ConditionFile.Base(
                            startRemote.startData.conditionFile?.fullPath ?: ""
                        )
                    } else {
                        StartItem.ConditionFile.Empty
                    },
                    paymentType = startRemote.startData.paymentType ?: "",
                    result = startRemote.startData.results.filter {
                        it.file != null
                    }.map {
                        StartItem.Result(
                            id = it.id,
                            name = it.name,
                            url = it.file?.fullPath ?: ""
                        )
                    },
                    kindOfSports = startRemote.startData.kindOfSports?.map {
                        StartItem.KindOfSport(
                            id = it.id,
                            name = it.name
                        )
                    } ?: emptyList(),
                    usefulLinks = startRemote.startData.usefulLinks?.map {
                        StartItem.Result(
                            id = it.id,
                            name = it.text,
                            url = it.url,
                        )
                    } ?: emptyList(),
                    startAlbum = albumsMapper.map(startAlbum),
                    regLink = startRemote.startData.regLink ?: "",
                    startTimes = startTimesMapper.map(
                        beginningRegistry = startRemote.startData.registrationStartDate,
                        endRegistry = startRemote.startData.registrationEndDate,
                        beginningStart = startRemote.startData.startDate,
                        endStart = startRemote.startData.endDate
                    ),
                    distanceInfoNew = emptyList(),
                    startSeries = StartItem.StartSeries.Empty,
                    distanceMapNew = emptyList(),
                    membersResults = startMemberResults,
                    startMembersUi = StartMembersNewToUiMapper().map(startMembers),
                    sponsors = emptyList(),
                    conditionDetails = emptyList(),
                    reviewState = StartItem.ReviewState.NoReviews,
                    regOnSite = startRemote.startData.regOnSite ?: false,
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

    override fun map(
        startMember: List<StartMemberItem>,
        paymentDisabled: Boolean,
    ): List<StartMembersUi> {
        return membersMapper.map(startMember, paymentDisabled)
    }

}
