package com.losindomables.liora.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.catalog.domain.ProductImage
import com.losindomables.liora.catalog.domain.ProductType
import java.math.BigDecimal

data class ProductImageDto(
    @SerializedName("publicId") val publicId: String? = null,
    @SerializedName("url") val url: String? = null
)

data class ProductDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("price") val price: Double? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("stock") val stock: Int? = null,
    @SerializedName("sizes") val sizes: List<String>? = null,
    @SerializedName("images") val images: List<ProductImageDto>? = null,
    @SerializedName("sellerName") val sellerName: String? = null,
    @SerializedName("active") val active: Boolean? = null
)

data class PagedResultDto<T>(
    @SerializedName("items") val items: List<T>? = null,
    @SerializedName("page") val page: Int? = null,
    @SerializedName("size") val size: Int? = null,
    @SerializedName("totalElements") val totalElements: Long? = null,
    @SerializedName("totalPages") val totalPages: Int? = null,
    @SerializedName("last") val last: Boolean? = null
)

/**
 * Convierte un [ProductDto] proveniente del backend al modelo de dominio [Product].
 * Maneja valores nulos o vacíos asignando valores por defecto seguros.
 */
fun ProductDto.toDomain(): Product {
    val mappedType = when (type?.trim()?.uppercase()) {
        "KIT" -> ProductType.KIT
        else -> ProductType.GARMENT
    }

    val mappedPrice = price?.let { BigDecimal.valueOf(it) } ?: BigDecimal.ZERO

    val mappedImages = images?.mapNotNull { imgDto ->
        val validUrl = imgDto.url?.trim()
        if (validUrl.isNullOrEmpty()) null
        else ProductImage(
            publicId = imgDto.publicId.orEmpty(),
            url = validUrl
        )
    } ?: emptyList()

    return Product(
        id = id ?: 0L,
        type = mappedType,
        name = name?.trim()?.ifEmpty { null } ?: "Producto sin nombre",
        description = description.orEmpty(),
        category = category?.trim()?.ifEmpty { null } ?: "General",
        price = mappedPrice,
        currency = currency?.trim()?.ifEmpty { null } ?: "MXN",
        stock = stock?.coerceAtLeast(0) ?: 0,
        sizes = sizes?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
        images = mappedImages,
        sellerName = sellerName?.trim()?.ifEmpty { null } ?: "Liora Store",
        active = active ?: true
    )
}

/**
 * Convierte un [PagedResultDto] a [PagedResult] de dominio.
 */
fun <T, R> PagedResultDto<T>.toDomain(transform: (T) -> R): PagedResult<R> {
    val domainItems = items?.map(transform) ?: emptyList()
    val p = page ?: 0
    val s = size ?: domainItems.size
    val total = totalElements ?: domainItems.size.toLong()
    val pages = totalPages ?: if (domainItems.isNotEmpty()) 1 else 0
    val isLast = last ?: true

    return PagedResult(
        items = domainItems,
        page = p,
        size = s,
        totalElements = total,
        totalPages = pages,
        last = isLast
    )
}
