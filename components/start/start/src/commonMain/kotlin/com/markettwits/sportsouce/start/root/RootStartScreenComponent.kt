package com.markettwits.sportsouce.start.root

import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.sportsouce.auth.flow.api.root.RootAuthFlowComponent
import com.markettwits.sportsouce.start.presentation.album.presentation.component.StartAlbumComponent
import com.markettwits.sportsouce.start.presentation.comments.component.StartCommentsComponent
import com.markettwits.sportsouce.start.presentation.membres.component.StartMembersScreenComponent
import com.markettwits.sportsouce.start.presentation.membres.models.MembersDistance
import com.markettwits.sportsouce.start.presentation.result.component.StartMemberResultsComponent
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult
import com.markettwits.sportsouce.start.presentation.series.StartRelatedKind
import com.markettwits.sportsouce.start.presentation.series.component.StartSeriesComponent
import com.markettwits.sportsouce.start.presentation.start.component.CommentMode
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenComponent
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.start.register.presentation.distances.component.StartDistancesInput
import com.markettwits.sportsouce.start.register.root.RootStartRegister
import com.markettwits.sportsouce.start.support.presentation.component.StartSupportComponent
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.serialization.Serializable

interface RootStartScreenComponent : BackHandlerOwner {
    fun popBackStack()


    val childStack: Value<ChildStack<*, Child>>

    @Serializable
    sealed class Config {

        @Serializable
        data class Start(val startScreenInput: StartScreenInput, val index: Int = 0) : Config()

        @Serializable
        data class StartMembers(
            val startId: Int,
            val isLegacy: Boolean = false,
            val distance: MembersDistance? = null,
        ) : Config()

        @Serializable
        data class StartMembersResult(val startId: Int, @kotlinx.serialization.Transient val items: List<MemberResult> = emptyList()) : Config()

        @Serializable
        data class StartRegistration(val input: StartDistancesInput) : Config()

        @Serializable
        data class StartAlbum(val images: List<String>, val albumId: Int? = null) : Config()

        @Serializable
        data class RelatedStarts(
            val starts: List<StartsListItem>,
            val currentStartId: Int,
            val kind: StartRelatedKind = StartRelatedKind.Series,
        ) : Config()

        @Serializable
        data class StartComments(val startId: Int, val mode: CommentMode) : Config()

        @Serializable
        data object SupportAuth : Config()
    }

    sealed class Child {

        data class Start(
            val component: StartScreenComponent,
            val supportComponent: StartSupportComponent
        ) : Child()

        data class StartAlbum(val component: StartAlbumComponent) : Child()

        data class StartRegistration(val component: RootStartRegister) : Child()

        data class StartMembers(val component: StartMembersScreenComponent) : Child()

        data class StartMembersResults(val component: StartMemberResultsComponent) : Child()

        data class StartComments(val component: StartCommentsComponent) : Child()

        data class StartSeries(val component: StartSeriesComponent) : Child()

        data class SupportAuth(val component: RootAuthFlowComponent) : Child()
    }
}
