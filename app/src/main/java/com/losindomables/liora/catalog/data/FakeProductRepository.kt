package com.losindomables.liora.catalog.data

import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.catalog.domain.ProductImage
import com.losindomables.liora.catalog.domain.ProductType
import com.losindomables.liora.domain.model.AppError
import kotlinx.coroutines.delay
import java.math.BigDecimal

class FakeProductRepository : ProductRepository {

    enum class Mode {
        NORMAL, EMPTY, ERROR
    }

    var mode = Mode.NORMAL

    private val fakeProducts = listOf(
        Product(
            id = 1L,
            type = ProductType.GARMENT,
            name = "Vestido de Verano Floral",
            description = "Hermoso vestido de verano con estampado floral. Ideal para días soleados.",
            category = "DRESSES",
            price = BigDecimal("1200.00"),
            currency = "MXN",
            stock = 15,
            sizes = listOf("S", "M", "L"),
            images = listOf(
                ProductImage("img1_1", "https://images.unsplash.com/photo-1572804013309-82a89b4f945a?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80"),
                ProductImage("img1_2", "https://images.unsplash.com/photo-1572804013427-4d7ca7268217?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80")
            ),
            sellerName = "Boutique Liora",
            active = true
        ),
        Product(
            id = 2L,
            type = ProductType.KIT,
            name = "Kit Básico de Costura",
            description = "Todo lo necesario para iniciar en la costura: hilos, agujas, tijeras y cinta métrica.",
            category = "KITS",
            price = BigDecimal("850.00"),
            currency = "MXN",
            stock = 50,
            sizes = emptyList(), // Kit sin tallas
            images = listOf(
                ProductImage("img2_1", "https://images.unsplash.com/photo-1588665042407-7ce85f1c93a7?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80")
            ),
            sellerName = "Liora Supplies",
            active = true
        ),
        Product(
            id = 3L,
            type = ProductType.GARMENT,
            name = "Blusa Elegante de Seda",
            description = "Blusa de seda suave, perfecta para ocasiones formales o el trabajo.",
            category = "TOPS",
            price = BigDecimal("950.50"),
            currency = "MXN",
            stock = 0, // Agotado
            sizes = listOf("M", "L", "XL"),
            images = listOf(
                ProductImage("img3_1", "https://images.unsplash.com/photo-1551163943-3f6a855d1153?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80")
            ),
            sellerName = "Moda Liora",
            active = true
        ),
        Product(
            id = 4L,
            type = ProductType.GARMENT,
            name = "Pantalón de Lino Casual",
            description = "Pantalón muy cómodo para la temporada de calor, de lino puro.",
            category = "PANTS",
            price = BigDecimal("1500.00"),
            currency = "MXN",
            stock = 10,
            sizes = listOf("28", "30", "32", "34"),
            images = listOf(
                ProductImage("img4_1", "https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80")
            ),
            sellerName = "Liora Basics",
            active = true
        ),
        Product(
            id = 5L,
            type = ProductType.GARMENT,
            name = "Abrigo de Invierno (Oculto)",
            description = "Este producto no debería verse porque está inactivo.",
            category = "COATS",
            price = BigDecimal("2500.00"),
            currency = "MXN",
            stock = 5,
            sizes = listOf("M", "L"),
            images = listOf(
                ProductImage("img5_1", "https://images.unsplash.com/photo-1539533018447-63fcce2678e3?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80")
            ),
            sellerName = "Boutique Liora",
            active = false // No debe mostrarse en la lista
        )
    )

    override suspend fun getProducts(page: Int, size: Int): Result<PagedResult<Product>> {
        delay(800) // Simular latencia de red

        return when (mode) {
            Mode.NORMAL -> {
                val activeProducts = fakeProducts.filter { it.active }
                // Simulación sencilla de paginación (siempre devuelve todos por ahora)
                Result.success(
                    PagedResult(
                        items = activeProducts,
                        page = page,
                        size = size,
                        totalElements = activeProducts.size.toLong(),
                        totalPages = 1,
                        last = true
                    )
                )
            }
            Mode.EMPTY -> {
                Result.success(
                    PagedResult(
                        items = emptyList(),
                        page = page,
                        size = size,
                        totalElements = 0,
                        totalPages = 0,
                        last = true
                    )
                )
            }
            Mode.ERROR -> {
                Result.failure(Exception("Error de conexión con el servidor (AppError.NetworkError simulado)"))
            }
        }
    }

    override suspend fun getProduct(id: Long): Result<Product> {
        delay(500)

        if (mode == Mode.ERROR) {
             return Result.failure(Exception("Error al obtener el producto"))
        }

        val product = fakeProducts.find { it.id == id }
        return if (product != null) {
            Result.success(product)
        } else {
            Result.failure(Exception("Producto no encontrado"))
        }
    }
}