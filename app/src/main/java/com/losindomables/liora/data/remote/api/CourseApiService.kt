package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.CourseDto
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

    @GET("api/courses")
    suspend fun getMyCourses(): Response<List<CourseDto>>

    @Multipart
    @POST("api/courses")
    suspend fun createCourse(
        @Part("data") data: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): Response<CourseDto>

    @GET("api/courses/{id}")
    suspend fun getCourseById(@Path("id") id: String): Response<CourseDto>

    @Multipart
    @PUT("api/courses/{id}")
    suspend fun updateCourse(
        @Path("id") id: String,
        @Part("data") data: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): Response<CourseDto>

    @PUT("api/courses/{id}/publish")
    suspend fun publishCourse(@Path("id") id: String): Response<CourseDto>
}
