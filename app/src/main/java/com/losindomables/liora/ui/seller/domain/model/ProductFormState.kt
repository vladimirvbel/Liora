package com.losindomables.liora.ui.seller.domain.model

import android.net.Uri
import com.losindomables.liora.catalog.domain.ProductType
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.UploadedMedia

/**
 * Estado del formulario de producto.
 * El backend (`ProductRequest`) solo conoce `size` (singular, máx. 20 caracteres) y `currency`;
 * [type] y [category] se conservan solo para la UI.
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
    val imageInfo: MediaFileInfo? = null,
    /** Imagen ya subida a Cloudinary; se reutiliza si falla el POST al backend y se reintenta. */
    val uploadedImage: UploadedMedia? = null,
    val active: Boolean = true,
    val errors: Map<ProductField, FieldError> = emptyMap(),
    /** Mensajes del backend por campo (400 `errors[]`). */
    val serverErrors: Map<ProductField, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    /** 0f..1f durante la subida a Cloudinary; `null` si aún no hay porcentaje. */
    val uploadProgress: Float? = null,
    /** Error general (403, 413, red, 5xx...) que no pertenece a un campo concreto. */
    val submitError: Throwable? = null,
    val isSaved: Boolean = false
)
