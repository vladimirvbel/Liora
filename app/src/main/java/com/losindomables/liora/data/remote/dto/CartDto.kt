package com.losindomables.liora.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.losindomables.liora.cart.domain.Address
import com.losindomables.liora.cart.domain.Cart
import com.losindomables.liora.cart.domain.CartItem
import com.losindomables.liora.cart.domain.CartItemType
import com.losindomables.liora.cart.domain.CheckoutResult
import com.losindomables.liora.cart.domain.Order
import com.losindomables.liora.cart.domain.OrderItem
import com.losindomables.liora.cart.domain.OrderStatus
import com.losindomables.liora.cart.domain.OrderSummary
import com.losindomables.liora.cart.domain.Payment
import com.losindomables.liora.cart.domain.PaymentStatus
import java.math.BigDecimal

// --- Requests ---

data class AddCartItemRequest(
    @SerializedName("type") val type: String,
    @SerializedName("itemId") val itemId: Long,
    @SerializedName("size") val size: String? = null,
    @SerializedName("quantity") val quantity: Int? = null
)

data class UpdateCartItemRequest(
    @SerializedName("quantity") val quantity: Int
)

data class CheckoutRequest(
    @SerializedName("addressId") val addressId: Long? = null
)

data class PaymentConfirmRequest(
    @SerializedName("cardNumber") val cardNumber: String,
    @SerializedName("holderName") val holderName: String
)

data class AddressRequest(
    @SerializedName("recipientName") val recipientName: String,
    @SerializedName("phone") val phone: String,
    @SerializedName("line1") val line1: String,
    @SerializedName("line2") val line2: String?,
    @SerializedName("city") val city: String,
    @SerializedName("state") val state: String,
    @SerializedName("postalCode") val postalCode: String,
    @SerializedName("country") val country: String,
    @SerializedName("notes") val notes: String?,
    @SerializedName("isDefault") val isDefault: Boolean? = null
)

// --- Responses ---

data class CartItemDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("itemId") val itemId: Long? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("size") val size: String? = null,
    @SerializedName("quantity") val quantity: Int? = null,
    @SerializedName("unitPrice") val unitPrice: String? = null,
    @SerializedName("lineTotal") val lineTotal: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("availableStock") val availableStock: Int? = null,
    @SerializedName("available") val available: Boolean? = null
)

data class CartDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("items") val items: List<CartItemDto>? = null,
    @SerializedName("subtotal") val subtotal: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("itemsCount") val itemsCount: Int? = null,
    @SerializedName("unitsCount") val unitsCount: Int? = null,
    @SerializedName("requiresAddress") val requiresAddress: Boolean? = null,
    @SerializedName("checkoutReady") val checkoutReady: Boolean? = null
)

data class CheckoutResponseDto(
    @SerializedName("orderId") val orderId: Long? = null,
    @SerializedName("paymentId") val paymentId: String? = null,
    @SerializedName("total") val total: String? = null,
    @SerializedName("currency") val currency: String? = null
)

data class OrderItemDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("itemId") val itemId: Long? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("size") val size: String? = null,
    @SerializedName("quantity") val quantity: Int? = null,
    @SerializedName("unitPrice") val unitPrice: String? = null,
    @SerializedName("lineTotal") val lineTotal: String? = null
)

data class PaymentDto(
    @SerializedName("paymentId") val paymentId: String? = null,
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("amount") val amount: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("cardBrand") val cardBrand: String? = null,
    @SerializedName("cardLast4") val cardLast4: String? = null,
    @SerializedName("failureCode") val failureCode: String? = null,
    @SerializedName("failureMessage") val failureMessage: String? = null
)

data class ShippingDto(
    @SerializedName("recipientName") val recipientName: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("line1") val line1: String? = null,
    @SerializedName("line2") val line2: String? = null,
    @SerializedName("city") val city: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("postalCode") val postalCode: String? = null,
    @SerializedName("country") val country: String? = null,
    @SerializedName("notes") val notes: String? = null
)

data class OrderDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("items") val items: List<OrderItemDto>? = null,
    @SerializedName("total") val total: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("requiresShipping") val requiresShipping: Boolean? = null,
    @SerializedName("shipping") val shipping: ShippingDto? = null,
    @SerializedName("payment") val payment: PaymentDto? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("expiresAt") val expiresAt: String? = null,
    @SerializedName("paidAt") val paidAt: String? = null
)

data class OrderSummaryDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("total") val total: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("itemsCount") val itemsCount: Int? = null,
    @SerializedName("requiresShipping") val requiresShipping: Boolean? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("paidAt") val paidAt: String? = null
)

data class AddressDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("recipientName") val recipientName: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("line1") val line1: String? = null,
    @SerializedName("line2") val line2: String? = null,
    @SerializedName("city") val city: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("postalCode") val postalCode: String? = null,
    @SerializedName("country") val country: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("isDefault") val isDefault: Boolean? = null,
    @SerializedName("createdAt") val createdAt: String? = null
)

// --- Mappers ---

private fun money(value: String?): BigDecimal = value?.toBigDecimalOrNull() ?: BigDecimal.ZERO

private fun cartType(raw: String?): CartItemType =
    if (raw?.trim()?.uppercase() == "COURSE") CartItemType.COURSE else CartItemType.PRODUCT

fun CartItemDto.toDomain(): CartItem = CartItem(
    lineId = id ?: 0L,
    type = cartType(type),
    itemId = itemId ?: 0L,
    name = name.orEmpty(),
    imageUrl = imageUrl,
    size = size,
    quantity = quantity ?: 1,
    unitPrice = money(unitPrice),
    lineTotal = money(lineTotal),
    currency = currency ?: "MXN",
    availableStock = availableStock,
    available = available ?: true
)

fun CartDto.toDomain(): Cart = Cart(
    id = id,
    items = items.orEmpty().map { it.toDomain() },
    subtotal = money(subtotal),
    currency = currency ?: "MXN",
    itemsCount = itemsCount ?: 0,
    unitsCount = unitsCount ?: 0,
    requiresAddress = requiresAddress ?: false,
    checkoutReady = checkoutReady ?: false
)

fun CheckoutResponseDto.toDomain(): CheckoutResult = CheckoutResult(
    orderId = orderId ?: 0L,
    paymentId = paymentId.orEmpty(),
    total = money(total),
    currency = currency ?: "MXN"
)

private fun orderStatus(raw: String?): OrderStatus = when (raw?.trim()?.uppercase()) {
    "PENDING_PAYMENT" -> OrderStatus.PENDING_PAYMENT
    "PAID" -> OrderStatus.PAID
    "EXPIRED" -> OrderStatus.EXPIRED
    "PAYMENT_FAILED" -> OrderStatus.PAYMENT_FAILED
    "CANCELLED" -> OrderStatus.CANCELLED
    else -> OrderStatus.UNKNOWN
}

private fun paymentStatus(raw: String?): PaymentStatus = when (raw?.trim()?.uppercase()) {
    "PENDING" -> PaymentStatus.PENDING
    "APPROVED" -> PaymentStatus.APPROVED
    "DECLINED" -> PaymentStatus.DECLINED
    else -> PaymentStatus.UNKNOWN
}

fun OrderItemDto.toDomain(): OrderItem = OrderItem(
    type = cartType(type),
    itemId = itemId ?: 0L,
    name = name.orEmpty(),
    imageUrl = imageUrl,
    size = size,
    quantity = quantity ?: 1,
    unitPrice = money(unitPrice),
    lineTotal = money(lineTotal)
)

fun PaymentDto.toDomain(): Payment = Payment(
    paymentId = paymentId.orEmpty(),
    status = paymentStatus(status),
    cardBrand = cardBrand,
    cardLast4 = cardLast4,
    failureCode = failureCode,
    failureMessage = failureMessage
)

fun OrderDto.toDomain(): Order = Order(
    id = id ?: 0L,
    status = orderStatus(status),
    items = items.orEmpty().map { it.toDomain() },
    total = money(total),
    currency = currency ?: "MXN",
    requiresShipping = requiresShipping ?: false,
    payment = payment?.toDomain(),
    expiresAt = expiresAt,
    paidAt = paidAt
)

fun OrderSummaryDto.toDomain(): OrderSummary = OrderSummary(
    id = id ?: 0L,
    status = orderStatus(status),
    total = money(total),
    currency = currency ?: "MXN",
    itemsCount = itemsCount ?: 0,
    createdAt = createdAt
)

fun AddressDto.toDomain(): Address = Address(
    id = id ?: 0L,
    recipientName = recipientName.orEmpty(),
    phone = phone.orEmpty(),
    line1 = line1.orEmpty(),
    line2 = line2,
    city = city.orEmpty(),
    state = state.orEmpty(),
    postalCode = postalCode.orEmpty(),
    country = country.orEmpty(),
    notes = notes,
    isDefault = isDefault ?: false
)
