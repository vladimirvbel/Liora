package com.losindomables.liora.catalog.domain

import java.math.BigDecimal

data class Product(
    val id: Long,
    val type: ProductType,
    val name: String,
    val description: String,
    val category: String,        // enum del contrato; String basta por ahora
    val price: BigDecimal,
    val currency: String,        // ISO 4217
    val stock: Int,
    val sizes: List<String>,     // vacía en KIT
    val images: List<ProductImage>,
    val sellerName: String,
    val active: Boolean
) {
    val coverUrl: String? get() = images.firstOrNull()?.url
}