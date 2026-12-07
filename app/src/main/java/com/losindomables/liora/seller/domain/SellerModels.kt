package com.losindomables.liora.seller.domain

import java.math.BigDecimal

data class NewProduct(
    val name: String,
    val description: String,
    val price: BigDecimal,
    val currency: String,
    val size: String?,
    val stock: Int,
    val imagePublicId: String,
    val active: Boolean
)

data class NewCourse(
    val title: String,
    val description: String,
    val category: String,
    val level: String,
    val price: BigDecimal,
    val currency: String,
    val coverPublicId: String,
    val published: Boolean
)

data class NewLesson(
    val title: String,
    val description: String?,
    /** `null` = el backend la agrega al final (max + 1). */
    val orderIndex: Int?,
    val durationSeconds: Int,
    val videoPublicId: String
)

/** Parámetros firmados que el backend devuelve en U-01 para subir directo a Cloudinary. */
data class UploadSignature(
    val cloudName: String,
    val apiKey: String,
    val timestamp: Long,
    val signature: String,
    val folder: String,
    val type: String,
    val allowedFormats: String,
    val uploadUrl: String
)
