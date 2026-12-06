package com.losindomables.liora.catalog.data

import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.data.remote.api.CatalogApiService
import com.losindomables.liora.data.remote.dto.toDomain
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.domain.error.AppException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Implementación remota de [ProductRepository] que consulta la API a través de [CatalogApiService].
 * Captura excepciones de red y errores HTTP envolviéndolos en un [Result.failure] con [AppException].
 */
class ProductRepositoryImpl(
    private val apiService: CatalogApiService,
    private val errorMapper: ErrorMapper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ProductRepository {

    override suspend fun getProducts(page: Int, size: Int): Result<PagedResult<Product>> =
        withContext(ioDispatcher) {
            try {
                val response = apiService.getProducts(page = page, size = size)
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        val pagedDomain = body.toDomain { it.toDomain() }
                        Result.success(pagedDomain)
                    } else {
                        Result.failure(IllegalStateException("Cuerpo de respuesta vacío del servidor."))
                    }
                } else {
                    val appError = errorMapper.mapHttpError(response)
                    Result.failure(AppException(appError))
                }
            } catch (e: Exception) {
                val appError = errorMapper.mapException(e)
                Result.failure(AppException(appError))
            }
        }

    override suspend fun getProduct(id: Long): Result<Product> =
        withContext(ioDispatcher) {
            try {
                val response = apiService.getProductById(id)
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        Result.success(body.toDomain())
                    } else {
                        Result.failure(IllegalStateException("Producto no encontrado o respuesta vacía."))
                    }
                } else {
                    val appError = errorMapper.mapHttpError(response)
                    Result.failure(AppException(appError))
                }
            } catch (e: Exception) {
                val appError = errorMapper.mapException(e)
                Result.failure(AppException(appError))
            }
        }
}
