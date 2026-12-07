package com.losindomables.liora.ui.seller

import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.domain.error.AppException
import com.losindomables.liora.ui.seller.domain.model.CourseField
import com.losindomables.liora.ui.seller.domain.model.LessonField
import com.losindomables.liora.ui.seller.domain.model.ProductField

/** Normaliza cualquier fallo de un `Result` al [AppError] de dominio. */
internal fun Throwable.toAppError(): AppError = when (this) {
    is AppError -> this
    is AppException -> appError
    else -> AppError.Unknown(exception = this)
}

/**
 * Reparte los errores de campo del backend (400 `errors[]`) entre los campos del formulario.
 * Devuelve los mensajes por campo y si quedó algún error sin campo asociado
 * (en ese caso la pantalla debe mostrar además el mensaje general).
 */
internal data class FieldMapping<F>(val byField: Map<F, String>, val hasUnmapped: Boolean)

internal fun <F> AppError.Validation.mapFields(resolve: (String) -> F?): FieldMapping<F> {
    val mapped = linkedMapOf<F, String>()
    var unmapped = false
    fieldErrors.forEach { fe ->
        val field = resolve(fe.field)
        if (field == null) unmapped = true else mapped.putIfAbsent(field, fe.message)
    }
    return FieldMapping(mapped, unmapped || mapped.isEmpty())
}

internal fun productFieldOf(name: String): ProductField? = when (name) {
    "name" -> ProductField.NAME
    "description" -> ProductField.DESCRIPTION
    "price" -> ProductField.PRICE
    "currency" -> ProductField.CURRENCY
    "size" -> ProductField.SIZE
    "stock" -> ProductField.STOCK
    "imagePublicId" -> ProductField.IMAGE
    else -> null
}

internal fun courseFieldOf(name: String): CourseField? = when (name) {
    "title" -> CourseField.TITLE
    "description" -> CourseField.DESCRIPTION
    "category" -> CourseField.CATEGORY
    "level" -> CourseField.LEVEL
    "price", "currency" -> CourseField.PRICE
    "coverPublicId" -> CourseField.COVER_IMAGE
    else -> null
}

internal fun lessonFieldOf(name: String): LessonField? = when (name) {
    "title" -> LessonField.TITLE
    "orderIndex" -> LessonField.ORDER
    "videoPublicId", "durationSeconds" -> LessonField.VIDEO
    else -> null
}
