package com.markettwits.sportsouce.start.presentation.start.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.IntentAction
import com.markettwits.core.errors.api.throwable.isNetworkConnectionError
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core.log.LogTagProvider
import com.markettwits.core.log.errorLog
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.StateEventWithContent
import com.markettwits.core_ui.items.event.consumed
import com.markettwits.core_ui.items.event.triggered
import com.markettwits.core_ui.items.extensions.isLooseUrl
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.auth.service.api.requiresSignIn
import com.markettwits.sportsouce.start.cloud.model.start.fields.Distance
import com.markettwits.sportsouce.start.cloud.model.start.fields.DistinctDistance
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.start.domain.StartRefundRules
import com.markettwits.sportsouce.start.domain.StartRepository
import com.markettwits.sportsouce.start.domain.mapper.StartsListItemToStartItemMapper
import com.markettwits.sportsouce.start.presentation.membres.models.MembersDistance
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult
import com.markettwits.sportsouce.start.presentation.start.component.StartFavoriteState
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore.*
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore.Label.*
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStoreFactory.Msg.TriggerEvent
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.domain.startWebsiteUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

interface StartScreenStore : Store<Intent, State, Label> {

    sealed interface Intent {
        data object RefreshComments : Intent
        data object RefreshFavorite : Intent
        data object OnClickBack : Intent
        data object OnClickRetry : Intent
        data object OnClickRegistration : Intent
        data object OnClickMembersResult : Intent
        data class OnClickFullAlbum(val album: StartItem.Album) : Intent
        data object OnConsumedEvent : Intent
        data object OnClickShare : Intent
        data class OnClickMembers(val distance: MembersDistance? = null) : Intent
        data class OnClickUrl(val url: String) : Intent
        data class OnClickPhone(val url: String) : Intent
        data class OnClickStartRecommended(val startId: StartsListItem) : Intent
        data class TriggerEvent(val message: String, val status: Boolean) : Intent
        data class OpenStartCommentsScreen(val mode: com.markettwits.sportsouce.start.presentation.start.component.CommentMode) :
            Intent

        data object OnClickArchive : Intent
        data object OnRetryRefundRules : Intent
        data object OnRetryParticipantInfo : Intent
        data object OnRetryArchive : Intent
        data object OnClickRelatedStarts : Intent
        data object OnClickFavorite : Intent
    }

    data class State(
        val isLoading: Boolean = false,
        val isPartialData: Boolean = false,
        val message: String = "",
        val error: Throwable? = null,
        val startItem: StartItem? = null,
        val startsRecommended: List<StartsListItem> = emptyList(),
        val startsSeries: List<StartsListItem> = emptyList(),
        val startsArchive: List<StartsListItem> = emptyList(),
        val archiveLoading: Boolean = false,
        val archiveError: Boolean = false,
        val refundRules: StartRefundRules? = null,
        val refundRulesLoading: Boolean = false,
        val refundRulesError: Boolean = false,
        val participantInfo: ParticipantInfoState = ParticipantInfoState(),
        val favoriteState: StartFavoriteState = StartFavoriteState.Loading(),
        val event: StateEventWithContent<EventContent> = consumed(),
    )

    data class ParticipantInfoState(
        val data: StartParticipantInfo? = null,
        val isLoading: Boolean = false,
        val loadFailed: Boolean = false,
    )

    sealed interface Label {
        data class OnClickArchive(val startId: Int, val starts: List<StartsListItem>) : Label
        data object OnClickBack : Label
        data class OnClickRelatedStarts(val startId: Int, val relatedStarts: List<StartsListItem>) : Label
        data class OnApplyStartId(val startId: Int) : Label
        data class OnClickMembers(val startId: Int, val isLegacy: Boolean, val distance: MembersDistance? = null) : Label
        data class OnClickMembersResult(val startId: Int, val members: List<MemberResult>) : Label
        data class OnClickStartRecommended(val start: StartsListItem) : Label
        data class OnClickFullAlbum(val images: List<String>, val albumId: Int) : Label
        data class OnClickDistanceNew(
            val startId: Int,
            val distanceInfo: List<DistinctDistance>,
            val mapDistance: List<Distance>,
            val paymentDisabled: Boolean,
            val paymentType: String,
            val startTitle: String,
            val isReReg: Boolean = false,
            val prevOrderId: Int?,
        ) : Label

        data class OnOpenStartCommentsScreen(
            val startId: Int,
            val mode: com.markettwits.sportsouce.start.presentation.start.component.CommentMode,
        ) : Label
    }
}

class StartScreenStoreFactory(
    private val storeFactory: StoreFactory,
    private val service: StartRepository,
    private val exceptionTracker: ExceptionTracker,
    private val intentAction: IntentAction,
) {
    fun create(input: StartScreenInput): StartScreenStore =
        object : StartScreenStore, Store<Intent, State, Label> by storeFactory.create(
            name = "StartScreenStore",
            initialState = State(),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = { ExecutorImpl(input, exceptionTracker, intentAction) },
            reducer = ReducerImpl
        ) {}

    private sealed interface Msg {
        data class CommentsUpdated(val comments: StartItem.Comments) : Msg
        data object Loading : Msg
        data object OnConsumedEvent : Msg
        data class TriggerEvent(val message: String, val status: Boolean) : Msg
        data class StartInfoSuccess(val data: StartItem) : Msg
        data class StartInfoFailed(val exception: Throwable) : Msg
        data class StartsRecommendedSuccess(val data: List<StartsListItem>) : Msg
        data class StartsSeriesSuccess(val data: List<StartsListItem>) : Msg
        data class ParticipantInfoUpdated(val startId: Int, val state: ParticipantInfoState) : Msg
        data object RefundRulesLoading : Msg
        data class RefundRulesLoaded(val data: StartRefundRules) : Msg
        data class RefundRulesFailed(val startId: Int) : Msg
        data object ArchiveLoading : Msg
        data class ArchiveLoaded(val archiveId: Int, val items: List<StartsListItem>, val failed: Boolean = false) : Msg
        data class SetPartialStartItem(val data: StartItem) : Msg
        data class StartFavoriteUpdated(val state: StartFavoriteState) : Msg
    }

    private inner class ExecutorImpl(
        private val startInput: StartScreenInput,
        private val exceptionTracker: ExceptionTracker,
        private val intentAction: IntentAction,
    ) : CoroutineExecutor<Intent, Unit, State, Msg, Label>(), LogTagProvider {

        override val tag: String = "StartScreenExecutorImpl"
        private var detailsJob: Job? = null
        private var archiveJob: Job? = null
        private var refundRulesJob: Job? = null
        private var participantInfoJob: Job? = null
        private var favoriteJob: Job? = null

        override fun executeIntent(intent: Intent) {
            when (intent) {
                is Intent.RefreshComments -> state().startItem?.id?.let { id ->
                    scope.launch {
                        service.startComments(id).onSuccess { dispatch(Msg.CommentsUpdated(it)) }
                    }
                }
                Intent.RefreshFavorite -> state().startItem?.id?.let(::getFavoriteStatus)
                is Intent.OnClickBack -> publish(OnClickBack)

                is Intent.OnClickMembers -> {
                    state().startItem?.let { startItem ->
                        publish(OnClickMembers(startItem.id, startItem.legacy != null, intent.distance))
                    }
                }

                is Intent.OnClickRetry -> launch(startInput, true)

                is Intent.OnClickFullAlbum -> {
                    val images = intent.album.photos.map { album ->
                        album.imageUrl
                    }
                    if (images.isNotEmpty()) {
                        publish(OnClickFullAlbum(images, intent.album.id))
                    }
                }

                is Intent.OnConsumedEvent -> dispatch(Msg.OnConsumedEvent)
                is Intent.TriggerEvent -> dispatch(TriggerEvent(intent.message, intent.status))
                is Intent.OnClickUrl -> intentAction.openWebPage(intent.url)
                is Intent.OnClickPhone -> intentAction.openPhone(intent.url)
                is Intent.OnClickRegistration -> {
                    val currentState = state()
                    if (currentState.isLoading || currentState.isPartialData || currentState.error != null) return
                    currentState.startItem?.takeIf { it.legacy == null }?.let { startItem ->
                        when {
                            startItem.isExternalLinkRegistration() -> {
                                intentAction.openWebPage(startItem.regLink)
                            }

                            startItem.isDistanceRegistration() -> {
                                publish(
                                    startItem.toOnClickDistanceNew(
                                        isReReg = false,
                                    )
                                )
                            }

                            else -> {
                                dispatch(TriggerEvent("Не удалось найти подходящий старт", false))
                                errorLog { "Can't registration with startItem Id:${startItem.id}" }
                            }
                        }
                    }
                }

                is Intent.OnClickMembersResult -> {
                    state().startItem?.let { startItem ->
                        publish(
                            OnClickMembersResult(
                                startItem.id,
                                startItem.membersResults
                            )
                        )
                    }
                }

                is Intent.OnClickStartRecommended -> publish(OnClickStartRecommended(intent.startId))

                is Intent.OnClickShare -> {
                    state().startItem?.let { item ->
                        intentAction.sharePlainText(startWebsiteUrl(item.id, item.slug))
                    }
                }

                is Intent.OpenStartCommentsScreen -> {
                    state().startItem?.let { startItem ->
                        publish(OnOpenStartCommentsScreen(startItem.id, intent.mode))
                    }
                }

                Intent.OnClickArchive -> {
                    val current = state()
                    val startId = current.startItem?.id
                    if (startId != null && current.startsArchive.isNotEmpty()) {
                        publish(OnClickArchive(startId, current.startsArchive))
                    }
                }
                Intent.OnRetryRefundRules -> if (refundRulesJob?.isActive != true) {
                    state().startItem?.takeUnless { state().isPartialData || it.legacy != null }?.id?.let(::getRefundRules)
                }
                Intent.OnRetryParticipantInfo -> if (participantInfoJob?.isActive != true) {
                    state().startItem?.takeUnless { state().isPartialData || it.legacy != null }?.id?.let(::getParticipantInfo)
                }
                Intent.OnRetryArchive -> if (!state().archiveLoading) getArchiveStarts(state().startItem?.startArchive)

                is Intent.OnClickRelatedStarts -> {
                    state().let { state ->
                        if (state.startsSeries.isNotEmpty() || state.startItem != null) {
                            publish(
                                OnClickRelatedStarts(
                                    state.startItem?.id ?: 0,
                                    state.startsSeries
                                )
                            )
                        }
                    }
                }

                Intent.OnClickFavorite -> onClickToFavorite()
            }
        }

        override fun executeAction(action: Unit) {
            // If input is StartsListItem, immediately show partial data
            if (startInput is StartScreenInput.Item) {
                val partialStartItem = StartsListItemToStartItemMapper.mapToPartialStartItem(startInput.item)
                dispatch(Msg.SetPartialStartItem(partialStartItem))
            }
            launch(startInput = startInput, false)
        }

        private fun launch(startInput: StartScreenInput, relaunch: Boolean) {
            val startIdString = when (startInput) {
                is StartScreenInput.Id -> startInput.startId.toString()
                is StartScreenInput.Slug -> startInput.slug
                is StartScreenInput.Item -> startInput.item.id.toString()
                is StartScreenInput.ReReg -> startInput.startId.toString()
            }
            val knownId = startIdString.toIntOrNull()
            detailsJob?.cancel()
            detailsJob = scope.launch {
                dispatch(Msg.Loading)
                if (knownId != null) launch { getRecommendedStarts(knownId) }
                val details = service.start(startIdString, relaunch)
                ensureActive()
                details.fold(
                    onFailure = { exception ->
                        if (exception is CancellationException) throw exception
                        if (!exception.isNetworkConnectionError()) {
                            exceptionTracker.setKey(Pair("startId", startInput.toString()))
                            exceptionTracker.reportException(exception, "StartScreenStore#launch")
                            errorLog { "Fail to fetch start ${exception.message}" }
                        }
                        dispatch(Msg.StartInfoFailed(exception))
                        state().startItem?.id?.let(::getFavoriteStatus)
                    },
                    onSuccess = { startItem ->
                        if (startItem.legacy == null) publish(OnApplyStartId(startItem.id))
                        dispatch(Msg.StartInfoSuccess(startItem))
                        if (knownId == null) launch { getRecommendedStarts(startItem.id) }
                        getFavoriteStatus(startItem.id)
                        getSeriesStarts(startItem.startSeries)
                        getArchiveStarts(startItem.startArchive)
                        if (startItem.legacy == null) {
                            handleReRegistrationIfNeeded(startInput, startItem)
                            getRefundRules(startItem.id)
                            getParticipantInfo(startItem.id)
                        }
                    }
                )
            }
        }

        private fun onClickToFavorite() {
            if (favoriteJob?.isActive == true) return
            val favorite = state().favoriteState as? StartFavoriteState.Default ?: return
            val item = state().startItem ?: return
            dispatch(Msg.StartFavoriteUpdated(StartFavoriteState.Loading(favorite.isFavorite)))
            favoriteJob = scope.launch {
                val result = if (favorite.isFavorite) service.startRemoveFromFavorites(item) else service.startAddToFavorite(item)
                result.onSuccess {
                    dispatch(Msg.StartFavoriteUpdated(StartFavoriteState.Default(it)))
                }.onFailure {
                    if (it is CancellationException) throw it
                    val needsSignIn = it.requiresSignIn()
                    dispatch(Msg.StartFavoriteUpdated(StartFavoriteState.Default(favorite.isFavorite && !needsSignIn)))
                    val message = when {
                        !needsSignIn -> it.mapToSauceError().mapToString()
                        favorite.isFavorite -> "Войдите в аккаунт, чтобы убрать старт из избранного."
                        else -> "Войдите в аккаунт, чтобы добавить старт в избранное."
                    }
                    dispatch(TriggerEvent(message, false))
                }
            }
        }

        private fun getFavoriteStatus(startId: Int) {
            if (favoriteJob?.isActive == true) return
            val previous = state().favoriteState.isFavorite
            dispatch(Msg.StartFavoriteUpdated(StartFavoriteState.Loading(previous)))
            favoriteJob = scope.launch {
                val actual = service.isStartInFavorite(startId.toString()).getOrElse {
                    if (it is CancellationException) throw it
                    previous && !it.requiresSignIn()
                }
                dispatch(Msg.StartFavoriteUpdated(StartFavoriteState.Default(actual)))
            }
        }

        private suspend fun getRecommendedStarts(startId: Int) {
            service.startsRecommended(startId).onSuccess {
                currentCoroutineContext().ensureActive()
                dispatch(Msg.StartsRecommendedSuccess(it))
            }
        }

        private fun getParticipantInfo(startId: Int) {
            participantInfoJob?.cancel()
            val previous = state().participantInfo
            dispatch(Msg.ParticipantInfoUpdated(startId, previous.copy(isLoading = true)))
            participantInfoJob = scope.launch {
                val result = service.participantInfo(startId)
                ensureActive()
                val infoState = result.fold(
                    onSuccess = { ParticipantInfoState(data = it) },
                    onFailure = {
                        if (it is CancellationException) throw it
                        previous.copy(isLoading = false, loadFailed = true)
                    },
                )
                dispatch(Msg.ParticipantInfoUpdated(startId, infoState))
            }
        }

        private fun getRefundRules(startId: Int) {
            refundRulesJob?.cancel()
            dispatch(Msg.RefundRulesLoading)
            refundRulesJob = scope.launch {
                service.refundRules(startId).fold(
                    onSuccess = { dispatch(Msg.RefundRulesLoaded(it)) },
                    onFailure = {
                        if (it is CancellationException) throw it
                        dispatch(Msg.RefundRulesFailed(startId))
                    },
                )
            }
        }

        private fun getArchiveStarts(archive: StartItem.StartArchive?) {
            archiveJob?.cancel()
            if (archive == null) return
            dispatch(Msg.ArchiveLoading)
            archiveJob = scope.launch {
                service.startsArchive(archive.id).fold(
                    onSuccess = { dispatch(Msg.ArchiveLoaded(archive.id, it)) },
                    onFailure = {
                        if (it is CancellationException) throw it
                        dispatch(Msg.ArchiveLoaded(archive.id, emptyList(), failed = true))
                    }
                )
            }
        }

        private fun getSeriesStarts(startSeries: StartItem.StartSeries) {
            if (startSeries is StartItem.StartSeries.Value)
                scope.launch {
                    service.startsSeries(startSeries.id).onSuccess {
                        dispatch(Msg.StartsSeriesSuccess(it))
                    }
                }
        }

        private fun handleReRegistrationIfNeeded(input: StartScreenInput, startItem: StartItem) {
            if (input is StartScreenInput.ReReg) {
                when {
                    startItem.isExternalLinkRegistration() -> {
                        dispatch(TriggerEvent("Регистрация доступна только через внешнюю ссылку", false))
                    }

                    startItem.isDistanceRegistration() -> {
                        publish(
                            startItem.toOnClickDistanceNew(
                                isReReg = true,
                                prevOrderId = input.orderId
                            )
                        )
                    }

                    else -> {
                        dispatch(TriggerEvent("Регистрация на данный старт закрыта", false))
                    }
                }
            } else {
                errorLog { "Input is not ReReg, it's: ${input::class.simpleName}" }
            }
        }
    }

    private fun StartItem.isExternalLinkRegistration(): Boolean {
        return regLink.trim().isNotEmpty() && !regOnSite && regLink.isLooseUrl()
    }

    private fun StartItem.isDistanceRegistration(): Boolean {
        return distanceInfoNew.isNotEmpty() && startStatus.code == 3
    }

    private fun StartItem.toOnClickDistanceNew(isReReg: Boolean, prevOrderId: Int? = null): OnClickDistanceNew =
        OnClickDistanceNew(
            startId = id,
            startTitle = title,
            distanceInfo = distanceInfoNew,
            paymentDisabled = paymentDisabled,
            paymentType = paymentType,
            mapDistance = distanceMapNew,
            isReReg = isReReg,
            prevOrderId = prevOrderId,
        )

    private object ReducerImpl : Reducer<State, Msg> {
        override fun State.reduce(msg: Msg): State = when (msg) {
            is Msg.CommentsUpdated -> copy(startItem = startItem?.let {
                it.copy(commentsRemote = msg.comments, reviewState = msg.comments.reviewSummary ?: it.reviewState)
            })
            is Msg.Loading -> copy(
                isLoading = true,
                error = null
            )

            is Msg.OnConsumedEvent -> copy(
                event = consumed()
            )

            // A failed refresh must not turn previously complete details into a preview.
            is Msg.StartInfoFailed -> copy(
                isLoading = false,
                error = msg.exception,
            )

            is Msg.StartInfoSuccess -> copy(
                startItem = msg.data,
                isLoading = false,
                error = null,
                isPartialData = false,
                startsArchive = if (startItem?.startArchive?.id == msg.data.startArchive?.id) startsArchive else emptyList(),
                archiveLoading = false,
                archiveError = false,
                refundRules = refundRules?.takeIf { it.startId == msg.data.id },
                refundRulesLoading = false,
                refundRulesError = false,
                participantInfo = if (startItem?.id == msg.data.id) participantInfo else ParticipantInfoState(),
            )

            is Msg.StartsRecommendedSuccess -> copy(
                startsRecommended = msg.data
            )

            is Msg.ParticipantInfoUpdated -> if (startItem?.id == msg.startId) copy(
                participantInfo = msg.state,
            ) else this

            Msg.RefundRulesLoading -> copy(refundRulesLoading = true, refundRulesError = false)
            is Msg.RefundRulesLoaded -> if (startItem?.id == msg.data.startId) copy(
                refundRules = msg.data, refundRulesLoading = false, refundRulesError = false,
            ) else this
            is Msg.RefundRulesFailed -> if (startItem?.id == msg.startId) copy(
                refundRulesLoading = false, refundRulesError = true,
            ) else this

            Msg.ArchiveLoading -> copy(archiveLoading = true, archiveError = false)
            is Msg.ArchiveLoaded -> if (startItem?.startArchive?.id == msg.archiveId) copy(
                startsArchive = msg.items, archiveLoading = false, archiveError = msg.failed
            ) else this

            is Msg.StartsSeriesSuccess -> copy(
                startsSeries = msg.data
            )

            is Msg.SetPartialStartItem -> copy(
                startItem = msg.data,
                isPartialData = true,
                error = null
            )

            is TriggerEvent -> copy(
                event = triggered(
                    EventContent(
                        success = msg.status,
                        message = msg.message
                    )
                )
            )

            is Msg.StartFavoriteUpdated -> copy(
                favoriteState = msg.state
            )
        }
    }
}
