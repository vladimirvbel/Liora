package com.losindomables.liora.ui.cart

import com.losindomables.liora.R
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.domain.model.AppError as ModelAppError
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/**
 * Traduce los errores del flujo de compra a un mensaje para el usuario. El backend distingue
 * los casos por `code` dentro del 409/400, así que un "conflicto" genérico no sirve:
 * sin stock, curso ya comprado y orden vencida requieren mensajes distintos.
 */
fun Throwable.toCartMessageRes(): Int = when (this) {
    is AppError.Conflict -> when (code) {
        "INSUFFICIENT_STOCK" -> R.string.cart_error_insufficient_stock
        "COURSE_ALREADY_OWNED" -> R.string.cart_error_course_already_owned
        "ORDER_NOT_PAYABLE" -> R.string.cart_error_order_not_payable
        "CHECKOUT_IN_PROGRESS" -> R.string.cart_error_checkout_in_progress
        else -> R.string.error_conflict
    }

    is AppError.Validation -> when (fieldErrors.firstOrNull()?.field) {
        "addressId" -> R.string.cart_error_address_required
        else -> R.string.cart_error_validation
    }

    is AppError.Unknown -> when (code) {
        // 400 con `code` y sin errores por campo: ApiErrorMapper los entrega como Unknown(code).
        "EMPTY_CART" -> R.string.cart_error_empty
        "SHIPPING_ADDRESS_REQUIRED" -> R.string.cart_error_address_required
        "INVALID_CART_ITEM" -> R.string.cart_error_invalid_item
        "COURSE_NOT_FREE" -> R.string.cart_error_course_not_free
        else -> R.string.error_unknown
    }

    is AppError.NotFound -> R.string.cart_error_not_found
    is AppError.Forbidden -> R.string.error_forbidden
    is AppError.Unauthorized -> R.string.error_unauthorized
    is AppError.Network -> R.string.error_network
    is AppError.Server -> R.string.cart_error_server
    else -> R.string.error_unknown
}

/** Devuelve un mensaje de texto dinámico si el error del servidor contiene un mensaje legible. */
fun Throwable.toCartErrorMessage(context: android.content.Context): String = when (this) {
    is AppError.Validation -> {
        val firstMsg = fieldErrors.firstOrNull()?.message
        if (!firstMsg.isNullOrBlank()) firstMsg else context.getString(toCartMessageRes())
    }
    is AppError.Conflict -> message?.takeIf { it.isNotBlank() } ?: context.getString(toCartMessageRes())
    is AppError.Unknown -> message?.takeIf { it.isNotBlank() } ?: context.getString(toCartMessageRes())
    else -> context.getString(toCartMessageRes())
}

/** Mensaje del rechazo de tarjeta según el `failureCode` del pago simulado. */
fun paymentFailureMessageRes(failureCode: String?): Int = when (failureCode) {
    "insufficient_funds" -> R.string.payment_declined_insufficient_funds
    "expired_card" -> R.string.payment_declined_expired_card
    "invalid_card" -> R.string.payment_declined_invalid_card
    "order_expired" -> R.string.payment_declined_order_expired
    else -> R.string.payment_declined_generic
}

/** Para la pantalla completa en error (ErrorView), que trabaja con el AppError de presentación. */
fun Throwable.toCartModelError(): ModelAppError = when (this) {
    is AppError.Network -> ModelAppError.NetworkError(message)
    is AppError.Server -> ModelAppError.ServerError(code)
    is AppError.Unauthorized -> ModelAppError.Unauthorized
    is AppError.Forbidden -> ModelAppError.Forbidden
    is AppError.NotFound -> ModelAppError.NotFound
    else -> ModelAppError.UnknownError(message)
}

/** "1700.00" + "MXN" -> "$1,700.00 MXN", el formato que usa el prototipo. */
fun BigDecimal.formatMoney(currency: String): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "$${formatter.format(this)} $currency"
}

