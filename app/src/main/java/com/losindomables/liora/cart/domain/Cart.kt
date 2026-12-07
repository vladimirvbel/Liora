package com.losindomables.liora.cart.domain

import java.math.BigDecimal

/** Tipo de línea del carrito. El backend distingue con `type` + `itemId` (no productId/courseId). */
enum class CartItemType { PRODUCT, COURSE }

/**
 * Una línea del carrito. [itemId] es el id del producto o curso; [lineId] es el id de la línea
 * (lo que se usa para PATCH/DELETE). [availableStock] es null en cursos.
 */
data class CartItem(
    val lineId: Long,
    val type: CartItemType,
    val itemId: Long,
    val name: String,
    val imageUrl: String?,
    val size: String?,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val lineTotal: BigDecimal,
    val currency: String,
    val availableStock: Int?,
    val available: Boolean
)

/**
 * Carrito del cliente. Totales calculados por el servidor; [requiresAddress] es true cuando
 * hay al menos un producto físico y [checkoutReady] indica si se puede pasar a checkout.
 */
data class Cart(
    val id: Long?,
    val items: List<CartItem>,
    val subtotal: BigDecimal,
    val currency: String,
    val itemsCount: Int,
    val unitsCount: Int,
    val requiresAddress: Boolean,
    val checkoutReady: Boolean
) {
    companion object {
        val EMPTY = Cart(
            id = null,
            items = emptyList(),
            subtotal = BigDecimal.ZERO,
            currency = "MXN",
            itemsCount = 0,
            unitsCount = 0,
            requiresAddress = false,
            checkoutReady = false
        )
    }
}
