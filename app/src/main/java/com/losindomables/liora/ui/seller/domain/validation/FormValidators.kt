package com.losindomables.liora.ui.seller.domain.validation

import android.net.Uri
import com.losindomables.liora.ui.seller.domain.model.FieldError
import java.math.BigDecimal

object FormValidators {

    fun validateRequired(text: String): FieldError? {
        return if (text.trim().isEmpty()) FieldError.REQUIRED else null
    }

    fun validatePrice(priceStr: String): FieldError? {
        if (priceStr.trim().isEmpty()) return FieldError.REQUIRED

        val price = priceStr.toBigDecimalOrNull()
        return when {
            price == null -> FieldError.INVALID_FORMAT
            price <= BigDecimal.ZERO -> FieldError.MUST_BE_POSITIVE
            else -> null
        }
    }

    fun validateStock(stockStr: String): FieldError? {
        if (stockStr.trim().isEmpty()) return FieldError.REQUIRED

        val stock = stockStr.toIntOrNull()
        return when {
            stock == null -> FieldError.INVALID_FORMAT
            stock < 0 -> FieldError.NEGATIVE_VALUE
            else -> null
        }
    }

    fun validateMedia(uri: Uri?): FieldError? {
        return if (uri == null) FieldError.REQUIRED else null
    }
}
