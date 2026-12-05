package com.losindomables.liora.catalog.data

import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.domain.model.AppError

interface ProductRepository {
    suspend fun getProducts(page: Int = 0, size: Int = 10): Result<PagedResult<Product>>
    suspend fun getProduct(id: Long): Result<Product>
}