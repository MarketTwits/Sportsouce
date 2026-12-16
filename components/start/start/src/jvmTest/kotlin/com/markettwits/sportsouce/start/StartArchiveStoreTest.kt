package com.markettwits.sportsouce.start

import com.markettwits.sportsouce.start.presentation.membres.models.MembersDistance
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.markettwits.IntentAction
import com.markettwits.sportsouce.start.presentation.membres.models.*
import com.markettwits.sportsouce.start.presentation.membres.store.*
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.start.domain.StartRefundRules
import com.markettwits.sportsouce.start.domain.StartRepository
import com.markettwits.sportsouce.start.domain.mapper.StartsListItemToStartItemMapper
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStoreFactory
import com.markettwits.sportsouce.start.presentation.series.StartRelatedKind
import com.markettwits.sportsouce.start.root.RootStartScreenComponent
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import java.lang.reflect.Proxy
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class StartArchiveStoreTest {
    private fun card(id: Int) = StartsListItem(id, "Страшно добрый забег", "", "25 октября 2026",
        StartsListItem.StatusCode(3, "Регистрация"), "", "", "", false, "4 км", views = 1)
    private val archive = listOf(card(29), card(113), card(318))
    private val details = StartsListItemToStartItemMapper.mapToPartialStartItem(card(318)).copy(
        startSeries = StartItem.StartSeries.Value(3, "Парковая серия", ""),
        startArchive = StartItem.StartArchive(1, "Страшно добрый забег", ""))
    private inline fun <reified T> unused(): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        error("Unexpected ${method.name}")
    } as T

    @Test fun seriesAndArchiveLoadIndependentlyAndArchiveCanRetryWithoutReloadingDetails() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var loads = 0
        var archiveLoads = 0
        var failArchive = true
        val pending = CompletableDeferred<Unit>()
        val repository = object : StartRepository by unused<StartRepository>() {
            override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
            override suspend fun refundRules(startId: Int) = Result.success(
                StartRefundRules(startId, "", StartRefundRules.Source.Global, emptyList()))
            override suspend fun start(startId: String, relaunch: Boolean): Result<StartItem> { loads++; return Result.success(details) }
            override suspend fun startsRecommended(startId: Int) = Result.success(emptyList<StartsListItem>())
            override suspend fun isStartInFavorite(startId: String) = Result.success(false)
            override suspend fun startsSeries(seriesId: Int): Result<List<StartsListItem>> { assertEquals(3, seriesId); return Result.success(listOf(card(300))) }
            override suspend fun startsArchive(archiveId: Int): Result<List<StartsListItem>> {
                assertEquals(1, archiveId); archiveLoads++; pending.await()
                return if (failArchive) Result.failure(IllegalStateException("offline")) else Result.success(archive)
            }
        }
        val store = StartScreenStoreFactory(DefaultStoreFactory(), repository, unused<ExceptionTracker>(), unused<IntentAction>())
            .create(StartScreenInput.Id(318))
        try {
            val labels = mutableListOf<StartScreenStore.Label>()
            store.labels.onEach { labels += it }.launchIn(backgroundScope)
            runCurrent()
            assertTrue(store.state.archiveLoading)
            assertFalse(store.state.isLoading)
            assertEquals(listOf(300), store.state.startsSeries.map { it.id })
            store.accept(StartScreenStore.Intent.OnRetryArchive); runCurrent()
            assertEquals(1, archiveLoads)
            pending.complete(Unit); runCurrent()
            assertTrue(store.state.archiveError); assertNull(store.state.error)
            assertFalse(store.state.archiveLoading)
            store.accept(StartScreenStore.Intent.OnClickArchive); runCurrent()
            assertTrue(labels.none { it is StartScreenStore.Label.OnClickArchive })
            failArchive = false
            store.accept(StartScreenStore.Intent.OnRetryArchive); runCurrent()
            assertEquals(2, archiveLoads); assertEquals(1, loads)
            assertFalse(store.state.archiveError)
            store.accept(StartScreenStore.Intent.OnClickArchive); runCurrent()
            val route = labels.filterIsInstance<StartScreenStore.Label.OnClickArchive>().single()
            assertEquals(318, route.startId); assertEquals(archive, route.starts)
            assertEquals(listOf(300), store.state.startsSeries.map { it.id })
        } finally { store.dispose(); Dispatchers.resetMain() }
    }

    @Test fun startWithoutArchiveDoesNotRequestItOrExposeArchiveNavigation() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = object : StartRepository by unused<StartRepository>() {
            override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
            override suspend fun refundRules(startId: Int) = Result.success(
                StartRefundRules(startId, "", StartRefundRules.Source.Global, emptyList()))
            override suspend fun start(startId: String, relaunch: Boolean) = Result.success(details.copy(
                startArchive = null, startSeries = StartItem.StartSeries.Empty))
            override suspend fun startsRecommended(startId: Int) = Result.success(emptyList<StartsListItem>())
            override suspend fun isStartInFavorite(startId: String) = Result.success(false)
        }
        val store = StartScreenStoreFactory(DefaultStoreFactory(), repository, unused<ExceptionTracker>(), unused<IntentAction>())
            .create(StartScreenInput.Id(318))
        try {
            val labels = mutableListOf<StartScreenStore.Label>()
            store.labels.onEach { labels += it }.launchIn(backgroundScope)
            runCurrent()
            assertNull(store.state.startItem?.startArchive)
            assertFalse(store.state.archiveLoading); assertFalse(store.state.archiveError)
            assertTrue(store.state.startsArchive.isEmpty())
            store.accept(StartScreenStore.Intent.OnClickArchive)
            store.accept(StartScreenStore.Intent.OnRetryArchive); runCurrent()
            assertTrue(labels.none { it is StartScreenStore.Label.OnClickArchive })
        } finally { store.dispose(); Dispatchers.resetMain() }
    }

    @Test fun savedSeriesRoutesRemainCompatibleAndArchiveRouteRetainsItsKind() {
        val json = Json { ignoreUnknownKeys = true }
        val old = """{"starts":[],"currentStartId":318}"""
        assertEquals(StartRelatedKind.Series, json.decodeFromString<RootStartScreenComponent.Config.RelatedStarts>(old).kind)
        val archiveRoute = RootStartScreenComponent.Config.RelatedStarts(archive, 318, StartRelatedKind.Archive)
        assertEquals(archiveRoute, json.decodeFromJsonElement<RootStartScreenComponent.Config.RelatedStarts>(json.encodeToJsonElement(archiveRoute)))
    }

    @Test
    fun slugRecommendationsUseTheResolvedIdAndRetryCancelsThePreviousLoad() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val startRequests = mutableListOf<Pair<String, Boolean>>()
        val recommendationRequests = mutableListOf<Int>()
        var firstLoadCancelled = false
        val pending = CompletableDeferred<StartItem>()
        val repository = object : StartRepository by unused<StartRepository>() {
            override suspend fun start(startId: String, relaunch: Boolean): Result<StartItem> {
                startRequests += startId to relaunch
                if (!relaunch) {
                    try {
                        awaitCancellation()
                    } finally {
                        firstLoadCancelled = true
                    }
                }
                return Result.success(pending.await())
            }

            override suspend fun startsRecommended(startId: Int): Result<List<StartsListItem>> {
                recommendationRequests += startId
                return Result.success(listOf(card(29)))
            }

            override suspend fun participantInfo(startId: Int) = Result.success(StartParticipantInfo())
            override suspend fun refundRules(startId: Int) = Result.success(
                StartRefundRules(startId, "", StartRefundRules.Source.Global, emptyList()))
            override suspend fun isStartInFavorite(startId: String) = Result.success(false)
        }
        val store = StartScreenStoreFactory(DefaultStoreFactory(), repository, unused<ExceptionTracker>(), unused<IntentAction>())
            .create(StartScreenInput.Slug("trail"))
        try {
            runCurrent()
            assertEquals(listOf("trail" to false), startRequests)
            assertTrue(recommendationRequests.isEmpty())

            store.accept(StartScreenStore.Intent.OnClickRetry)
            runCurrent()
            assertTrue(firstLoadCancelled)
            assertEquals(listOf("trail" to false, "trail" to true), startRequests)
            assertTrue(recommendationRequests.isEmpty())

            pending.complete(details.copy(startArchive = null, startSeries = StartItem.StartSeries.Empty))
            runCurrent()
            assertNull(store.state.error)
            assertEquals(listOf(details.id), recommendationRequests)
            assertEquals(listOf(29), store.state.startsRecommended.map { it.id })
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    @Test fun legacyRosterSupportsSearchAndDistancesWithoutCallingPaidEndpoints() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val roster = listOf(
            StartMembersUi.Single(1, "Анна", "Иванова", "1 этап", "Ветер", "Ж18", ""),
            StartMembersUi.Single(2, "Иван", "Петров", "2 этап", "Ветер", "М18", ""),
            StartMembersUi.Single(3, "Анна", "Иванова", "2 этап", "Лично", "Ж18", ""),
        )
        var calls = 0
        val repository = object : StartRepository by unused<StartRepository>() {
            override suspend fun legacyMembers(startId: Int): Result<List<StartMembersUi.Single>> {
                assertEquals(183, startId)
                return if (++calls == 1) Result.failure(IllegalStateException("offline")) else Result.success(roster)
            }
        }
        val store = StartMembersStoreFactory(DefaultStoreFactory(), repository, 183, isLegacy = true,
            initialDistance = MembersDistance("2 этап")).create()
        try {
            fun send(intent: StartMembersStore.Intent) { store.accept(intent); runCurrent() }
            send(StartMembersStore.Intent.Init)
            assertNotNull(store.state.legacyError)
            send(StartMembersStore.Intent.Init)
            assertNull(store.state.legacyError)
            assertEquals(2, store.state.totalCount)
            send(StartMembersStore.Intent.RemoveSelectedFilter("Дистанция", "2 этап"))
            assertEquals(3, store.state.totalCount)
            val group = store.state.filtersUi.single { it.title == "Дистанция" }
            val ages = store.state.filtersUi.single { it.title == "Группа" }
            assertEquals(listOf("Ж18", "М18"), ages.items.map { it.title })
            assertEquals(listOf("1 этап", "2 этап"), group.items.map { it.title })
            send(StartMembersStore.Intent.QueryChanged("анна  ИВАНОВА"))
            assertEquals(2, store.state.totalCount)
            send(StartMembersStore.Intent.ApplyFilters(listOf(
                group.copy(items = listOf(MembersFilterItem.Selected("2 этап"))),
                ages.copy(items = listOf(MembersFilterItem.Selected("Ж18"))),
            )))
            assertEquals(1, store.state.totalCount)
            send(StartMembersStore.Intent.QueryChanged("ветер ж18"))
            assertEquals(0, store.state.totalCount)
            send(StartMembersStore.Intent.RemoveSelectedFilter("Дистанция", "2 этап"))
            assertEquals(1, store.state.totalCount)
            send(StartMembersStore.Intent.QueryChanged(""))
            assertEquals(2, store.state.totalCount)
            send(StartMembersStore.Intent.RemoveSelectedFilter("Группа", "Ж18"))
            assertEquals(3, store.state.totalCount)
            assertEquals(2, calls)
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    @Test fun legacyDetailsRouteToLocalRosterWithoutCheckingRegistrationOrRefunds() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val legacy = details.copy(
            id = 183, legacy = StartItem.Legacy("Три этапа"), startSeries = StartItem.StartSeries.Empty,
            startArchive = null, regLink = "https://example.com/expired", regOnSite = false,
            startMembersUi = listOf(StartMembersUi.Single(1, "Анна", "Иванова", "1 этап", "", "", "")),
        )
        val repository = object : StartRepository by unused<StartRepository>() {
            override suspend fun start(startId: String, relaunch: Boolean) = Result.success(legacy)
            override suspend fun startsRecommended(startId: Int) = Result.success(emptyList<StartsListItem>())
            override suspend fun isStartInFavorite(startId: String) = Result.success(false)
        }
        val store = StartScreenStoreFactory(DefaultStoreFactory(), repository, unused<ExceptionTracker>(), unused<IntentAction>())
            .create(StartScreenInput.Id(183))
        try {
            val labels = mutableListOf<StartScreenStore.Label>()
            store.labels.onEach { labels += it }.launchIn(backgroundScope)
            runCurrent()
            store.accept(StartScreenStore.Intent.OnClickRegistration)
            store.accept(StartScreenStore.Intent.OnRetryRefundRules)
            store.accept(StartScreenStore.Intent.OnRetryParticipantInfo)
            store.accept(StartScreenStore.Intent.OnClickMembers())
            runCurrent()
            assertEquals(StartScreenStore.Label.OnClickMembers(183, isLegacy = true), labels.single())
            val distance = MembersDistance("1 этап")
            store.accept(StartScreenStore.Intent.OnClickMembers(distance))
            runCurrent()
            assertEquals(StartScreenStore.Label.OnClickMembers(183, true, distance), labels.last())
            val route = RootStartScreenComponent.Config.StartMembers(183, isLegacy = true)
            val filtered = route.copy(distance = distance)
            assertEquals(filtered, Json.decodeFromJsonElement<RootStartScreenComponent.Config.StartMembers>(
                Json.encodeToJsonElement(filtered)))
            val saved = Json.encodeToJsonElement(route).jsonObject
            assertEquals(setOf("startId", "isLegacy"), saved.keys)
            assertEquals(route, Json.decodeFromJsonElement<RootStartScreenComponent.Config.StartMembers>(saved))
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }
}
