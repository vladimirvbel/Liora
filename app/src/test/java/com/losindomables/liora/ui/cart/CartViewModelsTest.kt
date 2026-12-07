package com.losindomables.liora.ui.cart

import com.losindomables.liora.R
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.cart.domain.Address
import com.losindomables.liora.cart.domain.AddressInput
import com.losindomables.liora.cart.domain.Cart
import com.losindomables.liora.cart.domain.CartItem
import com.losindomables.liora.cart.domain.CartItemType
import com.losindomables.liora.cart.domain.CheckoutResult
import com.losindomables.liora.cart.domain.Order
import com.losindomables.liora.cart.domain.OrderStatus
import com.losindomables.liora.cart.domain.OrderSummary
import com.losindomables.liora.cart.domain.Payment
import com.losindomables.liora.cart.domain.PaymentStatus
import com.losindomables.liora.catalog.domain.PagedResult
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModelsTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    // --- Datos de prueba ---

    private fun line(
        id: Long,
        type: CartItemType = CartItemType.PRODUCT,
        quantity: Int = 1,
        stock: Int? = 5,
        size: String? = "M"
    ) = CartItem(
        lineId = id, type = type, itemId = id * 10, name = "Item $id", imageUrl = null,
        size = if (type == CartItemType.COURSE) null else size, quantity = quantity,
        unitPrice = BigDecimal("100.00"), lineTotal = BigDecimal("100.00").multiply(BigDecimal(quantity)),
        currency = "MXN", availableStock = if (type == CartItemType.COURSE) null else stock, available = true
    )

    private fun cart(vararg items: CartItem, requiresAddress: Boolean = items.any { it.type == CartItemType.PRODUCT }) =
        Cart(
            id = 1, items = items.toList(),
            subtotal = items.fold(BigDecimal.ZERO) { acc, i -> acc + i.lineTotal }, currency = "MXN",
            itemsCount = items.size, unitsCount = items.sumOf { it.quantity },
            requiresAddress = requiresAddress, checkoutReady = items.isNotEmpty()
        )

    private fun address(id: Long, default: Boolean = false) = Address(
        id = id, recipientName = "Lucía", phone = "+52 55 1234 5678", line1 = "Reforma 123", line2 = null,
        city = "CDMX", state = "CDMX", postalCode = "06600", country = "México", notes = null, isDefault = default
    )

    private fun order(status: OrderStatus, payment: PaymentStatus, failure: String? = null) = Order(
        id = 100, status = status, items = emptyList(), total = BigDecimal("100.00"), currency = "MXN",
        requiresShipping = true,
        payment = Payment("pay_abc", payment, "VISA", "4242", failure, null),
        expiresAt = null, paidAt = null
    )

    // --- CartViewModel ---

    @Test
    fun `el carrito carga al iniciar`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1), line(2))))

        val vm = CartViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value as UiState.Success
        assertEquals(2, state.data.items.size)
    }

    @Test
    fun `incrementar pide la cantidad siguiente y adopta la respuesta del servidor`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, quantity = 1))))
        val vm = CartViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        repo.updateResult = Result.success(cart(line(1, quantity = 2)))
        vm.increment(1)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(1L to 2), repo.updates)
        assertEquals(2, (vm.uiState.value as UiState.Success).data.items[0].quantity)
        assertTrue(vm.mutatingLines.value.isEmpty())
    }

    @Test
    fun `incrementar al llegar al stock avisa sin llamar al backend`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, quantity = 3, stock = 3))))
        val vm = CartViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.increment(1)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repo.updates.isEmpty())
        assertEquals(R.string.cart_error_insufficient_stock, vm.message.value?.textRes)
    }

    @Test
    fun `decrementar no baja de 1`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, quantity = 1))))
        val vm = CartViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.decrement(1)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repo.updates.isEmpty())
    }

    @Test
    fun `un 409 de stock al cambiar cantidad conserva el carrito y muestra el motivo`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, quantity = 1, stock = 9))))
        val vm = CartViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        repo.updateResult = Result.failure(AppError.Conflict(code = "INSUFFICIENT_STOCK"))
        vm.increment(1)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, (vm.uiState.value as UiState.Success).data.items[0].quantity)
        assertEquals(R.string.cart_error_insufficient_stock, vm.message.value?.textRes)
        assertTrue(vm.mutatingLines.value.isEmpty())
    }

    @Test
    fun `quitar una linea adopta el carrito devuelto`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1), line(2))))
        val vm = CartViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        repo.removeResult = Result.success(cart(line(2)))
        vm.removeItem(1)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(1L), repo.removed)
        assertEquals(listOf(2L), (vm.uiState.value as UiState.Success).data.items.map { it.lineId })
    }

    @Test
    fun `vaciar el carrito deja el estado vacio`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1))))
        val vm = CartViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.clearCart()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue((vm.uiState.value as UiState.Success).data.items.isEmpty())
    }

    // --- CheckoutViewModel ---

    @Test
    fun `con prendas pide direcciones, preselecciona la predeterminada y crea la orden`() = runTest(dispatcher) {
        val repo = FakeCartRepository(
            cart = Result.success(cart(line(1))),
            addresses = listOf(address(1), address(2, default = true))
        )

        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        val state = vm.state.value
        assertEquals(2L, state.selectedAddressId)
        assertEquals("pay_abc", state.paymentId)
        assertEquals(listOf(2L), repo.checkoutAddressIds)
        // La orden ya existe y hay direccion: se puede pagar. La tarjeta se valida al tocar "Pagar".
        assertTrue(state.canPay)
        assertNull(state.blockingErrorRes)
    }

    @Test
    fun `un carrito solo de cursos no pide direccion ni la manda`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))

        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, repo.addressesCalls)
        assertEquals(listOf<Long?>(null), repo.checkoutAddressIds)
        assertTrue(vm.state.value.canPay)
    }

    @Test
    fun `con prendas y sin direcciones no crea la orden y pide agregar una`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1))), addresses = emptyList())

        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repo.checkoutAddressIds.isEmpty())
        assertEquals(R.string.cart_error_address_required, vm.state.value.blockingErrorRes)
    }

    @Test
    fun `un carrito vacio bloquea el checkout`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart()))

        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repo.checkoutAddressIds.isEmpty())
        assertEquals(R.string.cart_error_empty, vm.state.value.blockingErrorRes)
    }

    @Test
    fun `no paga con una tarjeta de menos de 13 digitos`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onCardNumberChange("4242 4242")
        vm.onHolderNameChange("Lucía")
        vm.pay()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repo.payments.isEmpty())
        assertEquals(R.string.payment_error_card_number, vm.state.value.cardError)
    }

    @Test
    fun `no paga sin nombre del titular`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onCardNumberChange("4242 4242 4242 4242")
        vm.pay()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repo.payments.isEmpty())
        assertEquals(R.string.payment_error_holder_name, vm.state.value.nameError)
    }

    @Test
    fun `la tarjeta solo acepta digitos y separadores`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onCardNumberChange("42a4-2 4x2")

        assertEquals("424-2 42", vm.state.value.cardNumber)
    }

    @Test
    fun `un pago aprobado marca la orden como pagada`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        repo.payResult = Result.success(order(OrderStatus.PAID, PaymentStatus.APPROVED))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onCardNumberChange("4242 4242 4242 4242")
        vm.onHolderNameChange("Lucía")
        vm.pay()
        dispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.paidOrder)
        assertFalse(vm.state.value.isPaying)
        assertEquals("pay_abc", repo.payments.single())
    }

    @Test
    fun `una tarjeta rechazada permite reintentar con otra sobre el mismo pago`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        repo.payResult = Result.success(order(OrderStatus.PENDING_PAYMENT, PaymentStatus.DECLINED, "insufficient_funds"))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onCardNumberChange("4000 0000 0000 9995")
        vm.onHolderNameChange("Lucía")
        vm.pay()
        dispatcher.scheduler.advanceUntilIdle()

        // Rechazo: no hay pantalla de error bloqueante, el pago sigue disponible.
        assertEquals(R.string.payment_declined_insufficient_funds, vm.state.value.declinedMessageRes)
        assertNull(vm.state.value.blockingErrorRes)
        assertNull(vm.state.value.paidOrder)
        assertTrue(vm.state.value.canPay)

        // Segundo intento con una tarjeta buena, mismo paymentId y sin crear otra orden.
        repo.payResult = Result.success(order(OrderStatus.PAID, PaymentStatus.APPROVED))
        vm.onCardNumberChange("4242 4242 4242 4242")
        vm.pay()
        dispatcher.scheduler.advanceUntilIdle()

        assertNotNull(vm.state.value.paidOrder)
        assertEquals(listOf("pay_abc", "pay_abc"), repo.payments)
        assertEquals(1, repo.checkoutAddressIds.size)
    }

    @Test
    fun `escribir en la tarjeta limpia el mensaje de rechazo`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        repo.payResult = Result.success(order(OrderStatus.PENDING_PAYMENT, PaymentStatus.DECLINED, "card_declined"))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()
        vm.onCardNumberChange("4000 0000 0000 0002")
        vm.onHolderNameChange("Lucía")
        vm.pay()
        dispatcher.scheduler.advanceUntilIdle()
        assertNotNull(vm.state.value.declinedMessageRes)

        vm.onCardNumberChange("4242 4242 4242 4242")

        assertNull(vm.state.value.declinedMessageRes)
    }

    @Test
    fun `una orden vencida durante el pago bloquea el checkout`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        repo.payResult = Result.failure(AppError.Conflict(code = "ORDER_NOT_PAYABLE"))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onCardNumberChange("4242 4242 4242 4242")
        vm.onHolderNameChange("Lucía")
        vm.pay()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(R.string.cart_error_order_not_payable, vm.state.value.blockingErrorRes)
        assertFalse(vm.state.value.isPaying)
    }

    @Test
    fun `reintentar tras un error genera una Idempotency-Key nueva`() = runTest(dispatcher) {
        val repo = FakeCartRepository(cart = Result.success(cart(line(1, CartItemType.COURSE))))
        repo.checkoutResult = Result.failure(AppError.Conflict(code = "INSUFFICIENT_STOCK"))
        val vm = CheckoutViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()
        assertNotNull(vm.state.value.blockingErrorRes)

        repo.checkoutResult = Result.success(CheckoutResult(100, "pay_abc", BigDecimal("100.00"), "MXN"))
        vm.retry()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, repo.idempotencyKeys.size)
        assertNotEquals(repo.idempotencyKeys[0], repo.idempotencyKeys[1])
        assertNull(vm.state.value.blockingErrorRes)
        assertEquals("pay_abc", vm.state.value.paymentId)
    }

    // --- AddToCartViewModel ---

    @Test
    fun `agregar una prenda envia la talla y confirma`() = runTest(dispatcher) {
        val repo = FakeCartRepository()
        val vm = AddToCartViewModel(repo)

        vm.addProduct(7, "M")
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(Triple(CartItemType.PRODUCT, 7L, "M"), repo.added.single())
        assertEquals(R.string.cart_added, vm.event.value?.textRes)
        assertTrue(vm.event.value!!.success)
        assertFalse(vm.isAdding.value)
    }

    @Test
    fun `agregar un curso ya comprado muestra el motivo y no es exito`() = runTest(dispatcher) {
        val repo = FakeCartRepository()
        repo.addResult = Result.failure(AppError.Conflict(code = "COURSE_ALREADY_OWNED"))
        val vm = AddToCartViewModel(repo)

        vm.addCourse(10)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(R.string.cart_error_course_already_owned, vm.event.value?.textRes)
        assertFalse(vm.event.value!!.success)
    }

    @Test
    fun `un curso gratis se inscribe directo sin pasar por el carrito`() = runTest(dispatcher) {
        val repo = FakeCartRepository()
        val vm = AddToCartViewModel(repo)

        vm.enrollFreeCourse(3)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(3L), repo.enrolled)
        assertTrue(repo.added.isEmpty())
        assertEquals(R.string.course_enrolled_ok, vm.event.value?.textRes)
    }

    // --- Mensajes de error ---

    @Test
    fun `los codigos del backend se traducen a mensajes distintos`() {
        assertEquals(R.string.cart_error_insufficient_stock, AppError.Conflict("INSUFFICIENT_STOCK").toCartMessageRes())
        assertEquals(R.string.cart_error_course_already_owned, AppError.Conflict("COURSE_ALREADY_OWNED").toCartMessageRes())
        assertEquals(R.string.cart_error_checkout_in_progress, AppError.Conflict("CHECKOUT_IN_PROGRESS").toCartMessageRes())
        assertEquals(R.string.cart_error_empty, AppError.Unknown(code = "EMPTY_CART").toCartMessageRes())
        assertEquals(R.string.cart_error_course_not_free, AppError.Unknown(code = "COURSE_NOT_FREE").toCartMessageRes())
        assertEquals(R.string.cart_error_server, AppError.Server(500).toCartMessageRes())
        assertEquals(R.string.error_network, AppError.Network().toCartMessageRes())
    }

    @Test
    fun `los motivos de rechazo de tarjeta tienen su propio mensaje`() {
        assertEquals(R.string.payment_declined_insufficient_funds, paymentFailureMessageRes("insufficient_funds"))
        assertEquals(R.string.payment_declined_expired_card, paymentFailureMessageRes("expired_card"))
        assertEquals(R.string.payment_declined_generic, paymentFailureMessageRes("card_declined"))
        assertEquals(R.string.payment_declined_generic, paymentFailureMessageRes(null))
    }

    @Test
    fun `el dinero se formatea con separador de miles y dos decimales`() {
        assertEquals("$1,700.00 MXN", BigDecimal("1700").formatMoney("MXN"))
        assertEquals("$0.50 MXN", BigDecimal("0.5").formatMoney("MXN"))
    }

    // --- Repositorio falso ---

    private class FakeCartRepository(
        var cart: Result<Cart> = Result.success(Cart.EMPTY),
        private val addresses: List<Address> = emptyList()
    ) : CartRepository {
        var updateResult: Result<Cart> = Result.success(Cart.EMPTY)
        var removeResult: Result<Cart> = Result.success(Cart.EMPTY)
        var addResult: Result<Cart> = Result.success(Cart.EMPTY)
        var checkoutResult: Result<CheckoutResult> =
            Result.success(CheckoutResult(100, "pay_abc", BigDecimal("100.00"), "MXN"))
        var payResult: Result<Order> = Result.failure(UnsupportedOperationException("sin configurar"))

        val updates = mutableListOf<Pair<Long, Int>>()
        val removed = mutableListOf<Long>()
        val added = mutableListOf<Triple<CartItemType, Long, String?>>()
        val enrolled = mutableListOf<Long>()
        val checkoutAddressIds = mutableListOf<Long?>()
        val idempotencyKeys = mutableListOf<String>()
        val payments = mutableListOf<String>()
        var addressesCalls = 0

        override suspend fun getCart() = cart

        override suspend fun addItem(type: CartItemType, itemId: Long, size: String?, quantity: Int): Result<Cart> {
            added += Triple(type, itemId, size)
            return addResult
        }

        override suspend fun updateQuantity(lineId: Long, quantity: Int): Result<Cart> {
            updates += lineId to quantity
            return updateResult
        }

        override suspend fun removeItem(lineId: Long): Result<Cart> {
            removed += lineId
            return removeResult
        }

        override suspend fun clearCart(): Result<Unit> = Result.success(Unit)

        override suspend fun checkout(addressId: Long?, idempotencyKey: String): Result<CheckoutResult> {
            checkoutAddressIds += addressId
            idempotencyKeys += idempotencyKey
            return checkoutResult
        }

        override suspend fun confirmPayment(paymentId: String, cardNumber: String, holderName: String): Result<Order> {
            payments += paymentId
            return payResult
        }

        override suspend fun getOrder(orderId: Long): Result<Order> = Result.failure(UnsupportedOperationException())

        override suspend fun getMyOrders(page: Int, size: Int): Result<PagedResult<OrderSummary>> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getAddresses(): Result<List<Address>> {
            addressesCalls++
            return Result.success(addresses)
        }

        override suspend fun createAddress(input: AddressInput, isDefault: Boolean): Result<Address> =
            Result.failure(UnsupportedOperationException())

        override suspend fun enrollFreeCourse(courseId: Long): Result<Unit> {
            enrolled += courseId
            return Result.success(Unit)
        }
    }
}
