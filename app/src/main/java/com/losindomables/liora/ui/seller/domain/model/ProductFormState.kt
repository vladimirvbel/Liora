package com.losindomables.liora.ui.seller.domain.model

import android.net.Uri
import com.losindomables.liora.catalog.domain.ProductType

/**
 * Estado del formulario de creación de producto.
 * Nota de alcance (#29 -> #33): [type], [category], [currency] y [active] se mantienen
 * con valores por defecto fijos hasta conectar el catálogo/backend en #33.
 */
data class ProductFormState(
    val type: ProductType = ProductType.GARMENT,
    val name: String = "",
    val description: String = "",
    val category: String = "DRESSES",
    val price: String = "",
    val currency: String = "MXN",
    val stock: String = "",
    val sizes: Set<String> = emptySet(),
    val imageUri: Uri? = null,
    val active: Boolean = true,
    val errors: Map<ProductField, FieldError> = emptyMap(),
    val isReady: Boolean = false
)
