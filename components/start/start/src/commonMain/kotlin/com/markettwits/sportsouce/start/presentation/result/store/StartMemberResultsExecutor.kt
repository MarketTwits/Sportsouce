package com.markettwits.sportsouce.start.presentation.result.store

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.CancellationException
import androidx.paging.cachedIn
import androidx.paging.map
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.sportsouce.start.domain.StartMembersResultsPagingParams
import com.markettwits.sportsouce.start.domain.StartRepository
import com.markettwits.sportsouce.start.presentation.result.model.*
import com.markettwits.sportsouce.start.presentation.result.store.StartMemberResultsStore.*
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class StartMemberResultsExecutor(
    private val repository: StartRepository,
    private val startId: Int,
    private val initialMemberResult: List<MemberResult>,
    private val filterApi: MemberResultsFilterApi = MemberResultsFilterApi(),
) : CoroutineExecutor<Intent, Nothing, State, Message, Label>() {

    private var generation = 0
    private var initialFilterStateCreated = false
    private var resolvingProtocol = initialMemberResult.isEmpty()

    override fun executeIntent(intent: Intent) {
        when (intent) {
            is Intent.Init -> {
                if (!initialFilterStateCreated) {
                    val initialFilterState = filterApi.createInitialFilterState(initialMemberResult)
                    dispatch(Message.UpdateFilterState(initialFilterState))
                    initialFilterStateCreated = true
                    dispatch(Message.Protocol(initialMemberResult))
                    if (resolvingProtocol) scope.launch {
                        val rows = repository.startMembersResult(startId, 10_000)
                        dispatch(Message.Protocol(rows))
                        if (rows.isNotEmpty()) dispatch(Message.UpdateFilterState(
                            filterApi.createInitialFilterState(rows).copy(searchQuery = state().filterState.searchQuery)
                        ))
                        resolvingProtocol = false
                        loadPagingFlow()
                    }
                    // Optional metadata must never block the public protocol.
                    scope.launch {
                        runCatching { repository.raceEvent(startId) }
                            .onFailure { if (it is CancellationException) throw it }
                            .onSuccess { dispatch(Message.Event(it)) }
                    }
                    scope.launch {
                        runCatching { repository.personalProtocol(startId) }
                            .onFailure { if (it is CancellationException) throw it }
                            .onSuccess { dispatch(Message.Personal(it)) }
                    }
                }
                loadPagingFlow()
            }

            is Intent.OnClickGoBack -> publish(Label.GoBack)
            is Intent.FindResult -> clearFilters(intent.query)
            is Intent.OnChangeQuery -> applyQuery(intent.query)
            is Intent.OnClickBrushQuery -> applyQuery("")
            is Intent.OnToggleFilterDialog -> dispatch(Message.ToggleFilterDialog(!state().isFilterDialogOpen))
            is Intent.OnClickBrush -> clearFilters()
            is Intent.OnDistanceFilterToggle -> toggleDistanceFilter(intent.distanceFilter)
            is Intent.OnGroupFilterToggle -> toggleGroupFilter(intent.groupName)
            is Intent.OnGenderFilterToggle -> toggleGenderFilter(intent.genderName)
        }
    }

    private fun loadPagingFlow() {
        if (resolvingProtocol) return
        val current = ++generation
        scope.launch {
            if (generation != current) return@launch
            val st = state()
            val filterState = st.filterState

            // The archive endpoint returns a complete protocol and has no V2 filters.
            if (st.protocol.firstOrNull()?.legacy == true) {
                val rows = filterApi.filterAndSort(st.protocol, filterState)
                val done = LoadState.NotLoading(endOfPaginationReached = true)
                val page = PagingData.from(rows, sourceLoadStates = LoadStates(done, done, done))
                dispatch(Message.UpdateCount(rows.size))
                dispatch(Message.Loaded(flowOf(page)))
                return@launch
            }

            val flow = repository.pagingMembersResults(
                startId = startId,
                params = StartMembersResultsPagingParams(
                    searchQuery = filterState.searchQuery,
                    distance = filterState.distanceFilters.getSelectDistance()?.name ?: "",
                    group = filterState.groupFilters.getSelectedGroups().joinToString(",") { it.name },
                    gender = filterState.genderFilters.getSelectedGenders().joinToString(",") { it.name }
                )
            ).map { pagingData ->
                pagingData.map { (memberResult, count) ->
                    if (generation == current && state().totalCount != count) dispatch(Message.UpdateCount(count))
                    memberResult
                }
            }.cachedIn(scope)
            dispatch(Message.Loaded(items = flow))
        }
    }

    private fun applyQuery(query: String) {
        scope.launch {
            dispatch(Message.UpdateFilterState(state().filterState.copy(searchQuery = query)))
            loadPagingFlow()
        }
    }

    private fun clearFilters(query: String = "") {
        scope.launch {
            val currentState = state()
            val clearedFilterState = FilterState(
                searchQuery = query,
                distanceFilters = currentState.filterState.distanceFilters.map { it.copy(isSelected = false) },
                groupFilters = currentState.filterState.groupFilters.map { it.copy(isSelected = false) },
                genderFilters = currentState.filterState.genderFilters.map { it.copy(isSelected = false) }
            )
            dispatch(Message.UpdateFilterState(clearedFilterState))
            loadPagingFlow()
        }
    }

    private fun toggleDistanceFilter(distanceFilter: DistanceFilter) {
        scope.launch {
            val currentState = state()
            val updatedDistanceFilters = currentState.filterState.distanceFilters.map { distance ->
                if (distance == distanceFilter) {
                    distance.copy(isSelected = !distance.isSelected)
                } else {
                    distance.copy(isSelected = false)
                }
            }

            val newFilterState = currentState.filterState.copy(
                distanceFilters = updatedDistanceFilters,
                groupFilters = currentState.filterState.groupFilters.map { it.copy(isSelected = false) }
            )

            dispatch(Message.UpdateFilterState(newFilterState))
            loadPagingFlow()
        }
    }

    private fun toggleGroupFilter(groupName: String) {
        scope.launch {
            val currentState = state()
            val updatedGroupFilters = currentState.filterState.groupFilters.map { group ->
                if (group.name == groupName) {
                    group.copy(isSelected = !group.isSelected)
                } else {
                    group
                }
            }
            val newFilterState = currentState.filterState.copy(groupFilters = updatedGroupFilters)
            dispatch(Message.UpdateFilterState(newFilterState))
            loadPagingFlow()
        }
    }

    private fun toggleGenderFilter(genderName: String) {
        scope.launch {
            val currentState = state()
            val updatedGenderFilters = currentState.filterState.genderFilters.map { gender ->
                if (gender.name == genderName) {
                    gender.copy(isSelected = !gender.isSelected)
                } else {
                    gender
                }
            }
            val newFilterState = currentState.filterState.copy(genderFilters = updatedGenderFilters)
            dispatch(Message.UpdateFilterState(newFilterState))
            loadPagingFlow()
        }
    }
}