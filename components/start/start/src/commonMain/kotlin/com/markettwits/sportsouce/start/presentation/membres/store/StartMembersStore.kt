package com.markettwits.sportsouce.start.presentation.membres.store

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.core.log.LogTagProvider
import com.markettwits.core.log.errorLog
import com.markettwits.sportsouce.start.domain.FilterItem
import com.markettwits.sportsouce.start.domain.FiltersRemote
import com.markettwits.sportsouce.start.domain.StartMembersPagingParams
import com.markettwits.sportsouce.start.domain.StartRepository
import com.markettwits.sportsouce.start.presentation.membres.models.MembersDistance
import com.markettwits.sportsouce.start.presentation.membres.models.MembersFilterGroup
import com.markettwits.sportsouce.start.presentation.membres.models.MembersFilterItem
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

interface StartMembersStore : Store<StartMembersStore.Intent, StartMembersStore.State, StartMembersStore.Label> {

    sealed interface Intent {
        data object Init : Intent
        data class QueryChanged(val value: String) : Intent
        data class ApplyFilters(val groups: List<MembersFilterGroup>) : Intent
        data class ResetFilters(val groups: List<MembersFilterGroup>) : Intent
        data class RemoveSelectedFilter(val section: String, val title: String) : Intent
        data object Back : Intent
    }

    data class State(
        val membersItems: Flow<PagingData<StartMembersUi>>,
        val totalCount: Int = 0,
        val legacyError: Throwable? = null,
        val loadingLegacy: Boolean = false,
        val isShowFilter: Boolean = false,
        val queryState: String = "",
        val filtersUi: List<MembersFilterGroup> = emptyList(),
        val selectedFiltersUi: List<MembersFilterGroup> = emptyList(),
    )

    sealed interface Label {
        data object Back : Label
    }
}

class StartMembersStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: StartRepository,
    private val startId: Int,
    private val isLegacy: Boolean = false,
    private val initialDistance: MembersDistance? = null,
) {

    fun create(): StartMembersStore = object : StartMembersStore,
        Store<StartMembersStore.Intent, StartMembersStore.State, StartMembersStore.Label> by storeFactory.create(
            name = "StartMembersStore",
            initialState = StartMembersStore.State(membersItems = flowOf(PagingData.empty())),
            executorFactory = { Executor(repository, startId, isLegacy, initialDistance) },
            reducer = ReducerImpl
        ) {}

    private class Executor(
        private val repo: StartRepository,
        private val startId: Int,
        private val isLegacy: Boolean,
        private val initialDistance: MembersDistance?,
    ) : CoroutineExecutor<StartMembersStore.Intent, Nothing, StartMembersStore.State, Msg, StartMembersStore.Label>(),
        LogTagProvider {

        override val tag: String = "StartMembersExecutor"

        private val seedDistances = initialDistance?.let { distance ->
            distance.ids.map { FilterItem(distance.title, 0, it) }
        }.orEmpty()
        private var filtersRemote: FiltersRemote? = null
        private var generation = 0
        private var legacyRows: List<StartMembersUi.Single>? = null

        override fun executeIntent(intent: StartMembersStore.Intent) {
            when (intent) {
                is StartMembersStore.Intent.Init -> launchInitial()
                is StartMembersStore.Intent.QueryChanged -> applyQuery(intent.value)
                is StartMembersStore.Intent.ApplyFilters -> applyFilters(intent.groups)
                is StartMembersStore.Intent.ResetFilters -> applyFilters(intent.groups)
                is StartMembersStore.Intent.RemoveSelectedFilter -> removeSelectedFilter(intent.section, intent.title)
                is StartMembersStore.Intent.Back -> publish(StartMembersStore.Label.Back)
            }
        }

        private fun launchInitial() {
            if (isLegacy) {
                if (state().loadingLegacy) return
                dispatch(Msg.LegacyLoading)
                scope.launch {
                    repo.legacyMembers(startId).onSuccess { rows ->
                        legacyRows = rows
                        val groups = listOfNotNull(
                            filterSection("Дистанция", rows.map { it.distance }),
                            filterSection("Группа", rows.map { it.group }.sorted()),
                        )
                        dispatch(Msg.FiltersLoaded(groups))
                        dispatch(Msg.FiltersSelected(groups.selectDistance(initialDistance?.title)))
                        loadPagingFlow()
                    }.onFailure { dispatch(Msg.LegacyFailed(it)) }
                }
                return
            }
            // The very first page must already match the chart, even when filter metadata is slow or offline.
            filterSection("Дистанция", seedDistances.map { it.value })?.let { section ->
                val groups = listOf(section)
                dispatch(Msg.FiltersLoaded(groups))
                dispatch(Msg.FiltersSelected(groups.selectDistance(initialDistance?.title)))
            }
            loadPagingFlow()
            scope.launch {
                repo.membersFilters(startId).onSuccess { remote ->
                    // Retain the chart label for the selected IDs if the remote metadata uses another spelling.
                    val filters = if (seedDistances.isEmpty()) remote
                        else remote.copy(distances = (seedDistances + remote.distances).distinctBy { it.id })
                    filtersRemote = filters
                    val uiGroups = buildUiGroups(filters)
                    // The user may already have cleared the initial selection.
                    val selected = resolveSelectedValues(state().selectedFiltersUi, "Дистанция").firstOrNull()
                    dispatch(Msg.FiltersLoaded(uiGroups))
                    dispatch(Msg.FiltersSelected(uiGroups.selectDistance(selected)))
                }.onFailure { e ->
                    errorLog(e) { "Failed to load members filters" }
                }
            }
        }

        private fun List<MembersFilterGroup>.selectDistance(title: String?): List<MembersFilterGroup> =
            if (title == null) this else map { group ->
                if (group.title != "Дистанция") group
                else group.copy(items = group.items.map { item ->
                    if (item.title == title) MembersFilterItem.Selected(title) else item
                })
            }

        private fun loadPagingFlow() {
            val current = ++generation
            scope.launch {
                if (generation != current) return@launch
                val remote = filtersRemote
                val st = state()
                val distances = resolveSelectedValues(st.selectedFiltersUi, "Дистанция")
                val groups = resolveSelectedValues(st.selectedFiltersUi, "Группа")
                if (isLegacy) {
                    val rows = legacyRows?.filterLegacyMembers(st.queryState, distances, groups) ?: return@launch
                    val done = LoadState.NotLoading(endOfPaginationReached = true)
                    val page = PagingData.from<StartMembersUi>(rows, sourceLoadStates = LoadStates(done, done, done))
                    dispatch(Msg.UpdateCount(rows.size))
                    dispatch(Msg.Loaded(flowOf(page)))
                    return@launch
                }
                val genders = resolveSelectedValues(st.selectedFiltersUi, "Пол")
                val flow = repo.pagingMembers(
                    startId = startId,
                    params = StartMembersPagingParams(
                        query = st.queryState,
                        distances = (remote?.distances ?: seedDistances).selectedIds(distances),
                        groups = remote?.groups.orEmpty().selectedIds(groups),
                        genders = genders,
                    )
                ).map {
                    it.map { d ->
                        if (generation == current && state().totalCount != d.second) dispatch(Msg.UpdateCount(d.second))
                        d.first
                    }
                }.cachedIn(scope)
                dispatch(Msg.Loaded(items = flow))
            }
        }

        private fun applyQuery(query: String) {
            scope.launch {
                dispatch(Msg.QueryApplied(query))
                loadPagingFlow()
            }
        }

        private fun applyFilters(groups: List<MembersFilterGroup>) {
            scope.launch {
                dispatch(Msg.FiltersSelected(groups))
                loadPagingFlow()
            }
        }

        private fun removeSelectedFilter(section: String, title: String) {
            scope.launch {
                val current = state().selectedFiltersUi
                val updated = current.map { group ->
                    if (group.title != section) return@map group
                    val newItems = group.items.map { item ->
                        if (item is MembersFilterItem.Selected && item.title == title) {
                            MembersFilterItem.Base(item.title)
                        } else item
                    }
                    group.copy(items = newItems)
                }
                dispatch(Msg.FiltersSelected(updated))
                loadPagingFlow()
            }
        }

        private fun buildUiGroups(filters: FiltersRemote) = listOfNotNull(
            filterSection("Дистанция", filters.distances.filter { it.id != null }.map { it.value }),
            filterSection("Пол", filters.genders.map { it.value }),
            filterSection("Группа", filters.groups.filter { it.id != null }.map { it.value }.sorted()),
        )

        private fun filterSection(title: String, labels: List<String>): MembersFilterGroup? {
            val items = labels.map(String::trim).filter(String::isNotBlank).distinct().map { MembersFilterItem.Base(it) }
            return if (items.isEmpty()) null else MembersFilterGroup(title, items)
        }

        private fun resolveSelectedValues(selected: List<MembersFilterGroup>, title: String): List<String> =
            selected.firstOrNull { it.title == title }?.items.orEmpty()
                .filterIsInstance<MembersFilterItem.Selected>().map { it.title }

        // A single group label can refer to different IDs on each distance.
        private fun List<FilterItem>.selectedIds(labels: List<String>): List<Int> =
            filter { it.value.trim() in labels }.mapNotNull { it.id }.distinct()
    }

    private sealed interface Msg {
        data object LegacyLoading : Msg
        data class LegacyFailed(val error: Throwable) : Msg
        data class Loaded(val items: Flow<PagingData<StartMembersUi>>) : Msg

        data class UpdateCount(val count: Int) : Msg
        data class FiltersLoaded(val groups: List<MembersFilterGroup>) : Msg
        data class FiltersSelected(val groups: List<MembersFilterGroup>) : Msg
        data class QueryApplied(val value: String) : Msg
    }

    private object ReducerImpl : Reducer<StartMembersStore.State, Msg> {
        override fun StartMembersStore.State.reduce(msg: Msg): StartMembersStore.State = when (msg) {
            Msg.LegacyLoading -> copy(loadingLegacy = true, legacyError = null)
            is Msg.LegacyFailed -> copy(loadingLegacy = false, legacyError = msg.error)
            is Msg.Loaded -> copy(membersItems = msg.items, loadingLegacy = false)
            is Msg.UpdateCount -> copy(totalCount = msg.count)
            is Msg.FiltersLoaded -> copy(filtersUi = msg.groups)
            is Msg.FiltersSelected -> copy(selectedFiltersUi = msg.groups)
            is Msg.QueryApplied -> copy(queryState = msg.value)
        }
    }
}

internal fun List<StartMembersUi.Single>.filterLegacyMembers(
    query: String,
    distances: List<String>,
    groups: List<String>,
): List<StartMembersUi.Single> {
    val words = query.trim().split(Regex("""\s+""")).filter(String::isNotBlank)
    return filter { row ->
        if (distances.isNotEmpty() && row.distance !in distances) return@filter false
        if (groups.isNotEmpty() && row.group !in groups) return@filter false
        words.all { word ->
            row.surname.contains(word, ignoreCase = true) || row.name.contains(word, ignoreCase = true) ||
                row.team.contains(word, ignoreCase = true) || row.group.contains(word, ignoreCase = true) ||
                row.distance.contains(word, ignoreCase = true)
        }
    }
}
