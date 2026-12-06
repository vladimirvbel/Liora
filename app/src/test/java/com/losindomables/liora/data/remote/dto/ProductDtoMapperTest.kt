package com.losindomables.liora.data.remote.dto

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.losindomables.liora.catalog.domain.ProductType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ProductDtoMapperTest {

    @Test
    fun `toDomain maps complete ProductDto correctly`() {
        val dto = ProductDto(
            id = 100L,
            type = "KIT",
            name = "Kit de Costura Basico",
            description = "Contiene hilos y agujas",
            category = "KITS",
            price = "299.99",
            currency = "MXN",
            stock = 15,
            sizes = listOf("UNICA"),
            images = listOf(ProductImageDto(publicId = "img1", url = "https://example.com/kit.jpg")),
            sellerName = "Taller Creativo",
            active = true
        )

        val domain = dto.toDomain()

        assertEquals(100L, domain.id)
        assertEquals(ProductType.KIT, domain.type)
        assertEquals("Kit de Costura Basico", domain.name)
        assertEquals("Contiene hilos y agujas", domain.description)
        assertEquals("KITS", domain.category)
        assertEquals(BigDecimal("299.99"), domain.price)
        assertEquals("MXN", domain.currency)
        assertEquals(15, domain.stock)
        assertEquals(listOf("UNICA"), domain.sizes)
        assertEquals(1, domain.images.size)
        assertEquals("img1", domain.images[0].publicId)
        assertEquals("https://example.com/kit.jpg", domain.images[0].url)
        assertEquals("https://example.com/kit.jpg", domain.coverUrl)
        assertEquals("Taller Creativo", domain.sellerName)
        assertTrue(domain.active)
    }

    @Test
    fun `toDomain maps backend ProductResponse contract with singular size and imageUrl`() {
        val json = """
            {
              "content": [
                {
                  "id": 7,
                  "name": "Vestido Floral",
                  "description": "Tela fresca",
                  "price": "1250.50",
                  "currency": "MXN",
                  "size": "M",
                  "stock": 4,
                  "imagePublicId": "products/vestido_7",
                  "imageUrl": "https://res.cloudinary.com/demo/vestido.jpg",
                  "sellerId": 2,
                  "sellerName": "Atelier Liora",
                  "active": true,
                  "createdAt": "2026-12-06T12:00:00Z"
                }
              ],
              "page": 0,
              "size": 10,
              "totalElements": 1,
              "totalPages": 1,
              "last": true
            }
        """.trimIndent()

        val type = object : TypeToken<PagedResultDto<ProductDto>>() {}.type
        val pagedDto: PagedResultDto<ProductDto> = Gson().fromJson(json, type)
        val pagedDomain = pagedDto.toDomain { it.toDomain() }

        assertEquals(1, pagedDomain.items.size)
        val product = pagedDomain.items[0]
        assertEquals(7L, product.id)
        assertEquals("Vestido Floral", product.name)
        assertEquals(BigDecimal("1250.50"), product.price)
        assertEquals(listOf("M"), product.sizes)
        assertEquals(1, product.images.size)
        assertEquals("products/vestido_7", product.images[0].publicId)
        assertEquals("https://res.cloudinary.com/demo/vestido.jpg", product.coverUrl)
        assertEquals("Atelier Liora", product.sellerName)
        assertTrue(pagedDomain.last)
    }

    @Test
    fun `toDomain handles null fields with default values`() {
        val dto = ProductDto(
            id = null,
            type = null,
            name = null,
            description = null,
            category = null,
            price = null,
            currency = null,
            stock = null,
            sizes = null,
            images = null,
            sellerName = null,
            active = null
        )

        val domain = dto.toDomain()

        assertEquals(0L, domain.id)
        assertEquals(ProductType.GARMENT, domain.type)
        assertEquals("Producto sin nombre", domain.name)
        assertEquals("", domain.description)
        assertEquals("General", domain.category)
        assertEquals(BigDecimal.ZERO, domain.price)
        assertEquals("MXN", domain.currency)
        assertEquals(0, domain.stock)
        assertTrue(domain.sizes.isEmpty())
        assertTrue(domain.images.isEmpty())
        assertEquals("Liora Store", domain.sellerName)
        assertTrue(domain.active)
    }

    @Test
    fun `toDomain handles blank strings and filters empty images`() {
        val dto = ProductDto(
            id = 50L,
            type = "  garment  ",
            name = "   ",
            description = "Desc",
            category = "   ",
            price = "150.00",
            currency = "  ",
            stock = -5,
            size = "   ",
            sizes = listOf(" S ", "", "   "),
            imageUrl = "  ",
            images = listOf(
                ProductImageDto(publicId = "1", url = ""),
                ProductImageDto(publicId = "2", url = "  "),
                ProductImageDto(publicId = "3", url = "https://example.com/valid.png")
            ),
            sellerName = "  ",
            active = false
        )

        val domain = dto.toDomain()

        assertEquals(50L, domain.id)
        assertEquals(ProductType.GARMENT, domain.type)
        assertEquals("Producto sin nombre", domain.name)
        assertEquals("General", domain.category)
        assertEquals("MXN", domain.currency)
        assertEquals(0, domain.stock) // coerceAtLeast(0)
        assertEquals(listOf("S"), domain.sizes)
        assertEquals(1, domain.images.size)
        assertEquals("https://example.com/valid.png", domain.images[0].url)
        assertEquals("Liora Store", domain.sellerName)
        assertFalse(domain.active)
    }

    @Test
    fun `PagedResultDto toDomain maps correctly`() {
        val pagedDto = PagedResultDto(
            items = listOf(
                ProductDto(id = 1L, name = "Vestido"),
                ProductDto(id = 2L, name = "Falda")
            ),
            page = 0,
            size = 10,
            totalElements = 2L,
            totalPages = 1,
            last = true
        )

        val pagedDomain = pagedDto.toDomain { it.toDomain() }

        assertEquals(2, pagedDomain.items.size)
        assertEquals("Vestido", pagedDomain.items[0].name)
        assertEquals("Falda", pagedDomain.items[1].name)
        assertEquals(0, pagedDomain.page)
        assertEquals(10, pagedDomain.size)
        assertEquals(2L, pagedDomain.totalElements)
        assertEquals(1, pagedDomain.totalPages)
        assertTrue(pagedDomain.last)
    }
}
