package com.losindomables.liora.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CourseDto(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("price") val price: Double,
    @SerializedName("instructorId") val instructorId: String,
    @SerializedName("instructorName") val instructorName: String?,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String?,
    @SerializedName("published") val published: Boolean,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("updatedAt") val updatedAt: String,
    @SerializedName("lessons") val lessons: List<LessonDto>? = null
)

data class LessonDto(
    @SerializedName("id") val id: String,
    @SerializedName("courseId") val courseId: String?,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String?,
    @SerializedName("videoUrl") val videoUrl: String?,
    @SerializedName("order") val order: Int
)

data class CreateCourseRequestDto(
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("price") val price: Double
)
