package com.markettwits.sportsouce.start.presentation.comments.component

import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import com.markettwits.core.decompose.componentScope
import com.markettwits.sportsouce.bottom_bar.component.listener.BottomBarComponentHandler
import com.markettwits.sportsouce.bottom_bar.component.listener.BottomBarVisibilityStrategy
import com.markettwits.sportsouce.start.presentation.comments.store.StartCommentsStore
import com.markettwits.sportsouce.start.presentation.comments.store.StartCommentsStoreFactory
import com.markettwits.sportsouce.start.presentation.start.component.CommentMode
import com.markettwits.sportsouce.start.presentation.start.component.toCommentData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class StartCommentsComponentBase(
    context: ComponentContext,
    private val storeFactory: StartCommentsStoreFactory,
    private val startId: Int? = null,
    mode: CommentMode = CommentMode.Base,
    private val onBack: () -> Unit = {},
    private val onNavigateToReplies: (CommentMode.Reply) -> Unit = {},
    private val onSignIn: () -> Unit = {},
) : ComponentContext by context, StartCommentsComponent, BottomBarComponentHandler() {

    private val store = instanceKeeper.getStore {
        storeFactory.create(mode)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val state: StateFlow<StartCommentsStore.State> = store.stateFlow

    override fun obtainEvent(intent: StartCommentsStore.Intent) {
        store.accept(intent)
    }

    init {
        val reviewBack = BackCallback(isEnabled = false, priority = BackCallback.PRIORITY_MAX) {
            store.accept(StartCommentsStore.Intent.OnClickGoBack)
        }
        backHandler.register(reviewBack)
        lifecycle.doOnDestroy { backHandler.unregister(reviewBack) }
        state.onEach { reviewBack.isEnabled = it.reviewDraft != null }.launchIn(componentScope)

        lifecycle.doOnResume {
            if (store.state.startId == null) {
                startId?.let { store.accept(StartCommentsStore.Intent.ApplyStartId(it)) }
            } else {
                store.accept(StartCommentsStore.Intent.RefreshOnResume)
            }
        }
        // A direct link from the start details can create the list behind an active thread.
        if (mode is CommentMode.Base && store.state.startId == null) {
            startId?.let { store.accept(StartCommentsStore.Intent.ApplyStartId(it)) }
        }
        subscribeOnBottomBar(BottomBarVisibilityStrategy.AlwaysInvisible)
        store.labels.onEach { label ->
            when (label) {
                StartCommentsStore.Label.OnGoBack -> onBack()
                StartCommentsStore.Label.OnSignIn -> onSignIn()
                is StartCommentsStore.Label.OnNavigateToReplies -> {
                    val currentState = store.state
                    val comment = currentState.comments.rows.find { it.id == label.commentId }
                    comment?.let {
                        val commentData = it.toCommentData()
                        onNavigateToReplies(CommentMode.Reply(it.user.name, label.commentId, commentData, focusEditor = label.focusEditor))
                    }
                }
            }
        }.launchIn(componentScope)

    }
}
