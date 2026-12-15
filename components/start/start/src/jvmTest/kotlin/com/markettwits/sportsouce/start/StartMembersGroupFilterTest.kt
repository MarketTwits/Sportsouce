package com.markettwits.sportsouce.start

import androidx.paging.PagingData
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.sportsouce.start.domain.FilterItem
import com.markettwits.sportsouce.start.domain.FiltersRemote
import com.markettwits.sportsouce.start.domain.StartMembersPagingParams
import com.markettwits.sportsouce.start.domain.StartRepository
import com.markettwits.sportsouce.start.presentation.membres.models.MembersFilterItem
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import com.markettwits.sportsouce.start.presentation.membres.store.StartMembersStore
import com.markettwits.sportsouce.start.presentation.membres.store.StartMembersStoreFactory
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class StartMembersGroupFilterTest {
    @Test
    fun sharedLabelsSendEveryMatchingIdAndCanBeRemovedIndependently() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val requests = mutableListOf<StartMembersPagingParams>()
        val unused = Proxy.newProxyInstance(StartRepository::class.java.classLoader, arrayOf(StartRepository::class.java)) {
            _, method, _ -> error("Unexpected ${method.name}")
        } as StartRepository
        val repository = object : StartRepository by unused {
            override suspend fun membersFilters(startId: Int) = Result.success(
                FiltersRemote(
                    cities = emptyList(),
                    distances = listOf(FilterItem("Общая", 12, 418)),
                    genders = listOf(FilterItem("Женский", 5)),
                    groups = listOf(FilterItem("Общая", 3, 2194), FilterItem("Общая ", 5, 2205),
                        FilterItem("Ж2", 4, 1915), FilterItem(" ", 0, 7), FilterItem("Без ID", 0)),
                    teams = emptyList(),
                )
            )
            override fun pagingMembers(
                startId: Int,
                params: StartMembersPagingParams,
            ): Flow<PagingData<Pair<StartMembersUi, Int>>> {
                requests += params
                return emptyFlow()
            }
        }
        val store = StartMembersStoreFactory(DefaultStoreFactory(), repository, 309).create()
        try {
            fun send(intent: StartMembersStore.Intent) { store.accept(intent); runCurrent() }
            send(StartMembersStore.Intent.Init)
            val filters = store.state.filtersUi
            val groups = filters.single { it.title == "Группа" }
            assertEquals(listOf("Ж2", "Общая"), groups.items.map { it.title })
            send(StartMembersStore.Intent.ApplyFilters(filters.map { section ->
                section.copy(items = section.items.map { MembersFilterItem.Selected(it.title) })
            }))
            send(StartMembersStore.Intent.QueryChanged("Анна"))
            val expected = StartMembersPagingParams("Анна", listOf(418), listOf("Женский"), listOf(2194, 2205, 1915))
            assertEquals(expected, requests.last())
            send(StartMembersStore.Intent.RemoveSelectedFilter("Группа", "Общая"))
            assertEquals(expected.copy(groups = listOf(1915)), requests.last())
            send(StartMembersStore.Intent.ResetFilters(filters))
            assertEquals(StartMembersPagingParams(query = "Анна"), requests.last())
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }
}
