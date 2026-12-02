package com.namii.app

import com.namii.app.features.seller.messages.domain.entities.ReceivedContactMessage
import com.namii.app.features.seller.messages.domain.entities.ReceivedMessagesPage
import com.namii.app.features.seller.messages.domain.repositories.SellerMessagesRepository
import com.namii.app.features.seller.messages.domain.usecases.GetReceivedMessagesUseCase
import com.namii.app.features.seller.messages.presentation.viewmodels.SellerMessagesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SellerMessagesViewModelTest {

    private class FakeMessagesRepository : SellerMessagesRepository {
        var failNext = false
        val requestedPages = mutableListOf<Int>()
        private val all = (1..25).map {
            ReceivedContactMessage(it, "Cliente $it", "c$it@correo.com", "Mensaje número $it", "01/12/2026 10:00")
        }

        override suspend fun getReceivedMessages(page: Int, pageSize: Int): Result<ReceivedMessagesPage> {
            requestedPages += page
            if (failNext) {
                failNext = false
                return Result.failure(Exception("Sin conexión"))
            }
            val from = (page - 1) * pageSize
            val items = all.drop(from).take(pageSize)
            return Result.success(ReceivedMessagesPage(items, page, all.size, from + items.size < all.size))
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repo: FakeMessagesRepository) =
        SellerMessagesViewModel(GetReceivedMessagesUseCase(repo))

    @Test
    fun initialLoadShowsFirstPage() {
        val state = viewModel(FakeMessagesRepository()).uiState.value

        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(20, state.messages.size)
        assertEquals(25, state.total)
        assertTrue(state.hasMore)
    }

    @Test
    fun loadMoreAppendsNextPageWithoutDuplicates() {
        val vm = viewModel(FakeMessagesRepository())
        vm.loadMore()

        val state = vm.uiState.value
        assertEquals(25, state.messages.size)
        assertEquals(25, state.messages.map { it.id }.distinct().size)
        assertFalse(state.hasMore)
    }

    @Test
    fun errorStateIsShownAndRetryRecovers() {
        val repo = FakeMessagesRepository().apply { failNext = true }
        val vm = viewModel(repo)

        assertEquals("Sin conexión", vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.messages.isEmpty())

        vm.loadFirstPage()

        assertNull(vm.uiState.value.errorMessage)
        assertEquals(20, vm.uiState.value.messages.size)
    }

    @Test
    fun loadMoreFailureKeepsLoadedMessagesAndAllowsRetry() {
        val repo = FakeMessagesRepository()
        val vm = viewModel(repo)
        repo.failNext = true
        vm.loadMore()

        assertEquals(20, vm.uiState.value.messages.size)
        assertNotNull(vm.uiState.value.loadMoreError)

        vm.loadMore()
        assertEquals(25, vm.uiState.value.messages.size)
        assertEquals(listOf(1, 2, 2), repo.requestedPages)
    }
}