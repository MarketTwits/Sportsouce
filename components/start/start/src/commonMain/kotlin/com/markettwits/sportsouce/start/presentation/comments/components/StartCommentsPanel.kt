package com.markettwits.sportsouce.start.presentation.comments.components

import com.markettwits.core_ui.items.image.imageRequestCrossfade

import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceExpansion
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.Icon
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.core_ui.items.theme.SauceTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.Dp
import com.markettwits.sportsouce.start.presentation.start.component.ReplyData
import com.markettwits.sportsouce.start.presentation.start.component.toReplyData
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import coil3.compose.SubcomposeAsyncImage
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.text.ClickableText
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.LEGACY_REVIEW_SCALE
import com.markettwits.sportsouce.start.domain.ReviewCriterionScore
import com.markettwits.sportsouce.start.presentation.start.components.StartSectionHeading
import com.markettwits.sportsouce.start.presentation.start.components.asRatingText


@Composable
fun StartCommentsCompactPanel(
    modifier: Modifier = Modifier,
    comments: StartItem.Comments,
    maxComments: Int = 5,
    onClickViewAll: () -> Unit,
    onClickReply: (String, Int) -> Unit,
    onClickShowReplies: (Int) -> Unit,
    onClickTextField: () -> Unit,
) {
    if (!comments.postingAvailable && comments.rows.isEmpty()) return
    Column(modifier = modifier) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Комментарии", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = SauceTheme.colors.textPrimary)
            if (comments.rows.isNotEmpty()) {
                SauceButton("Все · ${comments.rows.size}", onClickViewAll,
                    variant = SauceButtonVariant.Text, fillWidth = false)
            }
        }

        Column(modifier = Modifier.padding(horizontal = SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            if (comments.rows.isNotEmpty()) {
                val displayComments = comments.rows.take(maxComments)
                displayComments.forEach {
                    key(it.id) {
                        StartCommentCard(
                            modifier = Modifier,
                            userImageUrl = it.user.photo ?: "",
                            userName = "${it.user.surname} ${it.user.name}",
                            commentCreateDate = it.createdAt,
                            message = it.comment,
                            isQuestion = it.isQuestion,
                            isAnswered = it.isAnswered,
                            isReview = it.isReview,
                            averageScore = it.averageScore,
                            reviewScale = it.reviewScale,
                            reviewCriteria = it.reviewCriteria,
                            replyAvailable = comments.postingAvailable,
                            onClickReply = {
                                onClickReply(it.user.name, it.id)
                            },
                            replies = it.replies,
                            showRepliesButton = false,
                            onClickShowReplies = { onClickShowReplies(it.id) }
                        )
                    }
                }
            } else {
                Text(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 16.dp),
                    text = "Комментариев пока нет",
                    style = MaterialTheme.typography.bodyMedium,
                    overflow = TextOverflow.Ellipsis,
                    color = SauceTheme.colors.textSecondary
                )
            }
        }
        if (comments.postingAvailable) {
            StartCommentTextField(
                modifier = Modifier.padding(top = 8.dp),
                isLoading = false,
                mode = com.markettwits.sportsouce.start.presentation.start.component.CommentMode.Base,
                readOnly = true,
                onClickTextField = onClickTextField,
                onClickCloseReply = {},
                sendComment = {}
            )
        }
    }
}

@Composable
internal fun StartCommentCard(
    modifier: Modifier = Modifier,
    userImageUrl: String,
    userName: String,
    commentCreateDate: String,
    message: String,
    replies: List<StartItem.Comments.Reply> = emptyList(),
    onClickReply: () -> Unit,
    isReply: Boolean = false,
    showRepliesButton: Boolean = true,
    onClickShowReplies: (() -> Unit)? = null,
    isQuestion: Boolean = false,
    isAnswered: Boolean = false,
    isReview: Boolean = false,
    averageScore: Double? = null,
    reviewScale: Int = LEGACY_REVIEW_SCALE,
    reviewCriteria: List<ReviewCriterionScore> = emptyList(),
    replyAvailable: Boolean = true,
    isAdminAnswer: Boolean = false,
    actionsEnabled: Boolean = true,
    continuation: List<ReplyData> = emptyList(),
) {
    var showReply by rememberSaveable { mutableStateOf(false) }
    var showAvatar by rememberSaveable { mutableStateOf(false) }
    var showCriteria by rememberSaveable { mutableStateOf(false) }
    val colors = SauceTheme.colors
    val avatarAnchor = remember(userImageUrl) { PhotoTransitionAnchor() }
    if (showAvatar && userImageUrl.isNotBlank()) {
        FullImageScreen(image = userImageUrl, transitionAnchor = avatarAnchor) { showAvatar = false }
    }

    val hasReplies = !isReply && replies.isNotEmpty()
    var headerHeight by remember { mutableIntStateOf(0) }
    var actionsHeight by remember { mutableIntStateOf(0) }
    var repliesButtonHeight by remember { mutableIntStateOf(0) }

    OnBackgroundCard(modifier) {
        Column(Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium)) {
            Column(
                Modifier.fillMaxWidth().drawBehind {
                    if (hasReplies && headerHeight > 0 && actionsHeight > 0 && repliesButtonHeight > 0) {
                        val x = 18.dp.toPx()
                        val startY = headerHeight / 2f + 18.dp.toPx() + 4.dp.toPx()
                        // The replies action stays the anchor even when the other action wraps below it.
                        val endY = size.height - actionsHeight + repliesButtonHeight / 2f
                        val radius = 16.dp.toPx().coerceAtMost((endY - startY).coerceAtLeast(0f))
                        if (endY > startY) {
                            val path = Path().apply {
                                moveTo(x, startY)
                                lineTo(x, endY - radius)
                                quadraticTo(x, endY, x + radius, endY)
                                lineTo(46.dp.toPx(), endY)
                            }
                            drawPath(path, colors.border, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                },
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                Row(Modifier.onSizeChanged { headerHeight = it.height }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                    if (userImageUrl.isNotBlank()) {
                        SubcomposeAsyncImage(
                            model = imageRequestCrossfade(userImageUrl),
                            contentDescription = "Фото: $userName",
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceSubtle)
                                .then(avatarAnchor.modifier(CircleShape)).clickable { showAvatar = true },
                            onSuccess = { avatarAnchor.updatePainter(it.painter) },
                            contentScale = ContentScale.Crop,
                            loading = {},
                            onError = { avatarAnchor.updatePainter(null) },
                            error = { EmptyAvatar() },
                        )
                    } else EmptyAvatar()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(userName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(commentCreateDate, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
                Column(Modifier.fillMaxWidth().padding(start = if (hasReplies) 46.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    if (isQuestion || isReview || isAdminAnswer) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                            if (isQuestion) {
                                SauceStatusBadge("Вопрос", tone = if (isAnswered) SauceStatusTone.Success else SauceStatusTone.Warning, showIndicator = false)
                                SauceStatusBadge(if (isAnswered) "Есть ответ" else "Ждёт ответа",
                                    tone = if (isAnswered) SauceStatusTone.Success else SauceStatusTone.Danger,
                                    showIndicator = isAnswered)
                            }
                            if (isAdminAnswer) SauceStatusBadge("Администратор", tone = SauceStatusTone.Success, showIndicator = false)
                            if (isReview) {
                                SauceStatusBadge("Отзыв", showIndicator = false)
                                averageScore?.takeIf { it in 1.0..reviewScale.toDouble() }?.let {
                                    SauceStatusBadge("★ ${it.asRatingText()}/$reviewScale", tone = SauceStatusTone.Warning, showIndicator = false)
                                }
                            }
                        }
                    }
                    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(colors.action, colors.actionSoft)) {
                        CommentBody(message)
                        continuation.forEachIndexed { index, reply ->
                            HorizontalDivider(color = colors.border)
                            val previousDate = continuation.getOrNull(index - 1)?.createdAt ?: commentCreateDate
                            if (reply.createdAt != previousDate) {
                                Text(reply.createdAt, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                            CommentBody(reply.commentText)
                        }
                    }
                    if (isReview && reviewCriteria.isNotEmpty()) {
                        StartSectionHeading(
                            title = "Оценки по критериям",
                            titleStyle = MaterialTheme.typography.bodyMedium,
                            expanded = showCriteria,
                            onClick = { showCriteria = !showCriteria },
                        )
                        SauceExpansion(showCriteria) {
                            Column(Modifier.fillMaxWidth().background(colors.surfaceSubtle, SauceShapes.field)
                                .padding(SauceSpacing.medium), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                                reviewCriteria.forEach { criterion ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                                        Text(criterion.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary)
                                        Text("${criterion.score.asRatingText()}/$reviewScale",
                                            style = MaterialTheme.typography.labelLarge, color = colors.action)
                                    }
                                }
                            }
                        }
                    }
                    if (!isReply) {
                        FlowRow(Modifier.fillMaxWidth().onSizeChanged { actionsHeight = it.height }, horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                            if (replies.isNotEmpty()) {
                                SauceButton(
                                    modifier = Modifier.onSizeChanged { repliesButtonHeight = it.height },
                                    title = if (!showRepliesButton) "Ответы · ${replies.size}" else if (showReply) "Скрыть ответы" else "Ответы · ${replies.size}",
                                    variant = SauceButtonVariant.Text,
                                    fillWidth = false,
                                    enabled = actionsEnabled,
                                    onClick = {
                                        if (onClickShowReplies != null) onClickShowReplies()
                                        else if (showRepliesButton) showReply = !showReply
                                        else onClickReply()
                                    },
                                )
                            }
                            if (replyAvailable) {
                                SauceButton("Ответить", onClickReply, variant = SauceButtonVariant.Text, enabled = actionsEnabled, fillWidth = false)
                            }
                        }
                    }
                }
            }
            SauceExpansion(showReply && showRepliesButton && !isReply) {
                val groups = remember(replies) { replies.map { it.toReplyData() }.replyGroups() }
                Column(Modifier.padding(top = SauceSpacing.small), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    groups.forEachIndexed { index, group ->
                        StartReplyGroup(group, last = index == groups.lastIndex, gap = SauceSpacing.small)
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentBody(message: String) {
    SelectionContainer {
        ClickableText(text = message, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textPrimary)
    }
}

// Older payloads may lack a user id. Matching display names alone cannot establish authorship.
internal fun List<ReplyData>.replyGroups(): List<List<ReplyData>> {
    val groups = mutableListOf<MutableList<ReplyData>>()
    for (reply in this) {
        val group = groups.lastOrNull()
        if (group != null && reply.userId > 0 && group.first().userId == reply.userId &&
            group.first().isAdminAnswer == reply.isAdminAnswer) {
            group.add(reply)
        } else groups.add(mutableListOf(reply))
    }
    return groups
}

@Composable
internal fun StartReplyGroup(group: List<ReplyData>, last: Boolean, gap: Dp) {
    val first = group.first()
    val line = SauceTheme.colors.action.copy(alpha = .32f)
    val inset = SauceSpacing.extraLarge
    Box(Modifier.fillMaxWidth().drawBehind {
        val x = SauceSpacing.small.toPx()
        val y = (SauceSpacing.medium + 18.dp).toPx()
        val bend = SauceSpacing.small.toPx()
        val path = Path().apply {
            moveTo(x, -gap.toPx())
            lineTo(x, y - bend)
            quadraticTo(x, y, x + bend, y)
            lineTo(inset.toPx(), y)
            if (!last) {
                moveTo(x, y - bend)
                lineTo(x, size.height)
            }
        }
        drawPath(path, line, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
    }.padding(start = inset)) {
        StartCommentCard(
            userImageUrl = first.userPhoto, userName = first.userName,
            commentCreateDate = first.createdAt, message = first.commentText,
            isReply = true, isAdminAnswer = first.isAdminAnswer, onClickReply = {},
            continuation = group.drop(1),
        )
    }
}

@Composable
private fun EmptyAvatar() {
    Box(Modifier.size(36.dp).background(SauceTheme.colors.surfaceSubtle, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.PersonOutline, contentDescription = null,
            modifier = Modifier.size(20.dp), tint = SauceTheme.colors.textMuted)
    }
}

@Composable
internal fun StartCommentSkeleton(replyAvailable: Boolean) {
    val type = MaterialTheme.typography
    OnBackgroundCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                SauceSkeleton(Modifier.size(36.dp), SauceShapes.button)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.63f))
                    SauceSkeletonLine(type.bodySmall, Modifier.fillMaxWidth(.4f))
                }
            }
            Column {
                SauceSkeletonLine(type.bodyMedium, Modifier.fillMaxWidth(.94f))
                SauceSkeletonLine(type.bodyMedium, Modifier.fillMaxWidth(.58f))
            }
            if (replyAvailable) {
                Box(Modifier.height(SauceSizes.touchTarget), contentAlignment = Alignment.CenterStart) {
                    SauceSkeletonLine(type.labelMedium, Modifier.fillMaxWidth(.26f))
                }
            }
        }
    }
}
