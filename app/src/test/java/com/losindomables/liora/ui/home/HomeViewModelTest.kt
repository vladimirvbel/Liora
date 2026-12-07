package com.losindomables.liora.ui.home

import com.losindomables.liora.R
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.cart.domain.Address
import com.losindomables.liora.cart.domain.AddressInput
import com.losindomables.liora.cart.domain.Cart
import com.losindomables.liora.cart.domain.CartItemType
import com.losindomables.liora.cart.domain.CheckoutResult
import com.losindomables.liora.cart.domain.Order
import com.losindomables.liora.cart.domain.OrderSummary
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.catalog.domain.ProductImage
import com.losindomables.liora.catalog.domain.ProductType
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.CourseLevel
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun product(id: Long, stock: Int = 5, sizes: List<String> = emptyList()) = Product(
        id = id, type = ProductType.GARMENT, name = "Prenda $id", description = "Desc $id",
        category = "DRESS", price = BigDecimal("45.00"), currency = "MXN", stock = stock,
        sizes = sizes, images = listOf(ProductImage("p$id", "https://img/p$id.webp")),
        sellerName = "Ana", active = true
    )

    private fun course(id: Long) = Course(
        id = id.toString(), title = "Curso $id", description = "Desc", thumbnailUrl = "https://img/c$id.webp",
        instructorName = "Ana", level = CourseLevel.BEGINNER, lessonCount = 12, price = BigDecimal("500.00")
    )

    private fun productPage(vararg items: Product) = Result.success(
        PagedResult(items.toList(), 0, 10, items.size.toLong(), 1, true)
    )

    private fun coursePage(vararg items: Course) = Result.success(
        PagedResult(items.toList(), 0, 10, items.size.toLong(), 1, true)
    )

    private fun viewModel(
        products: Result<PagedResult<Product>> = productPage(),
        courses: Result<PagedResult<Course>> = coursePage(),
        cart: FakeCart = FakeCart()
    ): HomeViewModel {
        val vm = HomeViewModel(FakeProducts(products), FakeCourses(courses), cart)
        dispatcher.scheduler.advanceUntilIdle()
        return vm
    }

    @Test
    fun `carga prendas y cursos al iniciar`() = runTest(dispatcher) {
        val vm = viewModel(
            products = productPage(product(1), product(2)),
            courses = coursePage(course(10))
        )

        val state = vm.state.value
        assertEquals(2, (state.products as UiState.Success).data.size)
        assertEquals(1, (state.courses as UiState.Success).data.size)
        assertFalse(state.isLoading)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `el carrusel intercala prendas y cursos`() = runTest(dispatcher) {
        val vm = viewModel(
            products = productPage(product(1), product(2), product(3)),
            courses = coursePage(course(10), course(11))
        )

        assertEquals(
            listOf("product-1", "course-10", "product-2", "course-11", "product-3"),
            vm.state.value.slides.map { it.key }
        )
    }

    @Test
    fun `el carrusel limita prendas y cursos`() = runTest(dispatcher) {
        val vm = viewModel(
            products = productPage(*Array(8) { product(it + 1L) }),
            courses = coursePage(*Array(8) { course(it + 100L) })
        )

        val slides = vm.state.value.slides
        assertEquals(HomeUiState.MAX_PRODUCT_SLIDES, slides.count { !it.isCourse })
        assertEquals(HomeUiState.MAX_COURSE_SLIDES, slides.count { it.isCourse })
    }

    @Test
    fun `una diapositiva usa los datos reales del item`() = runTest(dispatcher) {
        val vm = viewModel(products = productPage(product(7)), courses = coursePage(course(9)))

        val slides = vm.state.value.slides
        val garment = slides.first { !it.isCourse }
        assertEquals("7", garment.targetId)
        assertEquals("Prenda 7", garment.title)
        assertEquals("https://img/p7.webp", garment.imageUrl)
        val lesson = slides.first { it.isCourse }
        assertEquals("9", lesson.targetId)
        assertEquals("Curso 9", lesson.title)
    }

    @Test
    fun `sin datos no hay diapositivas y el inicio se marca vacio`() = runTest(dispatcher) {
        val vm = viewModel()

        assertTrue(vm.state.value.slides.isEmpty())
        assertTrue(vm.state.value.isEmpty)
    }

    @Test
    fun `solo cursos tambien llena el carrusel`() = runTest(dispatcher) {
        val vm = viewModel(courses = coursePage(course(1), course(2)))

        assertEquals(listOf("course-1", "course-2"), vm.state.value.slides.map { it.key })
        assertFalse(vm.state.value.isEmpty)
    }

    @Test
    fun `si fallan las prendas los cursos se muestran igual`() = runTest(dispatcher) {
        val vm = viewModel(
            products = Result.failure(AppError.Server(500)),
            courses = coursePage(course(10))
        )

        val state = vm.state.value
        assertTrue(state.products is UiState.Error)
        assertTrue(state.courses is UiState.Success)
        assertFalse(state.allFailed)
        assertEquals(listOf("course-10"), state.slides.map { it.key })
    }

    @Test
    fun `si fallan las dos secciones se marca fallo total`() = runTest(dispatcher) {
        val vm = viewModel(
            products = Result.failure(AppError.Network()),
            courses = Result.failure(AppError.Network())
        )

        assertTrue(vm.state.value.allFailed)
    }

    @Test
    fun `agregar una prenda sin tallas la manda sin talla y actualiza el contador`() = runTest(dispatcher) {
        val cart = FakeCart(unitsAfterAdd = 3)
        val vm = viewModel(products = productPage(product(1)), cart = cart)

        vm.addProduct(product(1))
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(Triple(CartItemType.PRODUCT, 1L, null), cart.added.single())
        assertEquals(3, vm.state.value.cartCount)
        assertEquals(R.string.cart_added, vm.message.value?.textRes)
        assertNull(vm.state.value.addingProductId)
    }

    @Test
    fun `un error al agregar muestra el motivo y conserva el contador`() = runTest(dispatcher) {
        val cart = FakeCart(addResult = Result.failure(AppError.Conflict(code = "INSUFFICIENT_STOCK")))
        val vm = viewModel(products = productPage(product(1)), cart = cart)

        vm.addProduct(product(1))
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(R.string.cart_error_insufficient_stock, vm.message.value?.textRes)
        assertEquals(0, vm.state.value.cartCount)
        assertNull(vm.state.value.addingProductId)
    }

    @Test
    fun `el contador del carrito se actualiza al refrescar`() = runTest(dispatcher) {
        val cart = FakeCart(unitsInCart = 4)
        val vm = viewModel(cart = cart)

        vm.refreshCartCount()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(4, vm.state.value.cartCount)
    }

    @Test
    fun `si el carrito falla el contador no cambia y no hay mensaje`() = runTest(dispatcher) {
        val cart = FakeCart(cartResult = Result.failure(AppError.Network()))
        val vm = viewModel(cart = cart)

        vm.refreshCartCount()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, vm.state.value.cartCount)
        assertNull(vm.message.value)
    }

    @Test
    fun `refrescar vuelve a pedir ambas secciones y apaga el indicador`() = runTest(dispatcher) {
        val products = FakeProducts(productPage(product(1)))
        val courses = FakeCourses(coursePage(course(1)))
        val vm = HomeViewModel(products, courses, FakeCart())
        dispatcher.scheduler.advanceUntilIdle()

        vm.refresh()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, products.calls)
        assertEquals(2, courses.calls)
        assertFalse(vm.state.value.isRefreshing)
    }

    @Test
    fun `reintentar tras un fallo carga las secciones`() = runTest(dispatcher) {
        val products = FakeProducts(Result.failure(AppError.Server(500)))
        val vm = HomeViewModel(products, FakeCourses(coursePage()), FakeCart())
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.value.products is UiState.Error)

        products.result = productPage(product(1))
        vm.retry()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.state.value.products is UiState.Success)
    }

    @Test
    fun `el aviso de proximamente se emite`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.showComingSoon()

        assertEquals(R.string.home_coming_soon, vm.message.value?.textRes)
        vm.onMessageShown()
        assertNull(vm.message.value)
    }

    // --- Repositorios falsos ---

    private class FakeProducts(var result: Result<PagedResult<Product>>) : ProductRepository {
        var calls = 0
        override suspend fun getProducts(page: Int, size: Int): Result<PagedResult<Product>> {
            calls++
            return result
        }

        override suspend fun getProduct(id: Long): Result<Product> = Result.failure(UnsupportedOperationException())
    }

    private class FakeCourses(var result: Result<PagedResult<Course>>) : CourseRepository {
        var calls = 0
        override suspend fun getCourses(): Result<List<Course>> = Result.failure(UnsupportedOperationException())
        override suspend fun getPublishedCourses(
            page: Int,
            size: Int,
            search: String?,
            level: CourseLevel?
        ): Result<PagedResult<Course>> {
            calls++
            return result
        }

        override suspend fun getCourse(courseId: String): Result<Course> =
            Result.failure(UnsupportedOperationException())
    }

    private class FakeCart(
        private val unitsInCart: Int = 0,
        private val unitsAfterAdd: Int = 1,
        private val cartResult: Result<Cart>? = null,
        private val addResult: Result<Cart>? = null
    ) : CartRepository {
        val added = mutableListOf<Triple<CartItemType, Long, String?>>()

        private fun cartWith(units: Int) = Cart.EMPTY.copy(unitsCount = units)

        override suspend fun getCart(): Result<Cart> = cartResult ?: Result.success(cartWith(unitsInCart))

        override suspend fun addItem(type: CartItemType, itemId: Long, size: String?, quantity: Int): Result<Cart> {
            added += Triple(type, itemId, size)
            return addResult ?: Result.success(cartWith(unitsAfterAdd))
        }

        override suspend fun updateQuantity(lineId: Long, quantity: Int): Result<Cart> = unsupported()
        override suspend fun removeItem(lineId: Long): Result<Cart> = unsupported()
        override suspend fun clearCart(): Result<Unit> = unsupported()
        override suspend fun checkout(addressId: Long?, idempotencyKey: String): Result<CheckoutResult> = unsupported()
        override suspend fun confirmPayment(paymentId: String, cardNumber: String, holderName: String): Result<Order> = unsupported()
        override suspend fun getOrder(orderId: Long): Result<Order> = unsupported()
        override suspend fun getMyOrders(page: Int, size: Int): Result<PagedResult<OrderSummary>> = unsupported()
        override suspend fun getAddresses(): Result<List<Address>> = unsupported()
        override suspend fun createAddress(input: AddressInput, isDefault: Boolean): Result<Address> = unsupported()
        override suspend fun enrollFreeCourse(courseId: Long): Result<Unit> = unsupported()

        private fun <T> unsupported(): Result<T> = Result.failure(UnsupportedOperationException())
    }
}
