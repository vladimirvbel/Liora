package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.CourseDto
import com.losindomables.liora.data.remote.dto.PagedResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Lectura de cursos. La creación vive en [SellerApiService]: el backend recibe JSON
 * (el archivo va directo a Cloudinary), no multipart.
 */
interface CourseApiService {

    @GET("api/v1/me/cursos")
    suspend fun getMyCourses(): Response<PagedResponseDto<CourseDto>>

    @GET("api/v1/cursos/{id}")
    suspend fun getCourseById(@Path("id") id: String): Response<CourseDto>
}
