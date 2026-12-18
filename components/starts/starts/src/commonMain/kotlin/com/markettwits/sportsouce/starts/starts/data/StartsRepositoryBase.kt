package com.markettwits.sportsouce.starts.starts.data

import com.arkivanov.decompose.value.MutableValue
import com.markettwits.cahce.Cache
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.log.LogTagProvider
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.start.search.filter.data.mapper.StartFilterDomainToRemoteMapper
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.filter.presentation.store.sortSelection
import com.markettwits.sportsouce.starts.common.domain.*
import com.markettwits.sportsouce.starts.starts.domain.StartsRepository
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsTabUiState
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class StartsRepositoryBase(
    private val service: SportSauceStartsApi,
    private val cache: Cache<StartsTabsCacheModel>,
    private val exceptionTracker: ExceptionTracker,
    private val settings: Cache<StartFilterUi>,
) : StartsRepository, LogTagProvider {

    override val tag: String = "StartsRepositoryBase"

    override val starts: MutableValue<StartsUiState> = MutableValue(StartsUiState.Loading)

    // Requests for different tabs may finish in any order. Serialize cache merges and
    // coalesce work for the same tab without blocking another tab's refresh.
    private val filterMapper = StartFilterDomainToRemoteMapper.Base()
    private val tabLocks = List(StartsTab.entries.size) { Mutex() }
    private val cacheLock = Mutex()
    private val refreshingTabs = mutableSetOf<Int>()

    override suspend fun starts(forced: Boolean, page: Int) =
        refresh(StartsTab.fromPage(page), forced)

    override suspend fun applyPersonalFilter(filter: StartFilterUi) {
        if (filter.hasInvalidPeriod) return
        refresh(StartsTab.PERSONAL, forced = false, replacement = filter.selections())
    }

    private suspend fun refresh(tab: StartsTab, forced: Boolean, replacement: StartFilterUi? = null) {
        val lock = tabLocks[tab.page]
        if (replacement != null) {
            // Applying a new selection must never join a request for the previous one.
            lock.lock()
        } else if (!lock.tryLock()) {
            if (!forced) return
            val current = starts.value as? StartsUiState.Success
            if (current?.tabs?.get(tab.page)?.isLoading == true) {
                // A manual pull can join the existing fresh request and show its indicator.
                refreshingTabs.add(tab.page)
                starts.value = current.copy(isRefreshing = true)
                return
            }
            // Let an append finish before a manual refresh replaces its loaded window.
            lock.lock()
        }
        try {
            val cached = cache.get() ?: StartsTabsCacheModel()
            val filter = if (tab == StartsTab.PERSONAL) {
                if (replacement == null) settings.get()
                else replacement.takeUnless { it.filterIsEmpty() }.also {
                    if (it == null) settings.clear() else settings.set(value = it)
                }
            } else null
            val currentState = ensureSuccessState(cached)
            if (tab == StartsTab.PERSONAL && filter == null) {
                starts.value = currentState.updateTab(tab) {
                    StartsTabUiState(isInitialized = true, endReached = true)
                }
                if (cached.personalFilter != null) saveTab(tab, emptyList(), null)
                return
            }
            if (forced) refreshingTabs.add(tab.page)
            val previous = currentState.tabs[tab.page]
            val rows = when {
                previous.personalFilter == filter -> previous.items
                cached.personalFilter == filter -> cached.personal
                else -> emptyList()
            }
            starts.value = currentState.updateTab(tab) { state ->
                state.copy(
                    items = rows,
                    personalFilter = filter,
                    endReached = state.personalFilter == filter && state.endReached,
                    isLoading = true,
                    // Keep the current notice until this request resolves. New criteria start fresh.
                    error = state.error.takeIf { state.personalFilter == filter },
                    appendError = null,
                    isInitialized = true,
                )
            }.copy(isRefreshing = refreshingTabs.isNotEmpty())

            // Revalidate the loaded window so returning to a scrolled list does not
            // shrink it back to the first page and move the user's scroll position.
            val limit = maxOf(STARTS_PAGE_SIZE, rows.size)
            val items = loadPage(tab, filter, offset = 0, limit = limit)
            val updatedCache = saveTab(tab, items, filter)
            starts.value = ensureSuccessState(updatedCache)
            updateTab(tab) {
                it.copy(
                    items = items,
                    error = null,
                    endReached = items.size < limit,
                    isInitialized = true,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            report(error)
            val current = starts.value as? StartsUiState.Success
            if (current != null) {
                updateTab(tab) {
                    it.copy(error = if (it.items.isEmpty() || tab == StartsTab.PERSONAL) error.mapToSauceError() else null)
                }
            } else {
                starts.value = StartsUiState.Failed(error.mapToSauceError())
            }
        } finally {
            refreshingTabs.remove(tab.page)
            updateTab(tab) { it.copy(isLoading = false, isAppending = false) }
            lock.unlock()
        }
    }

    override suspend fun loadNext(page: Int) {
        val tab = StartsTab.fromPage(page)
        val lock = tabLocks[tab.page]
        if (!lock.tryLock()) return
        try {
            val currentState = starts.value as? StartsUiState.Success ?: return
            val tabState = currentState.tabs[tab.page]
            if (!tabState.isInitialized || tabState.isLoading || tabState.error != null || tabState.endReached || tabState.items.isEmpty()) return
            updateTab(tab) { it.copy(isAppending = true) }
            val pageItems = loadPage(tab, tabState.personalFilter, offset = tabState.items.size)
            val merged = (tabState.items + pageItems).distinctBy(StartsListItem::id)
            val updatedCache = saveTab(tab, merged, tabState.personalFilter)
            starts.value = ensureSuccessState(updatedCache)
            updateTab(tab) {
                it.copy(
                    items = merged,
                    appendError = null,
                    endReached = pageItems.size < STARTS_PAGE_SIZE || merged.size == tabState.items.size,
                    isInitialized = true,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            report(error)
            updateTab(tab) {
                it.copy(appendError = error.mapToSauceError())
            }
        } finally {
            updateTab(tab) { it.copy(isAppending = false) }
            lock.unlock()
        }
    }

    private suspend fun saveTab(tab: StartsTab, items: List<StartsListItem>, filter: StartFilterUi?): StartsTabsCacheModel =
        cacheLock.withLock {
            val updated = (cache.get() ?: StartsTabsCacheModel()).withTabItems(tab, items, filter)
            cache.set(value = updated)
            updated
        }

    private fun updateTab(tab: StartsTab, transform: (StartsTabUiState) -> StartsTabUiState) {
        val current = starts.value as? StartsUiState.Success ?: return
        starts.value = current.updateTab(tab, transform = transform)
            .copy(isRefreshing = refreshingTabs.isNotEmpty())
    }

    private suspend fun loadPage(
        tab: StartsTab,
        filter: StartFilterUi?,
        offset: Int,
        limit: Int = STARTS_PAGE_SIZE,
    ): List<StartsListItem> = StartsPagingSource(
        startsApi = service,
        params = if (filter == null) tab.params else StartsPagingParams(
            // Paging owns the limit and offset. Search normally requests one fixed window.
            additionalParameters = filterMapper.map(filter, "", filter.sortSelection()) - "maxResultCount",
        ),
    ).load(offset = offset, limit = limit)

    private fun ensureSuccessState(cacheModel: StartsTabsCacheModel): StartsUiState.Success {
        val currentState = starts.value as? StartsUiState.Success
        if (currentState != null) {
            return currentState
        }
        return StartsUiState.Success(
            tabs = StartsTab.entries.map { tab ->
                val items = cacheModel.itemsFor(tab)
                StartsTabUiState(
                    items = items,
                    isLoading = false,
                    isAppending = false,
                    error = null,
                    endReached = items.isNotEmpty() && items.size < STARTS_PAGE_SIZE,
                    isInitialized = items.isNotEmpty(),
                )
            }
        )
    }

    private fun StartsUiState.Success.updateTab(
        tab: StartsTab,
        isRefreshing: Boolean = this.isRefreshing,
        transform: (StartsTabUiState) -> StartsTabUiState,
    ): StartsUiState.Success {
        val updatedTabs = tabs.toMutableList()
        updatedTabs[tab.page] = transform(updatedTabs[tab.page])
        return copy(tabs = updatedTabs, isRefreshing = isRefreshing)
    }

    private fun StartsTabsCacheModel.itemsFor(tab: StartsTab): List<StartsListItem> = when (tab) {
        StartsTab.MAIN -> main
        StartsTab.ACTUAL -> actual
        StartsTab.PAST -> past
        StartsTab.PREVIEW -> preview
        StartsTab.PERSONAL -> emptyList() // Read preferences before exposing any saved cards.
    }

    private fun StartsTabsCacheModel.withTabItems(
        tab: StartsTab,
        items: List<StartsListItem>,
        filter: StartFilterUi?,
    ): StartsTabsCacheModel = when (tab) {
        StartsTab.MAIN -> copy(main = items)
        StartsTab.ACTUAL -> copy(actual = items)
        StartsTab.PAST -> copy(past = items)
        StartsTab.PREVIEW -> copy(preview = items)
        StartsTab.PERSONAL -> copy(personal = items, personalFilter = filter)
    }

    private fun report(error: Throwable) {
        exceptionTracker.reportException(error)
    }

    private enum class StartsTab(
        val page: Int,
        val params: StartsPagingParams,
    ) {
        MAIN(
            page = 0,
            params = StartsPagingParams(
                isMain = true,
                openFirst = true,
            )
        ),
        ACTUAL(
            page = 1,
            params = StartsPagingParams(
                isGroup = true,
                statuses = listOf(StartStatus.REGISTRATION_OPEN, StartStatus.ANNOUNCEMENT),
            )
        ),
        PAST(
            page = 2,
            params = StartsPagingParams(
                isGroup = true,
                statuses = listOf(StartStatus.ENDED),
            )
        ),
        PREVIEW(
            page = 3,
            params = StartsPagingParams(
                isGroup = true,
                statuses = listOf(StartStatus.ANNOUNCEMENT),
            )
        ),
        PERSONAL(StartsRepository.PERSONAL_PAGE, StartsPagingParams());

        companion object {
            fun fromPage(page: Int): StartsTab = entries.firstOrNull { it.page == page } ?: ACTUAL
        }
    }
}
