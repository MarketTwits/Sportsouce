package com.markettwits.sportsouce.start.presentation.comments.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import com.markettwits.core_ui.items.components.navigation.SauceComposerInput
import com.markettwits.core_ui.items.components.navigation.SauceComposerReply
import com.markettwits.sportsouce.start.presentation.comments.MIN_START_COMMENT_LENGTH
import com.markettwits.sportsouce.start.presentation.comments.hasMinimumCommentLength
import com.markettwits.sportsouce.start.presentation.start.component.CommentMode

@Composable
internal fun StartCommentTextField(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    comment: String = "",
    onCommentChanged: (String) -> Unit = {},
    mode: CommentMode,
    readOnly: Boolean = false,
    onClickTextField: () -> Unit = {},
    onClickCloseReply: () -> Unit,
    sendComment: (String) -> Unit,
    header: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    var editorFocused by remember { mutableStateOf(false) }

    LaunchedEffect(mode, readOnly, windowFocused) {
        if (mode is CommentMode.Reply && mode.focusEditor && !readOnly && windowFocused) {
            withFrameNanos { }
            focusRequester.requestFocus()
        }
    }
    LaunchedEffect(mode, readOnly, windowFocused, editorFocused) {
        if (mode is CommentMode.Reply && mode.focusEditor && !readOnly && windowFocused && editorFocused) {
            withFrameNanos { }
            keyboard?.show()
        }
    }

    SauceComposerInput(
        value = comment,
        onValueChange = onCommentChanged,
        onSend = sendComment,
        modifier = modifier,
        placeholder = if (mode is CommentMode.Reply) "Напишите ответ…" else "Напишите комментарий…",
        canSend = { it.trim().hasMinimumCommentLength() },
        isSending = isLoading,
        readOnly = readOnly,
        onClickReadOnly = if (readOnly) onClickTextField else null,
        reply = (mode as? CommentMode.Reply)?.let { replyMode ->
            SauceComposerReply(
                author = replyMode.replier,
                quote = replyMode.parentComment.commentText.takeIf { it.isNotBlank() },
                onCancel = {
                    keyboard?.hide()
                    onClickCloseReply()
                },
            )
        },
        header = header,
        disabledSendDescription = "Минимум $MIN_START_COMMENT_LENGTH символа",
        focusRequester = focusRequester,
        onFocusChanged = { editorFocused = it },
    )
}
