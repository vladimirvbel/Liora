package com.losindomables.liora.ui.catalog

import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.catalog.domain.ProductType
import com.losindomables.liora.domain.model.AppError
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fakeRepository = FakeTestProductRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading and transitions to Success`() = runTest(testDispatcher) {
        val product = Product(
            id = 1L,
            type = ProductType.GARMENT,
            name = "Vestido",
            description = "Desc",
            category = "General",
            price = BigDecimal.TEN,
            currency = "MXN",
            stock = 5,
            sizes = emptyList(),
            images = emptyList(),
            sellerName = "Seller",
            active = true
        )
        fakeRepository.getProductsResult = Result.success(
            PagedResult(listOf(product), page = 0, size = 10, totalElements = 1L, totalPages = 1, last = true)
        )

        val viewModel = CatalogViewModel(fakeRepository)

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertEquals(1, (state as UiState.Success).data.size)
        assertEquals("Vestido", state.data[0].name)
    }

    @Test
    fun `initial state transitions to Error on failure and retry reloads`() = runTest(testDispatcher) {
        fakeRepository.getProductsResult = Result.failure(RuntimeException("No connection"))

        val viewModel = CatalogViewModel(fakeRepository)

        testDispatcher.scheduler.advanceUntilIdle()

        val errorState = viewModel.uiState.value
        assertTrue(errorState is UiState.Error)
        assertTrue((errorState as UiState.Error).error is AppError.NetworkError)

        fakeRepository.getProductsResult = Result.success(
            PagedResult(emptyList(), page = 0, size = 10, totalElements = 0L, totalPages = 0, last = true)
        )
        viewModel.retry()

        testDispatcher.scheduler.advanceUntilIdle()

        val successState = viewModel.uiState.value
        assertTrue(successState is UiState.Success)
        assertTrue((successState as UiState.Success).data.isEmpty())
    }

    @Test
    fun `refresh triggers reload and resets isRefreshing state`() = runTest(testDispatcher) {
        val viewModel = CatalogViewModel(fakeRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        val updatedProduct = Product(
            id = 2L,
            type = ProductType.GARMENT,
            name = "Nuevo Producto",
            description = "Desc",
            category = "General",
            price = BigDecimal.ONE,
            currency = "MXN",
            stock = 1,
            sizes = emptyList(),
            images = emptyList(),
            sellerName = "Seller",
            active = true
        )
        fakeRepository.getProductsResult = Result.success(
            PagedResult(listOf(updatedProduct), page = 0, size = 10, totalElements = 1L, totalPages = 1, last = true)
        )

        viewModel.refresh()

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertEquals("Nuevo Producto", (state as UiState.Success).data[0].name)
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun `loadNextPage appends items when not on last page`() = runTest(testDispatcher) {
        val prod1 = createProduct(1L, "Prod 1")
        val prod2 = createProduct(2L, "Prod 2")

        fakeRepository.pageToResultMap[0] = PagedResult(listOf(prod1), page = 0, size = 1, totalElements = 2L, totalPages = 2, last = false)
        fakeRepository.pageToResultMap[1] = PagedResult(listOf(prod2), page = 1, size = 1, totalElements = 2L, totalPages = 2, last = true)

        val viewModel = CatalogViewModel(fakeRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value as UiState.Success
        assertEquals(1, state.data.size)
        assertEquals("Prod 1", state.data[0].name)
        assertFalse(viewModel.isLastPage)

        viewModel.loadNextPage()
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value as UiState.Success
        assertEquals(2, state.data.size)
        assertEquals("Prod 1", state.data[0].name)
        assertEquals("Prod 2", state.data[1].name)
        assertTrue(viewModel.isLastPage)
    }

    @Test
    fun `loadNextPage does nothing when isLastPage is true`() = runTest(testDispatcher) {
        val prod1 = createProduct(1L, "Prod 1")
        fakeRepository.pageToResultMap[0] = PagedResult(listOf(prod1), page = 0, size = 10, totalElements = 1L, totalPages = 1, last = true)

        val viewModel = CatalogViewModel(fakeRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.isLastPage)

        viewModel.loadNextPage()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as UiState.Success
        assertEquals(1, state.data.size)
    }

    private fun createProduct(id: Long, name: String) = Product(
        id = id,
        type = ProductType.GARMENT,
        name = name,
        description = "Desc",
        category = "Cat",
        price = BigDecimal.TEN,
        currency = "MXN",
        stock = 1,
        sizes = emptyList(),
        images = emptyList(),
        sellerName = "Seller",
        active = true
    )
}

private class FakeTestProductRepository : ProductRepository {
    var getProductsResult: Result<PagedResult<Product>> = Result.success(
        PagedResult(emptyList(), 0, 10, 0, 0, true)
    )
    val pageToResultMap = mutableMapOf<Int, PagedResult<Product>>()
    var getProductResult: Result<Product>? = null

    override suspend fun getProducts(page: Int, size: Int): Result<PagedResult<Product>> {
        val customResult = pageToResultMap[page]
        return if (customResult != null) {
            Result.success(customResult)
        } else {
            getProductsResult
        }
    }

    override suspend fun getProduct(id: Long): Result<Product> {
        return getProductResult ?: Result.failure(IllegalStateException("Not set"))
    }
}
