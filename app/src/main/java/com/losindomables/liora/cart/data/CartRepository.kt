package com.losindomables.liora.cart.data

import com.losindomables.liora.cart.domain.Address
import com.losindomables.liora.cart.domain.AddressInput
import com.losindomables.liora.cart.domain.Cart
import com.losindomables.liora.cart.domain.CartItemType
import com.losindomables.liora.cart.domain.CheckoutResult
import com.losindomables.liora.cart.domain.Order
import com.losindomables.liora.cart.domain.OrderSummary
import com.losindomables.liora.catalog.domain.PagedResult

/**
 * Carrito, checkout, pago simulado, órdenes y direcciones del cliente.
 */
interface CartRepository {

    suspend fun getCart(): Result<Cart>

    /**
     * Agrega una línea. En cursos el backend ignora [size] y [quantity] (siempre 1);
     * en productos con talla, [size] es obligatoria.
     */
    suspend fun addItem(
        type: CartItemType,
        itemId: Long,
        size: String? = null,
        quantity: Int = 1
    ): Result<Cart>

    /** [lineId] es el id de la línea del carrito, no el del producto o curso. */
    suspend fun updateQuantity(lineId: Long, quantity: Int): Result<Cart>

    suspend fun removeItem(lineId: Long): Result<Cart>

    suspend fun clearCart(): Result<Unit>

    /**
     * O-01. [addressId] es obligatorio si el carrito tiene productos físicos.
     * [idempotencyKey] evita duplicar la orden si se reintenta.
     */
    suspend fun checkout(addressId: Long?, idempotencyKey: String): Result<CheckoutResult>

    /**
     * O-04. Un rechazo de tarjeta NO es error: devuelve la orden con el pago en DECLINED
     * y el stock reservado, para reintentar con otra tarjeta.
     */
    suspend fun confirmPayment(
        paymentId: String,
        cardNumber: String,
        holderName: String
    ): Result<Order>

    suspend fun getOrder(orderId: Long): Result<Order>

    suspend fun getMyOrders(page: Int = 0, size: Int = 10): Result<PagedResult<OrderSummary>>

    suspend fun getAddresses(): Result<List<Address>>

    suspend fun createAddress(input: AddressInput, isDefault: Boolean = false): Result<Address>

    /** Inscripción directa, solo para cursos gratis (los de pago van por carrito). */
    suspend fun enrollFreeCourse(courseId: Long): Result<Unit>
}
