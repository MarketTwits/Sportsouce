package com.markettwits.sportsouce.start.presentation.comments.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.StateEventWithContent
import com.markettwits.core_ui.items.event.consumed
import com.markettwits.core_ui.items.event.triggered
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.StartRepository
import com.markettwits.sportsouce.start.domain.CRITERIA_REVIEW_SCALE
import com.markettwits.sportsouce.start.domain.MAX_REVIEW_TEXT_LENGTH
import com.markettwits.sportsouce.start.presentation.comments.hasMinimumCommentLength
import com.markettwits.sportsouce.start.presentation.start.component.CommentMode
import com.markettwits.sportsouce.start.presentation.start.component.CommentUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext

enum class StartCommentsFilter {
    All, Unanswered, Reviews, Answered;

    fun matches(comment: StartItem.Comments.Row): Boolean = when (this) {
        All -> true
        Unanswered -> comment.isQuestion && !comment.isAnswered
        Reviews -> comment.isReview
        Answered -> comment.isQuestion && comment.isAnswered
    }
}

interface StartCommentsStore : Store<StartCommentsStore.Intent, StartCommentsStore.State, StartCommentsStore.Label> {
    sealed interface Intent {
        data class ApplyStartId(val startId: Int) : Intent
        data class OnClickReply(val replier: String, val commentId: Int) : Intent
        data object OnClickCloseReply : Intent
        data object OnConsumedEvent : Intent
        data class OnCommentChanged(val value: String) : Intent
        data class OnQuestionChanged(val value: Boolean) : Intent
        data class OnClickSendComment(val value: String) : Intent
        data object OnClickGoBack : Intent
        data class OnClickShowReplies(val commentId: Int) : Intent
        data object OnRefresh : Intent
        data object RefreshOnResume : Intent
        data class OnFilterChanged(val filter: StartCommentsFilter) : Intent
        data object OpenReview : Intent
        data class ChangeReviewText(val text: String) : Intent
        data class RateReviewCriterion(val index: Int, val score: Int) : Intent
        data object SaveReview : Intent
    }

    data class State(
        val startId: Int? = null,
        val comments: StartItem.Comments = StartItem.Comments(0, emptyList()),
        val mode: CommentMode = CommentMode.Base,
        val comment: String = "",
        val isQuestion: Boolean = false,
        val sentCommentVersion: Int = 0,
        val isLoadingComments: Boolean = false,
        val isLoadingSendComment: Boolean = false,
        val error: SauceError? = null,
        val event: StateEventWithContent<EventContent> = consumed(),
        val filter: StartCommentsFilter = StartCommentsFilter.All,
        val reviewAuthorId: Int? = null,
        val reviewDraft: StartReviewDraft? = null,
        val isSavingReview: Boolean = false,
        val reviewError: String? = null,
    ) {
        internal val visibleComments get() = comments.rows.filter(filter::matches)
        internal val unansweredCount get() = comments.rows.count(StartCommentsFilter.Unanswered::matches)
        internal val ownReview
            get() = reviewAuthorId?.toString()?.let { author ->
                comments.rows.filter { it.isReview && it.personId == author }.maxByOrNull { it.id }
            }
        internal val canOpenReview
            get() = mode is CommentMode.Base && comments.postingAvailable && comments.reviewCriteria.isNotEmpty() &&
                !isLoadingComments && !isLoadingSendComment && error == null
        internal val canSaveReview
            get() = canOpenReview && !isSavingReview && reviewDraft?.let {
                it.authorId == reviewAuthorId && it.reviewId == ownReview?.id &&
                    it.criteria == comments.reviewCriteria && it.hasValidText && it.grades() != null
            } == true
    }

    sealed interface Label {
        data object OnGoBack : Label
        data class OnNavigateToReplies(val commentId: Int, val focusEditor: Boolean = false) : Label
        data object OnSignIn : Label
    }
}

class StartCommentsStoreFactory(
    private val storeFactory: StoreFactory,
    private val service: StartRepository,
    private val preloadScope: CoroutineScope? = null,
) {
    private val initialLoads = mutableMapOf<Int, Deferred<Result<StartItem.Comments>>>()

    // Both destinations read the same list. Keep the first request alive when a thread is popped.
    private suspend fun loadInitialComments(startId: Int): Result<StartItem.Comments> {
        val scope = preloadScope ?: return service.startComments(startId)
        val request = initialLoads.getOrPut(startId) {
            scope.async(start = CoroutineStart.LAZY) {
                try {
                    service.startComments(startId)
                } finally {
                    initialLoads.remove(startId)
                }
            }
        }
        return request.await()
    }

    fun create(mode: CommentMode = CommentMode.Base): StartCommentsStore =
        object : StartCommentsStore, Store<StartCommentsStore.Intent, StartCommentsStore.State, StartCommentsStore.Label> by storeFactory.create(
            name = "CommentsStore",
            initialState = StartCommentsStore.State(
                mode = mode,
                comments = StartItem.Comments(0, emptyList(), postingAvailable = false),
            ),
            executorFactory = { ExecutorImpl() },
            reducer = ReducerImpl,
        ) {}

    private sealed interface Msg {
        data class StartId(val id: Int) : Msg
        data class Draft(val value: String) : Msg
        data class Question(val value: Boolean) : Msg
        data class Filter(val value: StartCommentsFilter) : Msg
        data class Event(val success: Boolean, val message: String) : Msg
        data object Consumed : Msg
        data object Loading : Msg
        data class Sending(val draft: String) : Msg
        data class Loaded(val comments: StartItem.Comments, val authorId: Int?) : Msg
        data class Error(val error: Throwable) : Msg
        data class ReviewDraftChanged(val draft: StartReviewDraft?) : Msg
        data object SavingReview : Msg
        data class ReviewSaved(val editing: Boolean) : Msg
        data class ReviewFailed(val message: String) : Msg
    }

    private inner class ExecutorImpl : CoroutineExecutor<StartCommentsStore.Intent, Unit, StartCommentsStore.State, Msg, StartCommentsStore.Label>() {
        private var loadJob: Job? = null
        private var hasLoadedComments = false
        private var openReviewAfterSignIn = false

        override fun executeIntent(intent: StartCommentsStore.Intent) {
            when (intent) {
                is StartCommentsStore.Intent.ApplyStartId -> {
                    if (state().startId != intent.startId) hasLoadedComments = false
                    dispatch(Msg.StartId(intent.startId))
                    load(intent.startId, initial = true)
                }
                is StartCommentsStore.Intent.OnCommentChanged -> if (!state().isLoadingSendComment) dispatch(Msg.Draft(intent.value))
                is StartCommentsStore.Intent.OnQuestionChanged -> if (!state().isLoadingSendComment) dispatch(Msg.Question(intent.value))
                is StartCommentsStore.Intent.OnFilterChanged -> dispatch(Msg.Filter(intent.filter))
                is StartCommentsStore.Intent.OnClickCloseReply -> if (!state().isLoadingSendComment) publish(StartCommentsStore.Label.OnGoBack)
                is StartCommentsStore.Intent.OnClickReply -> if (state().comments.postingAvailable && !state().isLoadingSendComment) {
                    state().comments.rows.find { it.id == intent.commentId }?.let {
                        publish(StartCommentsStore.Label.OnNavigateToReplies(it.id, focusEditor = true))
                    }
                }
                is StartCommentsStore.Intent.OnClickSendComment -> state().startId?.let {
                    val comment = intent.value.trim()
                    if (state().comments.postingAvailable && !state().isLoadingSendComment && state().reviewDraft == null &&
                        comment.hasMinimumCommentLength()
                    ) send(it, comment, draft = intent.value)
                }
                is StartCommentsStore.Intent.OnConsumedEvent -> dispatch(Msg.Consumed)
                is StartCommentsStore.Intent.OnClickGoBack -> {
                    if (state().reviewDraft == null) publish(StartCommentsStore.Label.OnGoBack)
                    else if (!state().isSavingReview) dispatch(Msg.ReviewDraftChanged(null))
                }
                is StartCommentsStore.Intent.OnClickShowReplies -> publish(StartCommentsStore.Label.OnNavigateToReplies(intent.commentId))
                is StartCommentsStore.Intent.OnRefresh -> state().startId?.let { load(it) }
                StartCommentsStore.Intent.RefreshOnResume -> if (loadJob?.isActive != true) {
                    state().startId?.let { load(it, showLoading = !hasLoadedComments) }
                }
                is StartCommentsStore.Intent.OpenReview -> openReview()
                is StartCommentsStore.Intent.ChangeReviewText -> editReview { draft ->
                    draft.copy(text = if (intent.text.length <= MAX_REVIEW_TEXT_LENGTH ||
                        intent.text.length < draft.text.length
                    ) intent.text else draft.text)
                }
                is StartCommentsStore.Intent.RateReviewCriterion -> editReview { draft ->
                    if (intent.index in draft.scores.indices && intent.score in 1..CRITERIA_REVIEW_SCALE) {
                        draft.copy(scores = draft.scores.toMutableList().apply { set(intent.index, intent.score) })
                    } else draft
                }
                is StartCommentsStore.Intent.SaveReview -> saveReview()
            }
        }

        private fun load(startId: Int, initial: Boolean = false, showLoading: Boolean = true) {
            loadJob?.cancel()
            if (showLoading) dispatch(Msg.Loading)
            loadJob = scope.launch {
                val result = if (initial) loadInitialComments(startId) else service.startComments(startId)
                val authorId = if (state().mode is CommentMode.Base) service.currentReviewAuthorId() else null
                currentCoroutineContext().ensureActive()
                result.onSuccess {
                    hasLoadedComments = true
                    dispatch(Msg.Loaded(it, authorId))
                    if (openReviewAfterSignIn) {
                        openReviewAfterSignIn = false
                        if (authorId != null) openReview()
                    }
                }
                    .onFailure { if (it !is CancellationException) dispatch(Msg.Error(it)) }
            }
        }

        private fun openReview() {
            val current = state()
            if (!current.canOpenReview || current.reviewDraft != null) return
            val authorId = current.reviewAuthorId
            if (authorId == null && !openReviewAfterSignIn) {
                openReviewAfterSignIn = true
                publish(StartCommentsStore.Label.OnSignIn)
            } else if (authorId != null) {
                dispatch(Msg.ReviewDraftChanged(StartReviewDraft.create(
                    authorId, current.comments.reviewCriteria, current.ownReview,
                )))
            }
        }

        private fun editReview(update: (StartReviewDraft) -> StartReviewDraft) {
            val current = state()
            if (!current.isSavingReview) current.reviewDraft?.let {
                dispatch(Msg.ReviewDraftChanged(update(it)))
            }
        }

        private fun saveReview() {
            val current = state()
            if (!current.canSaveReview) return
            val startId = current.startId ?: return
            val draft = current.reviewDraft ?: return
            val grades = draft.grades() ?: return
            dispatch(Msg.SavingReview)
            scope.launch {
                val result = try {
                    service.saveReview(startId, draft.authorId, draft.text.trim(), grades)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    CommentUiState.Error(e.mapToSauceError().mapToString())
                }
                currentCoroutineContext().ensureActive()
                when (result) {
                    CommentUiState.Success -> {
                        dispatch(Msg.ReviewSaved(draft.isEditing))
                        load(startId)
                    }
                    CommentUiState.AuthorizationRequired -> {
                        dispatch(Msg.ReviewFailed("Войдите в аккаунт, чтобы сохранить отзыв."))
                        publish(StartCommentsStore.Label.OnSignIn)
                    }
                    is CommentUiState.Error -> dispatch(Msg.ReviewFailed(result.message))
                    CommentUiState.Loading -> dispatch(Msg.ReviewFailed("Не удалось сохранить отзыв. Попробуйте ещё раз."))
                }
            }
        }

        private fun send(startId: Int, comment: String, draft: String) {
            val mode = state().mode
            val question = state().isQuestion && mode is CommentMode.Base
            // The editor can submit before its last text change reaches the store.
            dispatch(Msg.Sending(draft))
            scope.launch {
                val result = try {
                    service.writeComment(
                        startId = startId,
                        comment = comment,
                        id = (mode as? CommentMode.Reply)?.messageId ?: startId,
                        subComment = mode is CommentMode.Reply,
                        isQuestion = question,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    CommentUiState.Error("Не удалось отправить комментарий. Попробуйте ещё раз.")
                }
                currentCoroutineContext().ensureActive()
                when (result) {
                    is CommentUiState.Success -> {
                        dispatch(Msg.Event(true, if (mode is CommentMode.Reply) "Ответ отправлен" else "Комментарий отправлен"))
                        // The server decides whether a reply is an administrator's answer.
                        load(startId)
                    }
                    is CommentUiState.AuthorizationRequired -> {
                        val message = if (mode is CommentMode.Reply) "Войдите в аккаунт, чтобы ответить на комментарий."
                        else "Войдите в аккаунт, чтобы оставить комментарий."
                        dispatch(Msg.Event(false, message))
                    }
                    is CommentUiState.Error -> dispatch(Msg.Event(false, result.message))
                    is CommentUiState.Loading -> dispatch(Msg.Event(false, "Не удалось отправить комментарий. Попробуйте ещё раз."))
                }
            }
        }
    }

    private object ReducerImpl : Reducer<StartCommentsStore.State, Msg> {
        override fun StartCommentsStore.State.reduce(msg: Msg): StartCommentsStore.State = when (msg) {
            is Msg.StartId -> copy(startId = msg.id)
            is Msg.Draft -> copy(comment = msg.value)
            is Msg.Question -> copy(isQuestion = msg.value)
            is Msg.Filter -> copy(filter = msg.value)
            is Msg.Loading -> copy(isLoadingComments = true, error = null)
            is Msg.Sending -> copy(comment = msg.draft, isLoadingSendComment = true)
            is Msg.Loaded -> copy(
                comments = msg.comments, reviewAuthorId = msg.authorId, isLoadingComments = false, error = null,
                reviewDraft = reviewDraft?.withCriteria(msg.comments.reviewCriteria),
            )
            is Msg.Error -> copy(error = msg.error.mapToSauceError(), isLoadingComments = false)
            is Msg.Consumed -> copy(event = consumed())
            is Msg.Event -> copy(
                event = triggered(EventContent(success = msg.success, message = msg.message)),
                isLoadingSendComment = false,
                comment = if (msg.success) "" else comment,
                isQuestion = if (msg.success) false else isQuestion,
                filter = if (msg.success && mode is CommentMode.Base) StartCommentsFilter.All else filter,
                sentCommentVersion = sentCommentVersion + if (msg.success) 1 else 0,
            )
            is Msg.ReviewDraftChanged -> copy(reviewDraft = msg.draft, reviewError = null)
            Msg.SavingReview -> copy(isSavingReview = true, reviewError = null)
            is Msg.ReviewSaved -> copy(
                isSavingReview = false, reviewDraft = null, reviewError = null, filter = StartCommentsFilter.Reviews,
                sentCommentVersion = sentCommentVersion + 1,
                event = triggered(EventContent(success = true, message = if (msg.editing) "Отзыв обновлён" else "Отзыв опубликован")),
            )
            is Msg.ReviewFailed -> copy(isSavingReview = false, reviewError = msg.message)
        }
    }
}
