package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.CourseDto
import com.losindomables.liora.data.remote.dto.PagedResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path

interface CourseApiService {

    @GET("api/v1/me/cursos")
    suspend fun getMyCourses(): Response<PagedResponseDto<CourseDto>>

    @Multipart
    @POST("api/v1/cursos")
    suspend fun createCourse(
        @Part("data") data: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): Response<CourseDto>

    @GET("api/v1/cursos/{id}")
    suspend fun getCourseById(@Path("id") id: String): Response<CourseDto>

    @Multipart
    @PUT("api/v1/cursos/{id}")
    suspend fun updateCourse(
        @Path("id") id: String,
        @Part("data") data: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): Response<CourseDto>

    @PUT("api/v1/cursos/{id}/publish")
    suspend fun publishCourse(@Path("id") id: String): Response<CourseDto>
}
