package com.losindomables.liora.cart.domain

import java.math.BigDecimal

/** Dirección de envío guardada del cliente. */
data class Address(
    val id: Long,
    val recipientName: String,
    val phone: String,
    val line1: String,
    val line2: String?,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val notes: String?,
    val isDefault: Boolean
) {
    /** Resumen de una línea para mostrar en la pasarela. */
    val summary: String
        get() = listOfNotNull(line1, line2?.takeIf { it.isNotBlank() }, "$city, $state", postalCode)
            .joinToString(", ")
}

/** Datos para crear una dirección (D-02). */
data class AddressInput(
    val recipientName: String,
    val phone: String,
    val line1: String,
    val line2: String?,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val notes: String?
)

/** Resultado del checkout (O-01): la orden queda en PENDING_PAYMENT con stock reservado. */
data class CheckoutResult(
    val orderId: Long,
    val paymentId: String,
    val total: BigDecimal,
    val currency: String
)

enum class OrderStatus { PENDING_PAYMENT, PAID, EXPIRED, PAYMENT_FAILED, CANCELLED, UNKNOWN }

enum class PaymentStatus { PENDING, APPROVED, DECLINED, UNKNOWN }

data class OrderItem(
    val type: CartItemType,
    val itemId: Long,
    val name: String,
    val imageUrl: String?,
    val size: String?,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val lineTotal: BigDecimal
)

data class Payment(
    val paymentId: String,
    val status: PaymentStatus,
    val cardBrand: String?,
    val cardLast4: String?,
    val failureCode: String?,
    val failureMessage: String?
)

/** Orden completa (O-02/O-04/O-05). */
data class Order(
    val id: Long,
    val status: OrderStatus,
    val items: List<OrderItem>,
    val total: BigDecimal,
    val currency: String,
    val requiresShipping: Boolean,
    val payment: Payment?,
    val expiresAt: String?,
    val paidAt: String?
)

/** Fila del historial de pedidos (O-03). */
data class OrderSummary(
    val id: Long,
    val status: OrderStatus,
    val total: BigDecimal,
    val currency: String,
    val itemsCount: Int,
    val createdAt: String?
)
