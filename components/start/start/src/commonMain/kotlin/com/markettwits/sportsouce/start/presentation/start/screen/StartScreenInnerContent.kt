package com.markettwits.sportsouce.start.presentation.start.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.sportsouce.start.domain.StartRefundRules
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.presentation.start.components.*
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore
import kotlinx.coroutines.launch

@Composable
internal fun StartScreenInnerContent(
    modifier: Modifier,
    data: StartItem,
    error: Throwable? = null,
    recommendedStarts: List<StartsListItem>,
    seriesStarts: List<StartsListItem>,
    archiveStarts: List<StartsListItem> = emptyList(),
    archiveLoading: Boolean = false,
    archiveError: Boolean = false,
    refundRules: StartRefundRules? = null,
    refundRulesLoading: Boolean = false,
    refundRulesError: Boolean = false,
    onRetryRefundRules: () -> Unit = {},
    participantInfo: StartScreenStore.ParticipantInfoState = StartScreenStore.ParticipantInfoState(),
    onRetryParticipantInfo: () -> Unit = {},
    onClickArchive: () -> Unit = {},
    onRetryArchive: () -> Unit = {},
    isPartialData: Boolean = false,
    onClickMembers: () -> Unit,
    onClickMembersResults: () -> Unit,
    onClickFullAlbum: (StartItem.Album) -> Unit,
    onClickUrl: (String) -> Unit,
    onClickPhone: (String) -> Unit,
    onClickRetry: () -> Unit,
    onClickRelatedStarts: () -> Unit,
    onClickRecommendedStart: (StartsListItem) -> Unit,
    comments: @Composable (Modifier) -> Unit,
    donations: @Composable (Modifier) -> Unit,
    registration: @Composable () -> Unit = {},
) {
    val innerModifier = Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small)
    var selectedParticipantSection by rememberSaveable(data.id) { mutableStateOf<StartParticipantSection?>(null) }
    val participantInfoRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    Column(modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = SauceSpacing.small),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        ) {
            StartTitle(
                modifier = Modifier.padding(horizontal = SauceSpacing.large),
                title = data.title,
            )
            StartStatus(
                organizers = data.organizers,
                kindOfSports = data.kindOfSports,
                startStatus = data.startStatus,
                isLegacy = data.legacy != null,
            )
            registration()
            StartExtraFieldsPanel(
                modifier = Modifier.padding(horizontal = SauceSpacing.large),
                place = data.startPlace,
                organizers = data.organizers,
                startDate = data.startTime,
                isPartialData = isPartialData,
                medicalNote = participantInfo.data?.medicalNote,
                updatedDate = participantInfo.data?.updatedDate,
            )
        }
        if (!isPartialData) {
            participantInfo.data?.updates?.firstOrNull()?.let { update ->
                StartLatestUpdate(innerModifier, update) {
                    selectedParticipantSection = StartParticipantSection.Updates
                    scope.launch { participantInfoRequester.bringIntoView() }
                }
            }
        }
        if (error != null) {
            StartDetailsLoadError(innerModifier, error, isPartialData, onClickRetry)
        }
        StartEntryActions(
            modifier = innerModifier,
            membersCount = if (isPartialData) 0 else data.startMembersUi.size,
            resultsCount = data.membersResults.size,
            onClickMembers = onClickMembers,
            onClickResults = onClickMembersResults,
        )
        if (!isPartialData) {
            if (data.legacy != null) {
                data.legacy.loadError?.takeIf { error == null }?.let {
                    it.rememberSauceError().SauceErrorNotice(
                        modifier = innerModifier, title = "Не удалось загрузить часть архива",
                        compact = true, onClickRetry = onClickRetry,
                    )
                }
                LegacyStartProgram(innerModifier, data.legacy.summary, data.startMembersUi)
            } else {
                StartDistanceInfo(innerModifier, data.distanceInfoNew, data.startMembersUi)
            }
            StartConditionGrid(innerModifier, data.conditionDetails, data.conditionFile, onClickUrl)
        }
        if (data.description.isNotBlank()) {
            Column(innerModifier, verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                StartSectionHeading("О старте")
                key(data.id) { StartDescription(Modifier, data.description) }
            }
        }
        if (!isPartialData) {
            Column(Modifier.bringIntoViewRequester(participantInfoRequester)) {
                StartParticipantInfoPanels(
                    modifier = innerModifier,
                    state = participantInfo,
                    selectedSection = selectedParticipantSection,
                    onSelect = { selectedParticipantSection = it },
                    onRetry = onRetryParticipantInfo,
                )
            }
            StartAllFiles(innerModifier, data.result, data.usefulLinks, data.conditionFile,
                onClickResults = onClickMembersResults.takeIf { data.legacy == null || data.membersResults.isNotEmpty() },
                onClickFile = onClickUrl)
            StartRefundRulesPanel(innerModifier, refundRules, refundRulesLoading, refundRulesError, onRetryRefundRules)
            StartOrganizers(innerModifier, data.organizers, onClickUrl, onClickPhone)
            StartReviewPanel(innerModifier, data.reviewState)
            StartAlbums(Modifier.padding(vertical = SauceSpacing.small), data.startAlbum, onClickFullAlbum)
            StartSeriesPanel(innerModifier, seriesStarts, data.id, onClickRelatedStarts, onClickRecommendedStart)
            if (data.startArchive != null) StartArchivePanel(innerModifier, archiveStarts, data.id,
                archiveLoading, archiveError, onClickArchive, onRetryArchive, onClickRecommendedStart)
        }
        StartsRecommendationPanel(
            modifier = Modifier.padding(vertical = SauceSpacing.small),
            items = recommendedStarts,
            onItemClick = onClickRecommendedStart
        )
        if (data.legacy == null) {
            donations(innerModifier)
            StartInsurancePanel(innerModifier, onClickUrl)
        }
        Spacer(modifier = Modifier.height(SauceSpacing.large))
        comments(Modifier)
        Spacer(modifier = Modifier.height(SauceSpacing.large))
    }
}
