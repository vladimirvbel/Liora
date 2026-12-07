package com.losindomables.liora.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * `CourseResponse` del backend (C-01, C-03, C-04, C-06): listados y alta de cursos.
 * No incluye videos ni materiales. Todos los campos son tolerantes a `null`.
 */
data class CourseDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("level") val level: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("coverUrl") val coverUrl: String? = null,
    @SerializedName("sellerId") val sellerId: Long? = null,
    @SerializedName("sellerName") val sellerName: String? = null,
    @SerializedName("published") val published: Boolean? = null,
    @SerializedName("lessonsCount") val lessonsCount: Long? = null,
    @SerializedName("totalDurationSeconds") val totalDurationSeconds: Long? = null,
    @SerializedName("materialsCount") val materialsCount: Long? = null,
    @SerializedName("createdAt") val createdAt: String? = null
)

/** `CourseDetailResponse` (C-02): vista previa pública con temario, sin videos. */
data class CourseDetailDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("level") val level: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("coverUrl") val coverUrl: String? = null,
    @SerializedName("sellerId") val sellerId: Long? = null,
    @SerializedName("sellerName") val sellerName: String? = null,
    @SerializedName("published") val published: Boolean? = null,
    @SerializedName("lessonsCount") val lessonsCount: Long? = null,
    @SerializedName("totalDurationSeconds") val totalDurationSeconds: Long? = null,
    @SerializedName("materialsCount") val materialsCount: Long? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("syllabus") val syllabus: List<SyllabusItemDto>? = null
)

data class SyllabusItemDto(
    @SerializedName("orderIndex") val orderIndex: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("durationSeconds") val durationSeconds: Int? = null
)

/** `LessonSummaryResponse` (L-01): lista de lecciones sin URL de video. */
data class LessonSummaryDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("courseId") val courseId: Long? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("orderIndex") val orderIndex: Int? = null,
    @SerializedName("durationSeconds") val durationSeconds: Int? = null,
    @SerializedName("kitsCount") val kitsCount: Int? = null,
    @SerializedName("createdAt") val createdAt: String? = null
)

/** `LessonResponse` (L-02, L-03, L-04): incluye el video con URL firmada temporal. */
data class LessonDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("courseId") val courseId: Long? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("orderIndex") val orderIndex: Int? = null,
    @SerializedName("durationSeconds") val durationSeconds: Int? = null,
    @SerializedName("video") val video: LessonVideoDto? = null,
    @SerializedName("createdAt") val createdAt: String? = null
)

data class LessonVideoDto(
    @SerializedName("publicId") val publicId: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("expiresAt") val expiresAt: String? = null
)

/** `GET /cursos/{id}/acceso`: si el cliente ya tiene el curso y si puede comprarlo. */
data class CourseAccessDto(
    @SerializedName("enrolled") val enrolled: Boolean? = null,
    @SerializedName("purchasable") val purchasable: Boolean? = null,
    @SerializedName("free") val free: Boolean? = null
)
