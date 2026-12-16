package com.markettwits.sportsouce.start.presentation.comments.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.navigation.SauceActionFooter
import com.markettwits.core_ui.items.components.navigation.SauceComposerFooter
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceSkeletonRegion
import com.markettwits.core_ui.items.components.selection.SauceCheckboxRow
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.core_ui.items.event.EventEffect
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.domain.CRITERIA_REVIEW_SCALE
import com.markettwits.sportsouce.start.presentation.comments.component.StartCommentsComponent
import com.markettwits.sportsouce.start.presentation.comments.components.StartCommentCard
import com.markettwits.sportsouce.start.presentation.comments.components.StartReplyGroup
import com.markettwits.sportsouce.start.presentation.comments.components.replyGroups
import com.markettwits.sportsouce.start.presentation.comments.components.StartCommentSkeleton
import com.markettwits.sportsouce.start.presentation.comments.components.StartCommentTextField
import com.markettwits.sportsouce.start.presentation.comments.components.StartReviewEditor
import com.markettwits.sportsouce.start.presentation.comments.store.StartCommentsFilter
import com.markettwits.sportsouce.start.presentation.comments.store.StartCommentsStore
import com.markettwits.sportsouce.start.presentation.start.component.CommentMode
import com.markettwits.sportsouce.start.presentation.start.component.toCommentData
import com.markettwits.sportsouce.start.presentation.start.components.asRatingText

@Composable
fun StartCommentsScreen(component: StartCommentsComponent) {
    val state by component.state.collectAsState()
    // The previous screen's dock can still be visible during the route transition.
    CompositionLocalProvider(
        LocalNavigationViewport provides null,
        LocalScrollContentBottomPadding provides 0.dp,
    ) {
        Box(Modifier.fillMaxSize().recalculateWindowInsets()) {
            StartCommentsContent(state, component::obtainEvent)
        }
    }
}

@Composable
internal fun StartCommentsContent(state: StartCommentsStore.State, onIntent: (StartCommentsStore.Intent) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val keyboard = LocalSoftwareKeyboardController.current
    val reviewDraft = state.reviewDraft
    val showingReviews = state.mode is CommentMode.Base && state.filter == StartCommentsFilter.Reviews
    val showReviewAction = state.comments.postingAvailable && state.comments.reviewCriteria.isNotEmpty()
    val reviewError = state.reviewError ?: when {
        reviewDraft == null || state.isLoadingComments || state.isSavingReview -> null
        !state.canOpenReview -> "Сейчас сохранить отзыв нельзя. Вернитесь к отзывам и обновите список."
        reviewDraft.authorId != state.reviewAuthorId || reviewDraft.reviewId != state.ownReview?.id ->
            "Аккаунт или сохранённый отзыв изменился. Откройте форму заново."
        else -> null
    }
    val title = when {
        reviewDraft != null -> if (reviewDraft.isEditing) "Редактировать отзыв" else "Оставить отзыв"
        state.mode is CommentMode.Reply -> "Ответы"
        else -> "Комментарии"
    }
    LaunchedEffect(state.mode) {
        if ((state.mode as? CommentMode.Reply)?.focusEditor == false) keyboard?.hide()
    }
    LaunchedEffect(state.sentCommentVersion) {
        if (state.sentCommentVersion > 0) keyboard?.hide()
    }
    val floatingEditor = reviewDraft == null && !showingReviews && state.comments.postingAvailable
    SauceScaffold(
        topBar = {
            TopBarBase(title = title,
                goBack = { onIntent(StartCommentsStore.Intent.OnClickGoBack) })
        },
        snackbarHost = { SauceSnackbarHost(snackbar) },
        bottomBar = {
            if (floatingEditor) {
                SauceComposerFooter {
                    StartCommentTextField(
                        comment = state.comment,
                        onCommentChanged = { onIntent(StartCommentsStore.Intent.OnCommentChanged(it)) },
                        mode = state.mode,
                        isLoading = state.isLoadingSendComment,
                        onClickCloseReply = { onIntent(StartCommentsStore.Intent.OnClickCloseReply) },
                        sendComment = { onIntent(StartCommentsStore.Intent.OnClickSendComment(it)) },
                        header = if (state.mode is CommentMode.Base) {
                            {
                                SauceCheckboxRow(
                                    checked = state.isQuestion,
                                    enabled = !state.isLoadingSendComment,
                                    onCheckedChange = { onIntent(StartCommentsStore.Intent.OnQuestionChanged(it)) },
                                    label = {
                                        Text(
                                            "Нужен ответ администратора",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    },
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            } else if (reviewDraft != null || (showingReviews && showReviewAction)) {
                SauceActionFooter {
                    HorizontalDivider(color = SauceTheme.colors.border)
                    when {
                        reviewDraft != null -> Column(
                            Modifier.fillMaxWidth().padding(SauceSpacing.large),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        ) {
                            val average = reviewDraft.grades()?.map { it.score }?.average()
                            Text(
                                if (average != null) "Средняя оценка ${average.asRatingText()} из $CRITERIA_REVIEW_SCALE"
                                else "Оценено ${reviewDraft.scores.count { it != null }} из ${reviewDraft.criteria.size}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SauceTheme.colors.textSecondary,
                            )
                            reviewError?.let {
                                Text(
                                    it,
                                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SauceTheme.colors.danger.content,
                                )
                            }
                            SauceButton(
                                title = if (reviewDraft.isEditing) "Сохранить отзыв" else "Опубликовать отзыв",
                                onClick = { onIntent(StartCommentsStore.Intent.SaveReview) },
                                enabled = state.canSaveReview,
                                loading = state.isSavingReview,
                            )
                        }

                        showingReviews && showReviewAction -> ReviewAction(
                            state = state,
                            onIntent = onIntent,
                            modifier = Modifier.padding(SauceSpacing.large),
                        )
                    }
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        if (reviewDraft != null) {
            StartReviewEditor(
                draft = reviewDraft,
                enabled = !state.isSavingReview,
                modifier = modifier,
                onTextChanged = { onIntent(StartCommentsStore.Intent.ChangeReviewText(it)) },
                onScoreChanged = { index, score -> onIntent(StartCommentsStore.Intent.RateReviewCriterion(index, score)) },
            )
        } else if (state.error != null && state.comments.rows.isEmpty() && state.mode is CommentMode.Base) {
            state.error.SauceErrorScreen(modifier, onClickRetry = { onIntent(StartCommentsStore.Intent.OnRefresh) })
        } else {
            // Let the grid feed the glass while keeping the final row above the editor and IME.
            val direction = LocalLayoutDirection.current
            val body = if (floatingEditor) Modifier.fillMaxSize().padding(
                start = padding.calculateStartPadding(direction),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(direction),
            ) else modifier
            val editorHeight = if (floatingEditor) padding.calculateBottomPadding() else 0.dp
            PullToRefreshScreen(
                modifier = body,
                isRefreshing = state.isLoadingComments && state.comments.rows.isNotEmpty(),
                onRefresh = { onIntent(StartCommentsStore.Intent.OnRefresh) },
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val viewportWidth = maxWidth
                    val loading = state.isLoadingComments && state.comments.rows.isEmpty() && state.mode is CommentMode.Base
                    SauceSkeletonRegion(
                        active = loading,
                        contentDescription = "Загрузка комментариев",
                        requestKey = state.filter,
                    ) { reveal ->
                        SauceLazyVerticalGrid(
                            scrollToTop = true,
                            columns = GridCells.Adaptive(320.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = SauceSpacing.large, end = SauceSpacing.large,
                                top = SauceSpacing.large, bottom = SauceSpacing.large + editorHeight,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (state.mode is CommentMode.Base) {
                                item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                                    StartCommentsFilters(
                                        selected = state.filter,
                                        unansweredCount = state.unansweredCount,
                                        // Full-span grid items still exclude the grid's content padding.
                                        modifier = Modifier.requiredWidth(viewportWidth),
                                    ) {
                                        onIntent(StartCommentsStore.Intent.OnFilterChanged(it))
                                    }
                                }
                                if (state.filter == StartCommentsFilter.All && showReviewAction) {
                                    item(key = "write_review", span = { GridItemSpan(maxLineSpan) }) {
                                        ReviewAction(state, onIntent, variant = SauceButtonVariant.Soft)
                                    }
                                }
                            }
                            if (state.error != null) {
                                item(key = "refresh_error", span = { GridItemSpan(maxLineSpan) }) {
                                    state.error.SauceErrorNotice(
                                        title = "Не удалось обновить комментарии",
                                        onClickRetry = { onIntent(StartCommentsStore.Intent.OnRefresh) },
                                        compact = true,
                                    )
                                }
                            }
                            if (loading) {
                                if (reveal != null) items(8, key = { "loading-$it" }) {
                                    Box(reveal) { StartCommentSkeleton(state.comments.postingAvailable) }
                                }
                            } else when (val mode = state.mode) {
                                is CommentMode.Base -> {
                                    if (state.visibleComments.isEmpty()) {
                                        item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                                            SauceEmptyState(
                                                title = when (state.filter) {
                                                    StartCommentsFilter.All -> "Комментариев пока нет"
                                                    StartCommentsFilter.Unanswered -> "Нет вопросов без ответа"
                                                    StartCommentsFilter.Reviews -> "Отзывов пока нет"
                                                    StartCommentsFilter.Answered -> "Отвеченных вопросов пока нет"
                                                },
                                                description = if (state.filter == StartCommentsFilter.All && state.comments.postingAvailable) {
                                                    "Оставьте комментарий или задайте вопрос о старте"
                                                } else {
                                                    null
                                                },
                                                illustration = SauceEmptyIllustration.Messages,
                                                primaryAction = if (state.filter != StartCommentsFilter.All) {
                                                    SauceStateAction(
                                                        label = "Показать все",
                                                        onClick = { onIntent(StartCommentsStore.Intent.OnFilterChanged(StartCommentsFilter.All)) },
                                                    )
                                                } else {
                                                    null
                                                },
                                            )
                                        }
                                    }
                                    items(state.visibleComments, key = { "comment_${it.id}" }) { comment ->
                                        StartCommentCard(
                                            userImageUrl = comment.user.photo.orEmpty(),
                                            userName = "${comment.user.surname} ${comment.user.name}".trim(),
                                            commentCreateDate = comment.createdAt,
                                            message = comment.comment,
                                            isQuestion = comment.isQuestion,
                                            isAnswered = comment.isAnswered,
                                            isReview = comment.isReview,
                                            averageScore = comment.averageScore,
                                            reviewScale = comment.reviewScale,
                                            reviewCriteria = comment.reviewCriteria,
                                            replyAvailable = state.comments.postingAvailable,
                                            replies = comment.replies,
                                            actionsEnabled = !state.isLoadingSendComment,
                                            onClickReply = { onIntent(StartCommentsStore.Intent.OnClickReply(comment.user.name, comment.id)) },
                                            onClickShowReplies = { onIntent(StartCommentsStore.Intent.OnClickShowReplies(comment.id)) },
                                        )
                                    }
                                }
                                is CommentMode.Reply -> {
                                    val parent = state.comments.rows.find { it.id == mode.messageId }?.toCommentData() ?: mode.parentComment
                                    item(key = "parent", span = { GridItemSpan(maxLineSpan) }) {
                                        StartCommentCard(
                                            userImageUrl = parent.userPhoto, userName = parent.userName,
                                            commentCreateDate = parent.createdAt, message = parent.commentText,
                                            isQuestion = parent.isQuestion, isAnswered = parent.isAnswered,
                                            isReview = parent.isReview, averageScore = parent.averageScore,
                                            reviewScale = parent.reviewScale, reviewCriteria = parent.reviewCriteria,
                                            isReply = true, onClickReply = {},
                                        )
                                    }
                                    val groups = parent.replies.replyGroups()
                                    items(groups.size, key = { "reply_${groups[it].first().id}_$it" },
                                        span = { GridItemSpan(maxLineSpan) }) { index ->
                                        StartReplyGroup(groups[index], last = index == groups.lastIndex, gap = 10.dp)
                                    }
                                    if (parent.replies.isEmpty()) item(key = "no_replies", span = { GridItemSpan(maxLineSpan) }) {
                                        SauceEmptyState(
                                            title = "Ответов пока нет",
                                            description = if (state.comments.postingAvailable) {
                                                "Напишите первый ответ в этой ветке"
                                            } else {
                                                null
                                            },
                                            illustration = SauceEmptyIllustration.Messages,
                                            compact = true,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    EventEffect(event = state.event, onConsumed = { onIntent(StartCommentsStore.Intent.OnConsumedEvent) }) {
        snackbar.showSauceSnackbar(it)
    }
}

@Composable
private fun ReviewAction(
    state: StartCommentsStore.State,
    onIntent: (StartCommentsStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
    variant: SauceButtonVariant = SauceButtonVariant.Primary,
) {
    SauceButton(
        title = if (state.ownReview == null) "Оставить отзыв" else "Редактировать отзыв",
        onClick = { onIntent(StartCommentsStore.Intent.OpenReview) },
        modifier = modifier,
        variant = variant,
        enabled = state.canOpenReview,
    )
}

@Composable
internal fun StartCommentsFilters(
    selected: StartCommentsFilter,
    unansweredCount: Int,
    modifier: Modifier = Modifier,
    onSelected: (StartCommentsFilter) -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StartCommentsFilter.entries.forEach { filter ->
            FilterChipBase(
                selected = selected == filter,
                selectedColors = when (filter) {
                    StartCommentsFilter.Unanswered -> SauceTheme.colors.warning
                    StartCommentsFilter.Answered -> SauceTheme.colors.success
                    else -> null
                },
                label = when (filter) {
                    StartCommentsFilter.All -> "Все"
                    StartCommentsFilter.Unanswered -> "Без ответа · $unansweredCount"
                    StartCommentsFilter.Reviews -> "Отзывы"
                    StartCommentsFilter.Answered -> "Отвеченные"
                },
                onClick = { onSelected(filter) },
            )
        }
    }
}
