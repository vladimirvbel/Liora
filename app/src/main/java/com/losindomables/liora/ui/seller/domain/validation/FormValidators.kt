package com.losindomables.liora.ui.seller.domain.validation

import com.losindomables.liora.seller.domain.MediaIssue
import com.losindomables.liora.ui.seller.domain.model.FieldError
import java.math.BigDecimal

/**
 * Validadores puros (sin dependencias de Android) para los formularios del vendedor.
 */
object FormValidators {

    private const val MAX_PRICE_DECIMALS = 2
    private const val MAX_SIZE_CHARS = 20

    fun validateRequired(text: String): FieldError? =
        if (text.trim().isEmpty()) FieldError.REQUIRED else null

    fun validatePrice(priceStr: String): FieldError? {
        val trimmed = priceStr.trim()
        if (trimmed.isEmpty()) return FieldError.REQUIRED

        val price = trimmed.toBigDecimalOrNull() ?: return FieldError.NOT_NUMERIC
        return when {
            price <= BigDecimal.ZERO -> FieldError.MUST_BE_POSITIVE
            price.scale() > MAX_PRICE_DECIMALS -> FieldError.MAX_TWO_DECIMALS
            else -> null
        }
    }

    fun validateStock(stockStr: String): FieldError? {
        val trimmed = stockStr.trim()
        if (trimmed.isEmpty()) return FieldError.REQUIRED
        return validateNonNegativeInteger(trimmed)
    }

    fun validateOptionalOrder(orderStr: String): FieldError? {
        val trimmed = orderStr.trim()
        if (trimmed.isEmpty()) return null
        validateNonNegativeInteger(trimmed)?.let { return it }
        // El backend exige orderIndex >= 1 (LessonRequest).
        return if (trimmed.toInt() < 1) FieldError.MUST_BE_POSITIVE else null
    }

    fun validateMedia(media: Any?): FieldError? =
        if (media == null) FieldError.REQUIRED else null

    /** Traduce el resultado de `MediaPolicy` a un error de formulario. */
    fun mediaError(issue: MediaIssue): FieldError = when (issue) {
        MediaIssue.EMPTY -> FieldError.FILE_EMPTY
        MediaIssue.UNSUPPORTED_FORMAT -> FieldError.UNSUPPORTED_FORMAT
        MediaIssue.TOO_LARGE -> FieldError.FILE_TOO_LARGE
        MediaIssue.TOO_LONG -> FieldError.FILE_TOO_LONG
        MediaIssue.UNREADABLE -> FieldError.FILE_UNREADABLE
    }

    /** El backend guarda una sola talla de hasta 20 caracteres; varias se envían separadas por coma. */
    fun joinSizes(sizes: Set<String>): String? =
        sizes.takeIf { it.isNotEmpty() }?.joinToString(",")

    fun validateSizes(sizes: Set<String>): FieldError? =
        if ((joinSizes(sizes)?.length ?: 0) > MAX_SIZE_CHARS) FieldError.SIZES_TOO_LONG else null

    private fun validateNonNegativeInteger(value: String): FieldError? {
        if (value.toBigDecimalOrNull() == null) return FieldError.NOT_NUMERIC
        val number = value.toIntOrNull() ?: return FieldError.NOT_INTEGER
        return if (number < 0) FieldError.NEGATIVE_VALUE else null
    }
}
