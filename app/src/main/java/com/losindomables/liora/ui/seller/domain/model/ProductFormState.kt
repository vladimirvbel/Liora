package com.losindomables.liora.ui.seller.domain.model

import android.net.Uri

data class ProductFormState(
    val name: String = "",
    val description: String = "",
    val category: String = "DRESSES",
    val price: String = "",
    val currency: String = "MXN",
    val stock: String = "",
    val sizes: Set<String> = emptySet(),
    val imageUri: Uri? = null,
    val errors: Map<ProductField, FieldError> = emptyMap(),
    val isReady: Boolean = false
)
