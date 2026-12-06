package com.losindomables.liora.ui.seller.domain.validation

import com.losindomables.liora.ui.seller.domain.model.FieldError
import java.math.BigDecimal

/**
 * Validadores puros (sin dependencias de Android) para los formularios del vendedor.
 */
object FormValidators {

    private const val MAX_PRICE_DECIMALS = 2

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
        return validateNonNegativeInteger(trimmed)
    }

    fun validateMedia(media: Any?): FieldError? =
        if (media == null) FieldError.REQUIRED else null

    private fun validateNonNegativeInteger(value: String): FieldError? {
        if (value.toBigDecimalOrNull() == null) return FieldError.NOT_NUMERIC
        val number = value.toIntOrNull() ?: return FieldError.NOT_INTEGER
        return if (number < 0) FieldError.NEGATIVE_VALUE else null
    }
}
