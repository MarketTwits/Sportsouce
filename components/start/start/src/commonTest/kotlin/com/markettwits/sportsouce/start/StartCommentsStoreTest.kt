package com.markettwits.sportsouce.start

import com.arkivanov.decompose.DecomposeSettings
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.destroy
import com.markettwits.sportsouce.start.presentation.comments.component.StartCommentsComponentBase
import androidx.paging.PagingData
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core.decompose.componentScope
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.StateEventWithContentTriggered
import com.markettwits.sportsouce.start.domain.*
import com.markettwits.sportsouce.start.presentation.comments.store.*
import com.markettwits.sportsouce.start.presentation.comments.store.StartCommentsStore.Intent
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult
import com.markettwits.sportsouce.start.presentation.start.component.toCommentData
import com.markettwits.sportsouce.start.presentation.start.component.CommentMode
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.start.presentation.start.component.CommentUiState
import com.markettwits.sportsouce.start.root.RootStartScreenComponent.Config
import com.markettwits.sportsouce.start.root.openStartComments
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class StartCommentsStoreTest {
    @BeforeTest fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun cleanup() { Dispatchers.resetMain() }

    @Test fun failedSendKeepsDraftAndQuestionAndDuplicateTapsDoNotPostTwice() = runTest {
        val repo = FakeComments()
        val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create()
        try {
            store.accept(Intent.ApplyStartId(318))
            store.accept(Intent.OnCommentChanged("Черновик"))
            store.accept(Intent.OnQuestionChanged(true))
            store.accept(Intent.OnClickSendComment("  Вопрос  "))
            store.accept(Intent.OnClickSendComment(store.state.comment))
            assertTrue(store.state.isLoadingSendComment)
            assertEquals(1, repo.posts.size)
            assertEquals(Post(318, "Вопрос", 318, false, true), repo.posts.single())
            store.accept(Intent.OnCommentChanged("Не должен потеряться вопрос"))
            store.accept(Intent.OnQuestionChanged(false))
            repo.response.complete(CommentUiState.Error("Нет соединения")); runCurrent()
            assertFalse(store.state.isLoadingSendComment)
            assertEquals("  Вопрос  ", store.state.comment)
            assertTrue(store.state.isQuestion)
            assertEquals(0, store.state.sentCommentVersion)
            repo.response = CompletableDeferred()
            store.accept(Intent.OnClickSendComment(store.state.comment))
            repo.response.complete(CommentUiState.Success); runCurrent()
            assertEquals("", store.state.comment)
            assertFalse(store.state.isQuestion)
            assertEquals(1, store.state.sentCommentVersion)
            assertEquals(2, repo.loads)
        } finally { store.dispose() }
    }

    @Test fun repliesNeverSendQuestionFlagAndOrdinaryReplyDoesNotMarkQuestionAnswered() = runTest {
        val repo = FakeComments()
        val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create(
            CommentMode.Reply("Имя", 1, repo.rows.single().toCommentData())
        )
        try {
            store.accept(Intent.ApplyStartId(318))
            store.accept(Intent.OnQuestionChanged(true))
            assertIs<CommentMode.Reply>(store.state.mode)
            store.accept(Intent.OnCommentChanged("Ответ"))
            store.accept(Intent.OnClickSendComment("Ответ"))
            assertEquals(Post(318, "Ответ", 1, true, false), repo.posts.single())
            repo.response.complete(CommentUiState.Success); runCurrent()
            assertFalse(store.state.comments.rows.single().isAnswered)
            assertIs<CommentMode.Reply>(store.state.mode)
            assertEquals("", store.state.comment)
        } finally { store.dispose() }
    }

    @Test fun signedOutSendExplainsHowToContinueAndKeepsTheDraft() = runTest {
        val repo = FakeComments()
        val modes = listOf(
            CommentMode.Base to "Войдите в аккаунт, чтобы оставить комментарий.",
            CommentMode.Reply("Имя", 1, repo.rows.single().toCommentData()) to
                "Войдите в аккаунт, чтобы ответить на комментарий.",
        )
        for ((mode, expectedMessage) in modes) {
            repo.response = CompletableDeferred(CommentUiState.AuthorizationRequired)
            val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create(mode)
            try {
                store.accept(Intent.ApplyStartId(318))
                store.accept(Intent.OnCommentChanged("Мой текст"))
                store.accept(Intent.OnClickSendComment(store.state.comment))
                runCurrent()

                val event = assertIs<StateEventWithContentTriggered<*>>(store.state.event).content
                assertEquals(EventContent(false, expectedMessage), event)
                assertEquals("Мой текст", store.state.comment)
                assertFalse(store.state.isLoadingSendComment)
            } finally {
                store.dispose()
            }
        }
    }

    @Test fun filtersUseServerFlagsAndRefreshUpdatesUnansweredCountWithoutChangingFilter() = runTest {
        val repo = FakeComments()
        val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create()
        try {
            repo.rows += row(2, question = true, answered = true)
            repo.rows += row(3, review = true)
            repo.rows += row(4)
            store.accept(Intent.ApplyStartId(318))
            assertEquals(1, store.state.unansweredCount)
            store.accept(Intent.OnFilterChanged(StartCommentsFilter.Unanswered))
            assertEquals(listOf(1), store.state.visibleComments.map { it.id })
            repo.rows[0] = row(1, question = true, answered = true)
            store.accept(Intent.OnRefresh); runCurrent()
            assertEquals(0, store.state.unansweredCount)
            assertTrue(store.state.visibleComments.isEmpty())
            assertEquals(StartCommentsFilter.Unanswered, store.state.filter)
            store.accept(Intent.OnFilterChanged(StartCommentsFilter.Reviews))
            assertEquals(listOf(3), store.state.visibleComments.map { it.id })
            store.accept(Intent.OnFilterChanged(StartCommentsFilter.Answered))
            assertEquals(listOf(1, 2), store.state.visibleComments.map { it.id })
        } finally { store.dispose() }
    }

    @Test fun shortDraftIsNotPostedAndRefreshFailureAfterSendDoesNotRestoreAlreadySentDraft() = runTest {
        val repo = FakeComments()
        val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create()
        try {
            store.accept(Intent.ApplyStartId(318))
            for (draft in listOf(" \n ", " я ", " да ", "🙂🙂")) {
                store.accept(Intent.OnCommentChanged(draft))
                store.accept(Intent.OnClickSendComment(draft))
                assertEquals(draft, store.state.comment)
                assertFalse(store.state.isLoadingSendComment)
            }
            assertTrue(repo.posts.isEmpty())
            store.accept(Intent.OnCommentChanged("  Да!  "))
            store.accept(Intent.OnClickSendComment(store.state.comment))
            assertEquals(Post(318, "Да!", 318, false, false), repo.posts.single())
            repo.failRead = true
            repo.response.complete(CommentUiState.Success); runCurrent()
            assertEquals("", store.state.comment)
            assertNotNull(store.state.error)
            assertEquals(1, store.state.comments.rows.size)
            assertFalse(store.state.isLoadingComments)
            assertFalse(store.state.isLoadingSendComment)
        } finally { store.dispose() }
    }

    @Test fun viewingRepliesAndWritingAReplyCarryDifferentFocusIntentsThroughTheComponent() = runTest {
        val lifecycle = LifecycleRegistry()
        val modes = mutableListOf<CommentMode.Reply>()
        val component = StartCommentsComponentBase(DefaultComponentContext(lifecycle),
            StartCommentsStoreFactory(DefaultStoreFactory(), FakeComments()), startId = 318,
            onNavigateToReplies = modes::add)
        try {
            lifecycle.resume(); runCurrent()
            component.obtainEvent(Intent.OnClickShowReplies(1)); runCurrent()
            component.obtainEvent(Intent.OnClickReply("Имя", 1)); runCurrent()
            assertEquals(listOf(false, true), modes.map { it.focusEditor })
            assertEquals(listOf(1, 1), modes.map { it.messageId })
            assertEquals(modes[0].parentComment, modes[1].parentComment)
        } finally { lifecycle.destroy(); runCurrent() }
    }

    @Test
    fun openingAThreadPreloadsTheListAndReturningUsesTheSameRequestOrLoadedRows() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val decomposeSettings = DecomposeSettings.settings
        // The test scheduler provides Main without a platform UI thread.
        DecomposeSettings.settings = decomposeSettings.copy(mainThreadCheckEnabled = false)
        try {
            for (returnBeforeLoad in listOf(false, true)) {
                val lifecycle = LifecycleRegistry().apply { resume() }
                val root = DefaultComponentContext(lifecycle)
                val initialLoad = CompletableDeferred<Unit>()
                val repo = FakeComments().apply { readGate = initialLoad }
                val factory = StartCommentsStoreFactory(DefaultStoreFactory(), repo, preloadScope = root.componentScope)
                val navigation = StackNavigation<Config>()
                val stack = root.childStack(
                    source = navigation,
                    serializer = null,
                    initialConfiguration = Config.Start(StartScreenInput.Id(318)),
                    childFactory = { config, context ->
                        when (config) {
                            is Config.StartComments -> StartCommentsComponentBase(
                                context, factory, startId = config.startId, mode = config.mode,
                            )
                            else -> config
                        }
                    },
                )

                try {
                    navigation.openStartComments(318, CommentMode.Reply(
                        "Автор", 1, repo.rows.single().toCommentData(), focusEditor = false,
                    ))
                    runCurrent()
                    val list = assertIs<StartCommentsComponentBase>(stack.value.backStack.last().instance)
                    val replies = assertIs<StartCommentsComponentBase>(stack.value.active.instance)
                    assertIs<CommentMode.Base>(list.state.value.mode)
                    assertIs<CommentMode.Reply>(replies.state.value.mode)
                    assertEquals(1, repo.loads)
                    assertTrue(list.state.value.isLoadingComments)

                    if (returnBeforeLoad) {
                        navigation.pop()
                        runCurrent()
                        assertEquals(1, repo.loads, "Returning early must keep the original preload running")
                        initialLoad.complete(Unit)
                        runCurrent()
                    } else {
                        initialLoad.complete(Unit)
                        runCurrent()
                        val preloadedRows = repo.rows.toList()
                        assertEquals(preloadedRows, list.state.value.comments.rows)
                        assertEquals(list.state.value.comments, replies.state.value.comments)

                        val refresh = CompletableDeferred<Unit>()
                        repo.readGate = refresh
                        repo.rows += row(2)
                        navigation.pop()
                        runCurrent()
                        assertEquals(2, repo.loads)
                        assertEquals(preloadedRows, list.state.value.comments.rows)
                        assertFalse(list.state.value.isLoadingComments, "Returning must show the preloaded list during refresh")
                        refresh.complete(Unit)
                        runCurrent()
                    }

                    assertSame(list, stack.value.active.instance)
                    assertEquals(repo.rows, list.state.value.comments.rows)
                    assertFalse(list.state.value.isLoadingComments)
                } finally {
                    lifecycle.destroy()
                    runCurrent()
                }
            }
        } finally {
            DecomposeSettings.settings = decomposeSettings
        }
    }

    @Test fun createsReviewWithAllExplicitScoresAndPrefillsOnlyTheAuthorsReviewForEditing() = runTest {
        val repo = FakeComments().apply {
            authorId = 42
            criteria = listOf(StartReviewCriterion("Трасса"), StartReviewCriterion("Организация"))
            rows += row(9, review = true).copy(personId = "7")
        }
        val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create()
        try {
            store.accept(Intent.ApplyStartId(315))
            store.accept(Intent.OnCommentChanged("Черновик обычного комментария"))
            store.accept(Intent.OpenReview)
            assertFalse(store.state.reviewDraft!!.isEditing)
            assertEquals(listOf(null, null), store.state.reviewDraft!!.scores)
            store.accept(Intent.RateReviewCriterion(0, 6))
            store.accept(Intent.RateReviewCriterion(1, 0))
            store.accept(Intent.ChangeReviewText("Развёрнутый отзыв участника"))
            store.accept(Intent.SaveReview)
            assertTrue(repo.savedReviews.isEmpty())
            store.accept(Intent.RateReviewCriterion(1, 8))
            store.accept(Intent.ChangeReviewText(" коротко "))
            store.accept(Intent.SaveReview)
            assertTrue(repo.savedReviews.isEmpty())
            store.accept(Intent.ChangeReviewText("  Развёрнутый отзыв участника  "))
            store.accept(Intent.SaveReview)
            store.accept(Intent.SaveReview)
            store.accept(Intent.OnClickGoBack)
            assertTrue(store.state.isSavingReview)
            val saved = repo.savedReviews.single()
            assertEquals(ReviewPost(315, 42, "Развёрнутый отзыв участника",
                listOf(StartReviewGrade("Трасса", 6), StartReviewGrade("Организация", 8))), saved)

            repo.rows += row(10, review = true).copy(personId = "42", comment = saved.text,
                reviewCriteria = saved.scores.map { ReviewCriterionScore(it.title, it.score.toDouble()) })
            repo.reviewResponse.complete(CommentUiState.Success); runCurrent()
            assertNull(store.state.reviewDraft)
            assertEquals(StartCommentsFilter.Reviews, store.state.filter)
            assertEquals("Черновик обычного комментария", store.state.comment)

            repo.reviewResponse = CompletableDeferred()
            store.accept(Intent.OpenReview)
            val edit = assertNotNull(store.state.reviewDraft)
            assertEquals(10, edit.reviewId)
            assertEquals(saved.text, edit.text)
            assertEquals(listOf(6, 8), edit.scores)
            store.accept(Intent.RateReviewCriterion(0, 7))
            store.accept(Intent.SaveReview)
            assertEquals(listOf(StartReviewGrade("Трасса", 7), StartReviewGrade("Организация", 8)), repo.savedReviews.last().scores)
            repo.reviewResponse.complete(CommentUiState.Success); runCurrent()
            assertEquals(EventContent(true, "Отзыв обновлён"),
                assertIs<StateEventWithContentTriggered<*>>(store.state.event).content)
        } finally { store.dispose() }
    }

    @Test fun changedCriteriaAndServerRejectionDoNotLoseAnEditedDraft() = runTest {
        val repo = FakeComments().apply {
            authorId = 1
            criteria = listOf(StartReviewCriterion("Трасса"), StartReviewCriterion("Место"))
            rows += row(3, review = true).copy(
                reviewCriteria = listOf(ReviewCriterionScore("Трасса", 6.0), ReviewCriterionScore("Место", 5.0)),
            )
        }
        val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create()
        try {
            store.accept(Intent.ApplyStartId(315))
            store.accept(Intent.OpenReview)
            store.accept(Intent.ChangeReviewText("Описание впечатлений от старта"))
            store.accept(Intent.ChangeReviewText("а".repeat(MAX_REVIEW_TEXT_LENGTH + 1)))
            repo.criteria = listOf(StartReviewCriterion("Команда"), StartReviewCriterion("Трасса"))
            store.accept(Intent.OnRefresh); runCurrent()
            val draft = assertNotNull(store.state.reviewDraft)
            assertEquals("Описание впечатлений от старта", draft.text)
            assertEquals(listOf(null, 6), draft.scores)
            assertFalse(store.state.canSaveReview)
            store.accept(Intent.RateReviewCriterion(0, 9))
            store.accept(Intent.SaveReview)
            repo.reviewResponse.complete(CommentUiState.Error("Организатор закрыл отзывы")); runCurrent()
            assertEquals("Организатор закрыл отзывы", store.state.reviewError)
            assertEquals(draft.text, store.state.reviewDraft?.text)
            assertEquals(listOf(9, 6), store.state.reviewDraft?.scores)
            repo.authorId = 2
            store.accept(Intent.OnRefresh); runCurrent()
            assertFalse(store.state.canSaveReview)
            store.accept(Intent.SaveReview)
            assertEquals(1, repo.savedReviews.size)
        } finally { store.dispose() }
    }

    @Test fun readOnlyStartsAndStartsWithoutCriteriaAreHandledIndependently() = runTest {
        val repo = FakeComments().apply {
            authorId = 1
            postingAvailable = false
            criteria = listOf(StartReviewCriterion("Трасса"))
        }
        val store = StartCommentsStoreFactory(DefaultStoreFactory(), repo).create()
        try {
            store.accept(Intent.ApplyStartId(315))
            store.accept(Intent.OpenReview)
            store.accept(Intent.OnClickSendComment("Текст комментария"))
            assertNull(store.state.reviewDraft)
            assertTrue(repo.posts.isEmpty())
            assertTrue(repo.rows.isNotEmpty())

            repo.postingAvailable = true
            repo.criteria = emptyList()
            store.accept(Intent.OnRefresh); runCurrent()
            store.accept(Intent.OpenReview)
            store.accept(Intent.OnClickSendComment("Текст комментария"))
            assertNull(store.state.reviewDraft)
            assertEquals(1, repo.posts.size)
        } finally { store.dispose() }
    }

    @Test fun guestsGoThroughTheExistingSignInFlowBeforeCreatingAReview() = runTest {
        val lifecycle = LifecycleRegistry()
        val repo = FakeComments().apply { criteria = listOf(StartReviewCriterion("Трасса")) }
        var signIns = 0
        val component = StartCommentsComponentBase(DefaultComponentContext(lifecycle),
            StartCommentsStoreFactory(DefaultStoreFactory(), repo), startId = 315, onSignIn = { signIns++ })
        try {
            lifecycle.resume(); runCurrent()
            component.obtainEvent(Intent.OpenReview); runCurrent()
            assertEquals(1, signIns)
            assertNull(component.state.value.reviewDraft)
            assertTrue(repo.savedReviews.isEmpty())

            repo.authorId = 42
            component.obtainEvent(Intent.OnRefresh); runCurrent()
            assertEquals(42, component.state.value.reviewDraft?.authorId)
        } finally { lifecycle.destroy(); runCurrent() }
    }

    private data class Post(val start: Int, val text: String, val parent: Int, val reply: Boolean, val question: Boolean)
    private data class ReviewPost(val start: Int, val author: Int, val text: String, val scores: List<StartReviewGrade>)
    private class FakeComments : StartRepository {
        override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
        override suspend fun refundRules(startId: Int): Result<StartRefundRules> = error("unused")
        var response = CompletableDeferred<CommentUiState>()
        val posts = mutableListOf<Post>()
        val rows = mutableListOf(row(1, question = true))
        var loads = 0
        var readGate: CompletableDeferred<Unit>? = null
        var failRead = false
        var postingAvailable = true
        var authorId: Int? = null
        var criteria = emptyList<StartReviewCriterion>()
        var reviewResponse = CompletableDeferred<CommentUiState>()
        val savedReviews = mutableListOf<ReviewPost>()
        override suspend fun startComments(startId: Int): Result<StartItem.Comments> {
            loads++
            readGate?.await()
            return if (failRead) Result.failure(IllegalStateException("offline")) else Result.success(
                StartItem.Comments(rows.size, rows.toList(), postingAvailable = postingAvailable, reviewCriteria = criteria)
            )
        }
        override suspend fun currentReviewAuthorId(): Int? = authorId
        override suspend fun saveReview(startId: Int, authorId: Int, comment: String, scores: List<StartReviewGrade>): CommentUiState {
            savedReviews += ReviewPost(startId, authorId, comment, scores)
            return reviewResponse.await()
        }
        override suspend fun writeComment(startId: Int, comment: String, id: Int, subComment: Boolean, isQuestion: Boolean): CommentUiState {
            posts += Post(startId, comment, id, subComment, isQuestion)
            return response.await()
        }
        override val favoritesFlow = MutableStateFlow<List<StartsListItem>>(emptyList())
        override val recentStartsFlow = MutableStateFlow<List<StartsListItem>>(emptyList())
        override suspend fun start(startId: String, relaunch: Boolean): Result<StartItem> = error("unused")
        override suspend fun refreshFavorites(): Result<List<StartsListItem>> = error("unused")
        override suspend fun startAddToFavorite(startItem: StartItem): Result<Boolean> = error("unused")
        override suspend fun startRemoveFromFavorites(startItem: StartItem): Result<Boolean> = error("unused")
        override suspend fun isStartInFavorite(startId: String): Result<Boolean> = error("unused")
        override suspend fun startMembersResult(startId: Int, maxResultCount: Int): List<MemberResult> = error("unused")
        override suspend fun startsRecommended(startId: Int): Result<List<StartsListItem>> = error("unused")
        override suspend fun startsArchive(archiveId: Int): Result<List<StartsListItem>> = error("unused")
        override suspend fun startsSeries(seriesId: Int): Result<List<StartsListItem>> = error("unused")
        override suspend fun legacyMembers(startId: Int): Result<List<StartMembersUi.Single>> = error("unused")
        override suspend fun membersFilters(startId: Int): Result<FiltersRemote> = error("unused")
        override fun pagingMembers(startId: Int, params: StartMembersPagingParams): Flow<PagingData<Pair<StartMembersUi, Int>>> = error("unused")
        override fun pagingMembersResults(startId: Int, params: StartMembersResultsPagingParams): Flow<PagingData<Pair<MemberResult, Int>>> = error("unused")
    }
    companion object {
        fun row(id: Int, question: Boolean = false, answered: Boolean = false, review: Boolean = false) = StartItem.Comments.Row(
            id = id, comment = "Комментарий", countSub = 0, createdAt = "24 октября 2026", updatedAt = "24 октября 2026", personId = "1",
            replies = emptyList(), user = StartItem.Comments.User(1, "Имя", null, "Фамилия"),
            isQuestion = question, isAnswered = answered, isReview = review,
        )
    }
}
