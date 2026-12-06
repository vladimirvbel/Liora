package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.CourseDto
import com.losindomables.liora.data.remote.dto.PagedResultDto
import com.losindomables.liora.data.remote.dto.ProductDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.math.BigDecimal

interface CatalogApiService {

    @GET("api/catalog/courses")
    suspend fun getPublishedCourses(
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("search") search: String? = null
    ): Response<List<CourseDto>>

    @GET("api/catalog/courses/{id}")
    suspend fun getCourseById(@Path("id") id: String): Response<CourseDto>

    @GET("api/v1/productos")
    suspend fun getProducts(
        @Query("page") page: Int? = null,
        @Query("size") size: Int? = null,
        @Query("sort") sort: String? = null,
        @Query("search") search: String? = null,
        @Query("sellerId") sellerId: Long? = null,
        @Query("currency") currency: String? = null,
        @Query("minPrice") minPrice: BigDecimal? = null,
        @Query("maxPrice") maxPrice: BigDecimal? = null
    ): Response<PagedResultDto<ProductDto>>

    @GET("api/v1/productos/{id}")
    suspend fun getProductById(@Path("id") id: Long): Response<ProductDto>
}
