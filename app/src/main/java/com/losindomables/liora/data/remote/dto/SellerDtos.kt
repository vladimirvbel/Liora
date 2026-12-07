package com.losindomables.liora.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.losindomables.liora.seller.domain.NewCourse
import com.losindomables.liora.seller.domain.NewLesson
import com.losindomables.liora.seller.domain.NewProduct
import com.losindomables.liora.seller.domain.UploadSignature
import java.math.BigDecimal

/** Request de U-01 (`POST /api/v1/uploads/signature`). */
data class UploadSignatureRequestDto(
    @SerializedName("resourceType") val resourceType: String,
    @SerializedName("mimeType") val mimeType: String,
    @SerializedName("fileSizeBytes") val fileSizeBytes: Long,
    @SerializedName("folder") val folder: String
)

data class UploadSignatureDto(
    @SerializedName("cloudName") val cloudName: String? = null,
    @SerializedName("apiKey") val apiKey: String? = null,
    @SerializedName("timestamp") val timestamp: Long? = null,
    @SerializedName("signature") val signature: String? = null,
    @SerializedName("folder") val folder: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("allowedFormats") val allowedFormats: String? = null,
    @SerializedName("uploadUrl") val uploadUrl: String? = null
) {
    /** `null` si el backend omitió algún parámetro necesario para firmar la subida. */
    fun toDomain(): UploadSignature? {
        return UploadSignature(
            cloudName = cloudName ?: return null,
            apiKey = apiKey ?: return null,
            timestamp = timestamp ?: return null,
            signature = signature ?: return null,
            folder = folder ?: return null,
            type = type ?: return null,
            allowedFormats = allowedFormats ?: return null,
            uploadUrl = uploadUrl ?: return null
        )
    }
}

/** `ProductRequest` del backend (P-03). */
data class ProductRequestDto(
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String?,
    @SerializedName("price") val price: BigDecimal,
    @SerializedName("currency") val currency: String,
    @SerializedName("size") val size: String?,
    @SerializedName("stock") val stock: Int,
    @SerializedName("imagePublicId") val imagePublicId: String,
    @SerializedName("active") val active: Boolean
)

/** `CourseRequest` del backend (C-03). */
data class CourseRequestDto(
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String?,
    @SerializedName("category") val category: String,
    @SerializedName("level") val level: String,
    @SerializedName("price") val price: BigDecimal,
    @SerializedName("currency") val currency: String,
    @SerializedName("coverPublicId") val coverPublicId: String?,
    @SerializedName("published") val published: Boolean
)

/** `LessonRequest` del backend (L-02). `orderIndex` nulo se omite del JSON. */
data class LessonRequestDto(
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String?,
    @SerializedName("orderIndex") val orderIndex: Int?,
    @SerializedName("durationSeconds") val durationSeconds: Int,
    @SerializedName("videoPublicId") val videoPublicId: String,
    @SerializedName("productIds") val productIds: List<Long>? = null
)

/** Las respuestas de creación solo interesa el `id` del recurso. */
data class CreatedResourceDto(
    @SerializedName("id") val id: Long? = null
)

fun NewProduct.toDto() = ProductRequestDto(
    name = name.trim(),
    description = description.trim().ifEmpty { null },
    price = price,
    currency = currency,
    size = size,
    stock = stock,
    imagePublicId = imagePublicId,
    active = active
)

fun NewCourse.toDto() = CourseRequestDto(
    title = title.trim(),
    description = description.trim().ifEmpty { null },
    category = category,
    level = level,
    price = price,
    currency = currency,
    coverPublicId = coverPublicId,
    published = published
)

fun NewLesson.toDto() = LessonRequestDto(
    title = title.trim(),
    description = description?.trim()?.ifEmpty { null },
    orderIndex = orderIndex,
    durationSeconds = durationSeconds,
    videoPublicId = videoPublicId
)
