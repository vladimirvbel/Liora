package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.CourseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface CatalogApiService {

    @GET("api/catalog/courses")
    suspend fun getPublishedCourses(
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("search") search: String? = null
    ): Response<List<CourseDto>>

    @GET("api/catalog/courses/{id}")
    suspend fun getCourseById(@Path("id") id: String): Response<CourseDto>
}
