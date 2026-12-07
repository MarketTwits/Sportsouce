package com.markettwits.sportsouce.start

import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.*
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.presentation.album.domain.*
import com.markettwits.sportsouce.start.presentation.album.presentation.components.*
import com.markettwits.sportsouce.start.presentation.album.presentation.store.StartAlbumStoreFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class AlbumScrollbarInteractionTest {
    @BeforeTest fun setMain() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun resetMain() { Dispatchers.resetMain() }

    @Test fun thumbSeeksUnloadedPagesAndReleasesBothEdgesWithoutLatching() = java.awt.EventQueue.invokeAndWait {
        val photoCount = 3000
        val finalPage = CompletableDeferred<Unit>()
        val requests = mutableListOf<Int>()
        var failedOffset: Int? = null
        val pending = mutableListOf<CompletableDeferred<Unit>>()
        val repository = object : StartAlbumRepository {
            override suspend fun album(albumId: Int) = StartAlbumDetails("Альбом", "Трейл", "", photoCount, emptyList())
            override suspend fun photos(albumId: Int, offset: Int, limit: Int, tags: List<String>): AlbumPhotosPage {
                requests += offset
                if (offset + limit >= photoCount) finalPage.await()
                else CompletableDeferred<Unit>().also { pending += it }.await()
                if (offset > 1000 && failedOffset == null) {
                    failedOffset = offset
                    error("offline")
                }
                return AlbumPhotosPage(List((photoCount - offset).coerceIn(0, limit)) { AlbumPhoto(offset + it, "") }, photoCount)
            }
        }
        val store = StartAlbumStoreFactory(DefaultStoreFactory(), repository).create(emptyList(), 27)
        val states = store.stateFlow
        lateinit var grid: LazyGridState
        lateinit var bounce: AlbumOverscrollEffect
        lateinit var photos: LazyPagingItems<AlbumPhoto>
        val sceneHeight = 900
        try {
            ImageComposeScene(width = 390, height = sceneHeight) {
                val model by states.collectAsState()
                SauceTheme {
                    grid = rememberLazyGridState()
                    bounce = remember { AlbumOverscrollEffect() }
                    photos = model.photos.collectAsLazyPagingItems()
                    PagedAlbumContent(model, photos, {}, {}, gridState = grid, overscroll = bounce)
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun frames(count: Int = 12) { repeat(count) { time += 16_000_000L; scene.render(time).close(); pending.toList().also { pending.clear() }.forEach { it.complete(Unit) } } }
                fun until(message: String, condition: () -> Boolean) {
                    repeat(160) { frames(1); if (condition()) return }
                    fail("$message; grid=${grid.firstVisibleItemIndex}:${grid.firstVisibleItemScrollOffset}, forward=${grid.canScrollForward}, loadState=${photos.loadState}, bounce=${bounce.offset}, requests=$requests")
                }
                fun nodes(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::nodes)
                fun thumb() = scene.semanticsOwners.flatMap { nodes(it.unmergedRootSemanticsNode) }
                    .first { "Прокрутка фотоальбома" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                fun pointer(type: PointerEventType, point: Offset) {
                    time += 16_000_000L
                    scene.sendPointerEvent(type, point, type = PointerType.Touch, timeMillis = time / 1_000_000)
                    frames(2)
                }
                until("Initial page") { photos.itemCount == photoCount && grid.layoutInfo.totalItemsCount > photoCount }
                frames()
                val first = thumb().boundsInRoot.center
                pointer(PointerEventType.Press, first)
                pointer(PointerEventType.Move, first + Offset(0f, 380f))
                pointer(PointerEventType.Release, first + Offset(0f, 380f))
                until("Jump must load near the new viewport") { grid.firstVisibleItemIndex > 1000 && requests.any { it > 1000 } }
                fun retryButton(): SemanticsNode? = scene.semanticsOwners.flatMap { nodes(it.unmergedRootSemanticsNode) }
                    .firstOrNull { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == "Повторить" } }
                until("A failed distant page must expose retry in the current viewport") { retryButton() != null }
                var retry = checkNotNull(retryButton())
                while (!retry.config.contains(SemanticsActions.OnClick)) retry = checkNotNull(retry.parent)
                assertTrue(retry.config[SemanticsActions.OnClick].action!!.invoke())
                until("Retry restores the same page") {
                    retryButton() == null && requests.count { it == failedOffset } == 2 &&
                        photos.itemSnapshotList.items.any { it.id == failedOffset }
                }
                assertTrue(requests.size < 15, "A jump must not fetch every preceding page: $requests")
                assertEquals(0f, bounce.offset, .1f)
                frames()
                val middle = thumb().boundsInRoot.center
                val lowerEdge = middle.copy(y = sceneHeight - 1f)
                pointer(PointerEventType.Press, middle)
                pointer(PointerEventType.Move, lowerEdge)
                until("The viewport reaches the end while the final page is still loading") {
                    !grid.canScrollForward && photos.loadState.append is LoadState.Loading
                }
                assertEquals(0f, bounce.offset, "Placeholders are not the loaded bottom edge")
                finalPage.complete(Unit)
                until("The final photos must be loaded at the bottom of the grid") {
                    !grid.canScrollForward && (photos.loadState.append as? LoadState.NotLoading)?.endOfPaginationReached == true
                }
                until("The held thumb must use bottom resistance without another pointer event") { bounce.offset < 0f }
                pointer(PointerEventType.Release, lowerEdge)
                until("The bottom stretch must settle after release") { bounce.offset == 0f && !bounce.isInProgress }
                val bottom = thumb().boundsInRoot.center
                val upperEdge = bottom.copy(y = 1f)
                pointer(PointerEventType.Press, bottom)
                pointer(PointerEventType.Move, upperEdge)
                until("Return to first edge") { !grid.canScrollBackward }
                until("Thumb drag must use the gallery's top resistance") { bounce.offset > 0f }
                pointer(PointerEventType.Release, upperEdge)
                until("The top stretch must settle after release") { bounce.offset == 0f && !bounce.isInProgress }
                // Ordinary photo-area scrolling must still work after a complete thumb round trip.
                pointer(PointerEventType.Press, Offset(195f, 650f))
                repeat(10) { pointer(PointerEventType.Move, Offset(195f, 650f - (it + 1) * 30f)) }
                pointer(PointerEventType.Release, Offset(195f, 350f)); frames(30)
                assertTrue(grid.canScrollBackward)
            }
        } finally { store.dispose() }
    }
}
