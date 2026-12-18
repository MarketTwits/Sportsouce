package com.markettwits.sportsouce.start.data.start

import com.markettwits.sportsouce.starts.common.domain.StartStatus
import com.markettwits.sportsouce.profile.results.domain.MyResult
import com.markettwits.sportsouce.start.presentation.result.model.*
import com.markettwits.sportsouce.profile.results.domain.MyResultsRepository
import com.markettwits.sportsouce.profile.results.domain.resultDate
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.flatMap
import androidx.paging.map
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core.log.LogTagProvider
import com.markettwits.core.log.errorLog
import com.markettwits.core.log.infoLog
import com.markettwits.core_ui.items.extensions.retryRunCatchingAsync
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.auth.service.api.requiresSignIn
import com.markettwits.sportsouce.start.cloud.api.start.SportSauceStartApi
import com.markettwits.sportsouce.start.cloud.model.comments.request.StartCommentRequest
import com.markettwits.sportsouce.start.cloud.model.comments.request.StartReviewRequest
import com.markettwits.sportsouce.start.cloud.model.comments.request.StartSubCommentRequest
import com.markettwits.sportsouce.start.cloud.model.comments.response.Comment
import com.markettwits.sportsouce.start.cloud.model.members.StartMember
import com.markettwits.sportsouce.start.cloud.model.result.v2.StartMemberResultV2
import com.markettwits.sportsouce.start.cloud.model.start.StartRemote
import com.markettwits.sportsouce.start.cloud.model.start.StartRemoteNew
import com.markettwits.sportsouce.start.cloud.model.start.StartRemoteOld
import com.markettwits.sportsouce.start.data.start.mapper.members.StartMembersNewToUiMapper
import com.markettwits.sportsouce.start.data.start.mapper.start.StartRemoteToUiMapper
import com.markettwits.sportsouce.start.domain.*
import com.markettwits.sportsouce.start.data.start.mapper.toDomain
import com.markettwits.sportsouce.start.domain.mapper.StartItemToStartsListItemMapper
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult
import com.markettwits.sportsouce.start.presentation.start.component.CommentUiState
import com.markettwits.sportsouce.starts.common.domain.SportSauceStartsApi
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.favorites.domain.StartFavoritesRepository
import com.markettwits.sportsouce.starts.recent.domain.StartRecentRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import com.markettwits.sportsouce.start.cloud.model.filters.FiltersRemote as CloudFiltersRemote

internal class StartRepositoryBase(
    private val startService: SportSauceStartApi,
    private val authService: AuthDataSource,
    private val startMapper: StartRemoteToUiMapper,
    private val startsService: SportSauceStartsApi,
    private val cache: StartMemoryCache,
    private val history: MyResultsRepository,
    private val favoritesRepository: StartFavoritesRepository,
    private val recentRepository: StartRecentRepository,
) : StartRepository, LogTagProvider {

    override val tag: String = "StartRepository"

    // Delegate favorites flow to favorites repository
    override val favoritesFlow = favoritesRepository.favorites
    override val recentStartsFlow = recentRepository.recentStarts

    // Helper extension to extract ID from StartRemote implementations
    private val StartRemote.id: Int
        get() = when (this) {
            is StartRemoteNew -> this.id
            is StartRemoteOld -> this.startData.id
        }

    override suspend fun start(
        startId: String,
        relaunch: Boolean
    ): Result<StartItem> {
        val numericId = startId.toIntOrNull()

        val result = if (numericId != null) {
            if (relaunch) {
                launches(startId)
            } else {
                retryRunCatchingAsync(times = 2, interval = 2000L) {
                    cache.get(numericId)
                }.getOrNull() ?: launches(startId)
            }
        } else {
            launches(startId)
        }

        result.onSuccess { startItem ->
            recentRepository.add(StartItemToStartsListItemMapper.map(startItem))
        }

        return result
    }

    override suspend fun refreshFavorites(): Result<List<StartsListItem>> {
        return favoritesRepository.refresh()
    }

    override suspend fun startAddToFavorite(startItem: StartItem): Result<Boolean> = runCatching {
        val startsListItem = StartItemToStartsListItemMapper.map(startItem)
        favoritesRepository.add(startsListItem)
        true
    }

    override suspend fun startRemoveFromFavorites(startItem: StartItem): Result<Boolean> = runCatching {
        val startsListItem = StartItemToStartsListItemMapper.map(startItem)
        favoritesRepository.remove(startsListItem)
        false
    }

    override suspend fun isStartInFavorite(startId: String): Result<Boolean> = runCatching {
        val numericStartId = startId.toIntOrNull() ?: startService.start(startId).id
        favoritesRepository.isStartInFavorite(numericStartId).getOrThrow()
    }

    override suspend fun raceEvent(startId: Int): RaceEvent {
        cache.get(startId)?.getOrNull()?.let { return RaceEvent(it.title, it.startData, it.image) }
        return when (val event = startService.start(startId.toString())) {
            is StartRemoteNew -> RaceEvent(event.name, resultDate(event.startDate), event.posterLinkFile?.fullPath.orEmpty())
            is StartRemoteOld -> with(event.startData) { RaceEvent(name, resultDate(startDate), posterLinkFile?.fullPath.orEmpty()) }
        }
    }

    override suspend fun personalProtocol(startId: Int): PersonalProtocol {
        val userId = authService.cachedUserId().getOrNull() ?: return PersonalProtocol()
        val surname = authService.sharedUser().getOrNull()?.surname.orEmpty()
        val mine = runCatching {
            var offset = 0
            val matches = mutableListOf<MyResult>()
            do {
                val page = history.feed(offset, 50)
                if (page.rows.isEmpty()) break
                page.rows.filterTo(matches) { it.startId == startId && it.kind == "result" }
                offset += page.rows.size
            } while (offset < page.count && matches.isEmpty())
            matches
        }.onFailure { if (it is CancellationException) throw it }.getOrNull().orEmpty()
        val categories = if (mine.isEmpty()) emptyList() else runCatching {
            history.summary().categories
        }.onFailure { if (it is CancellationException) throw it }.getOrNull().orEmpty()
        if (authService.cachedUserId().getOrNull() != userId) return PersonalProtocol()
        return PersonalProtocol(surname, mine, categories)
    }

    override suspend fun startMembersResult(startId: Int, maxResultCount: Int): List<MemberResult> =
        loadProtocol(startId, maxResultCount, allowLegacy = true)

    private suspend fun loadProtocol(startId: Int, maxResultCount: Int, allowLegacy: Boolean): List<MemberResult> {
        return runCatching {
            val response = startService.membersResultsAnalyze(
                startId = startId,
                page = 1,
                maxResultCount = maxResultCount
            )
            if (allowLegacy && response.count == 0 && response.rows.isEmpty()) {
                legacyProtocol(startId, maxResultCount)
            } else {
                startMapper.mapR2(response.rows).rankedProtocol(startId, response.count)
            }
        }.onFailure {
            if (it is CancellationException) throw it
            errorLog { "Fail to fetch start members result ${it.message}" }
        }.onSuccess {
            if (it.isEmpty()) {
                errorLog { "Start members result is empty" }
            } else {
                infoLog { "Start members result is not empty, count: ${it.size}" }
            }
        }.getOrDefault(emptyList())
    }


    override suspend fun startComments(startId: Int): Result<StartItem.Comments> =
        retryRunCatchingAsync {
            val comments = coroutineScope {
                val start = async { startService.start(startId.toString()) }
                val rows = async { discussionComments(startId) }
                startMapper.mapComments(start.await(), rows.await())
            }
            cache.get(startId)?.getOrNull()?.let { cached ->
                cache.set(key = startId, value = Result.success(cached.copy(
                    commentsRemote = comments, reviewState = comments.reviewSummary ?: cached.reviewState,
                )))
            }
            comments
        }

    override suspend fun startsRecommended(startId: Int): Result<List<StartsListItem>> =
        runCatching {
            startsService.fetchActualStarts()
                .filter { it.id != startId }
                .shuffled()
        }.onFailure { if (it is CancellationException) throw it }

    override suspend fun startsSeries(seriesId: Int): Result<List<StartsListItem>> = runCatching {
        startsService.fetchRelatedStarts(seriesId)
    }

    override suspend fun participantInfo(startId: Int): Result<StartParticipantInfo> = runCatching {
        val response = startService.participantInfo(startId)
        require(response.startId == startId)
        response.toDomain()
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun refundRules(startId: Int): Result<StartRefundRules> = runCatching {
        val response = startService.refundRules(startId)
        require(response.startId == startId)
        response.toDomain()
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun startsArchive(archiveId: Int): Result<List<StartsListItem>> = runCatching {
        startsService.fetchArchiveStarts(archiveId)
    }

    private suspend fun launches(startId: String): Result<StartItem> = runCatching {
        val result = withContext(Dispatchers.Default) {
            val startData = startService.start(startId)
            when (startData) {
                is StartRemoteOld -> loadLegacy(startData)
                is StartRemoteNew -> {
                    val members = async { safeCallStartMembers(startData.id) }
                    val albums = async { startService.albums(startData.id) }
                    val comments = async { discussionComments(startData.id) }
                    val results = async {
                        loadProtocol(startData.id, 10_000, allowLegacy = startData.startStatus.code == StartStatus.ENDED.id)
                    }
                    startMapper.map(startData, members.await(), results.await(), albums.await(), comments.await())
                }
            }
        }
        if (result.legacy?.loadError == null) cache.set(key = result.id, value = Result.success(result))
        result
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun legacyProtocol(startId: Int, limit: Int): List<MemberResult> {
        val page = startService.membersResults(limit, startId)
        return startMapper.mapR1(page.rows).rankedProtocol(startId, page.count)
    }

    private suspend fun loadLegacy(start: StartRemoteOld): StartItem = coroutineScope {
        val id = start.startData.id
        val comments = async { archiveRequest { discussionComments(id) } }
        val albums = async { archiveRequest { startService.albums(id) } }
        val roster = async { archiveRequest { startService.legacyMembers(id) } }
        val protocol = async { archiveRequest { legacyProtocol(id, 10_000) } }
        val members = roster.await()
        val results = protocol.await()
        val item = startMapper.map(
            startRemote = start,
            startMembers = emptyList(),
            legacyMembers = members.getOrNull().orEmpty(),
            startMemberResults = results.getOrNull().orEmpty(),
            startAlbum = albums.await().getOrNull().orEmpty(),
            commentsRemote = comments.await().getOrNull(),
        )
        item.copy(legacy = item.legacy?.copy(loadError = members.exceptionOrNull() ?: results.exceptionOrNull()))
    }

    private suspend fun <T> archiveRequest(block: suspend () -> T): Result<T> =
        runCatching { block() }.onFailure { if (it is CancellationException) throw it }

    override suspend fun legacyMembers(startId: Int): Result<List<StartMembersUi.Single>> = archiveRequest {
        // After process recreation the navigation stack has only the ID and the schema.
        cache.get(startId)?.getOrNull()?.takeIf { it.legacy != null }?.startMembersUi
            ?.filterIsInstance<StartMembersUi.Single>()
            ?: withContext(Dispatchers.Default) { startMapper.mapLegacyMembers(startService.legacyMembers(startId)) }
    }

    private suspend fun discussionComments(startId: Int): List<Comment>? =
        try {
            startService.comments(startId)
        } catch (e: ClientRequestException) {
            when (e.response.status) {
                HttpStatusCode.Forbidden, HttpStatusCode.NotFound, HttpStatusCode.Gone -> null
                else -> throw e
            }
        }

    override suspend fun currentReviewAuthorId(): Int? =
        authService.cachedUserId().onFailure { if (it is CancellationException) throw it }
            .getOrNull()?.takeIf { it > 0 }

    override suspend fun saveReview(
        startId: Int,
        authorId: Int,
        comment: String,
        scores: List<StartReviewGrade>,
    ): CommentUiState = try {
        if (currentReviewAuthorId() != authorId) {
            CommentUiState.AuthorizationRequired
        } else {
            val token = authService.updateToken().getOrThrow()
            if (currentReviewAuthorId() != authorId) {
                CommentUiState.AuthorizationRequired
            } else {
                startService.saveReview(StartReviewRequest(
                    comment = comment,
                    startId = startId.toString(),
                    criteria = scores.map { StartReviewRequest.Criterion(it.title, it.score) },
                ), token)
                CommentUiState.Success
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e.requiresSignIn()) CommentUiState.AuthorizationRequired
        else CommentUiState.Error(e.mapToSauceError().mapToString())
    }

    override suspend fun writeComment(
        startId: Int,
        comment: String,
        id: Int,
        subComment: Boolean,
        isQuestion: Boolean,
    ): CommentUiState {
        return try {
            val token = authService.updateToken().getOrThrow()
            if (subComment)
                startService.writeSubComment(
                    subComment = StartSubCommentRequest(
                        comment = comment,
                        parentCommentId = id.toString(),
                        startId = startId.toString()
                    ),
                    token = token
                )
            else
                startService.writeComment(
                    startCommentRequest = StartCommentRequest(
                        comment = comment,
                        startId = startId.toString(),
                        isReview = false,
                        isQuestion = isQuestion
                    ),
                    token = token
                )
            CommentUiState.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.requiresSignIn()) CommentUiState.AuthorizationRequired
            else CommentUiState.Error(e.mapToSauceError().mapToString())
        }
    }

    private suspend fun safeCallStartMembers(startId: Int): List<StartMember> {
        return kotlin.runCatching {
            startService.membersFiltered(startId = startId, maxResultCount = 1000).rows
        }.fold(onSuccess = { it }
        ) {
            if (it is CancellationException) throw it
            errorLog(it) { "Fail to launch startMembers start id $startId" }
            emptyList()
        }
    }

    override suspend fun membersFilters(startId: Int): Result<FiltersRemote> =
        retryRunCatchingAsync {
            val cloudFilters = startService.filters(startId)
            mapToDomainFilters(cloudFilters)
        }

    override fun pagingMembers(
        startId: Int,
        params: StartMembersPagingParams,
    ): Flow<PagingData<Pair<StartMembersUi, Int>>> {
        val pagingConfig = PagingConfig(
            pageSize = START_MEMBERS_ITEMS_PAGE_SIZE,
            initialLoadSize = START_MEMBERS_ITEMS_PAGE_SIZE,
            prefetchDistance = START_MEMBERS_ITEMS_PAGE_SIZE / 2,
            enablePlaceholders = false,
            maxSize = Int.MAX_VALUE,
            jumpThreshold = Int.MIN_VALUE
        )
        val mapper = StartMembersNewToUiMapper()
        val pager = Pager(pagingConfig) {
            StartMembersPagingSource(startId, startService, params)
        }
        return pager.flow.map { pagingData ->
            pagingData.flatMap { (row, count) ->
                listOfNotNull(mapper.map(row)?.let { it to count })
            }
        }
    }

    override fun pagingMembersResults(
        startId: Int,
        params: StartMembersResultsPagingParams,
    ): Flow<PagingData<Pair<MemberResult, Int>>> {
        val pagingConfig = PagingConfig(
            pageSize = START_MEMBERS_RESULTS_PAGE_SIZE,
            initialLoadSize = START_MEMBERS_RESULTS_PAGE_SIZE,
            prefetchDistance = START_MEMBERS_RESULTS_PAGE_SIZE / 2,
            enablePlaceholders = false,
            maxSize = Int.MAX_VALUE,
            jumpThreshold = Int.MIN_VALUE
        )
        val pagingSource = StartMembersResultsPagingSource(
            startId = startId,
            startNetworkApi = startService,
            params = params
        )
        val pager: Pager<Int, StartMemberResultV2> = run {
            Pager(pagingConfig, null) { pagingSource }
        }
        return pager.flow.map { pagingData ->
            pagingData.map { item ->
                val memberResult = startMapper.mapR2(listOf(item)).first()
                Pair(memberResult.copy(startId = startId), pagingSource.getTotalCount())
            }
        }
    }

    private fun mapToDomainFilters(cloudFilters: CloudFiltersRemote): FiltersRemote {
        return FiltersRemote(
            cities = cloudFilters.cities.map { FilterItem(it.value, it.count) },
            distances = cloudFilters.distances.map { FilterItem(it.value, it.count, it.id) },
            genders = cloudFilters.genders.map { FilterItem(it.value, it.count) },
            groups = cloudFilters.groups.map { FilterItem(it.value, it.count, it.id) },
            teams = cloudFilters.teams.map { FilterItem(it.value, it.count) }
        )
    }
}
