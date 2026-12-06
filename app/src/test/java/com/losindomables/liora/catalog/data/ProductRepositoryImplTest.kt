package com.losindomables.liora.catalog.data

import com.losindomables.liora.data.remote.api.CatalogApiService
import com.losindomables.liora.data.remote.dto.CourseDto
import com.losindomables.liora.data.remote.dto.PagedResultDto
import com.losindomables.liora.data.remote.dto.ProductDto
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.domain.error.AppException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class ProductRepositoryImplTest {

    private val fakeApiService = FakeCatalogApiService()
    private val fakeErrorMapper = FakeErrorMapper()
    private val testDispatcher = UnconfinedTestDispatcher()

    private val repository = ProductRepositoryImpl(
        apiService = fakeApiService,
        errorMapper = fakeErrorMapper,
        ioDispatcher = testDispatcher
    )

    @Test
    fun `getProducts returns success when api call succeeds`() = runTest {
        val pagedDto = PagedResultDto(
            items = listOf(ProductDto(id = 1L, name = "Falda Elegante")),
            page = 0,
            size = 10,
            totalElements = 1L,
            totalPages = 1,
            last = true
        )
        fakeApiService.getProductsResponse = Response.success(pagedDto)

        val result = repository.getProducts(page = 0, size = 10)

        assertTrue(result.isSuccess)
        val pagedResult = result.getOrNull()!!
        assertEquals(1, pagedResult.items.size)
        assertEquals("Falda Elegante", pagedResult.items[0].name)
    }

    @Test
    fun `getProducts returns failure with AppError when HTTP error occurs`() = runTest {
        val errorResponse = Response.error<PagedResultDto<ProductDto>>(
            500,
            "{}".toResponseBody("application/json".toMediaTypeOrNull())
        )
        fakeApiService.getProductsResponse = errorResponse
        fakeErrorMapper.httpErrorToReturn = AppError.Server(500)

        val result = repository.getProducts(page = 0, size = 10)

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is AppException)
        assertEquals(AppError.Server(500), (exception as AppException).appError)
    }

    @Test
    fun `getProducts returns failure with AppError Network when exception is thrown`() = runTest {
        val networkException = IOException("No internet connection")
        fakeApiService.exceptionToThrow = networkException
        fakeErrorMapper.exceptionErrorToReturn = AppError.Network(networkException)

        val result = repository.getProducts(page = 0, size = 10)

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is AppException)
        assertEquals(AppError.Network(networkException), (exception as AppException).appError)
    }

    @Test
    fun `getProduct returns success when product exists`() = runTest {
        val productDto = ProductDto(id = 42L, name = "Camisa de Lino")
        fakeApiService.getProductByIdResponse = Response.success(productDto)

        val result = repository.getProduct(42L)

        assertTrue(result.isSuccess)
        val product = result.getOrNull()!!
        assertEquals(42L, product.id)
        assertEquals("Camisa de Lino", product.name)
    }

    @Test
    fun `getProducts returns Server error when body is null`() = runTest {
        fakeApiService.getProductsResponse = Response.success(null)

        val result = repository.getProducts(page = 0, size = 10)

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is AppException)
        assertEquals(AppError.Server(200), (exception as AppException).appError)
    }

    @Test
    fun `getProduct returns NotFound error when body is null`() = runTest {
        fakeApiService.getProductByIdResponse = Response.success(null)

        val result = repository.getProduct(99L)

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is AppException)
        assertEquals(AppError.NotFound, (exception as AppException).appError)
    }
}

private class FakeCatalogApiService : CatalogApiService {
    var getProductsResponse: Response<PagedResultDto<ProductDto>>? = null
    var getProductByIdResponse: Response<ProductDto>? = null
    var exceptionToThrow: Exception? = null

    override suspend fun getPublishedCourses(page: Int?, limit: Int?, search: String?): Response<List<CourseDto>> {
        throw NotImplementedError()
    }

    override suspend fun getCourseById(id: String): Response<CourseDto> {
        throw NotImplementedError()
    }

    override suspend fun getProducts(
        page: Int?,
        size: Int?,
        sort: String?,
        search: String?,
        sellerId: Long?,
        currency: String?,
        minPrice: BigDecimal?,
        maxPrice: BigDecimal?
    ): Response<PagedResultDto<ProductDto>> {
        exceptionToThrow?.let { throw it }
        return getProductsResponse ?: Response.success(PagedResultDto(emptyList()))
    }

    override suspend fun getProductById(id: Long): Response<ProductDto> {
        exceptionToThrow?.let { throw it }
        return getProductByIdResponse ?: Response.success(ProductDto(id = id))
    }
}

private class FakeErrorMapper : ErrorMapper {
    var httpErrorToReturn: AppError = AppError.Unknown()
    var exceptionErrorToReturn: AppError = AppError.Unknown()

    override fun mapHttpError(response: Response<*>): AppError = httpErrorToReturn
    override fun mapException(exception: Throwable): AppError = exceptionErrorToReturn
}
