package com.losindomables.liora.data.repository

import com.google.gson.GsonBuilder
import com.losindomables.liora.cart.domain.AddressInput
import com.losindomables.liora.cart.domain.CartItemType
import com.losindomables.liora.cart.domain.OrderStatus
import com.losindomables.liora.cart.domain.PaymentStatus
import com.losindomables.liora.data.local.SessionManager
import com.losindomables.liora.data.remote.ApiClient
import com.losindomables.liora.data.remote.api.CartApiService
import com.losindomables.liora.data.remote.api.CourseApiService
import com.losindomables.liora.data.remote.error.ApiErrorDeserializer
import com.losindomables.liora.data.remote.error.ApiErrorDto
import com.losindomables.liora.data.remote.error.ApiErrorMapper
import com.losindomables.liora.data.remote.interceptor.AuthInterceptor
import com.losindomables.liora.data.remote.interceptor.RetryInterceptor
import com.losindomables.liora.data.remote.interceptor.SessionEvent
import com.losindomables.liora.data.remote.interceptor.SessionEvents
import com.losindomables.liora.data.remote.interceptor.UnauthorizedInterceptor
import com.losindomables.liora.domain.error.AppError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

/** Pruebas con el JSON real del contrato del backend (carrito, checkout, pago y órdenes). */
@OptIn(ExperimentalCoroutinesApi::class)
class CartRepositoryImplTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: CartRepositoryImpl
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        val gson = GsonBuilder()
            .registerTypeAdapter(ApiErrorDto::class.java, ApiErrorDeserializer())
            .create()
        val session = NoopSession()
        val events = object : SessionEvents {
            override val events = MutableSharedFlow<SessionEvent>()
            override fun emit(event: SessionEvent) {}
        }
        val client = ApiClient(
            baseUrl = server.url("/").toString(),
            gson = gson,
            authInterceptor = AuthInterceptor(session),
            retryInterceptor = RetryInterceptor(maxRetries = 0, delayMs = 0),
            unauthorizedInterceptor = UnauthorizedInterceptor(session, events, gson),
            isDebug = false
        )

        repository = CartRepositoryImpl(
            api = client.createService(CartApiService::class.java),
            courseApi = client.createService(CourseApiService::class.java),
            errorMapper = ApiErrorMapper(gson),
            ioDispatcher = dispatcher
        )
    }

    @After
    fun tearDown() = server.shutdown()

    private val cartJson = """
        {
          "id": 9,
          "items": [
            {"id": 55, "type": "PRODUCT", "itemId": 7, "name": "Vestido de Lino", "imageUrl": "https://x/v.webp",
             "size": "M", "quantity": 2, "unitPrice": "850.00", "lineTotal": "1700.00", "currency": "MXN",
             "availableStock": 3, "available": true, "issues": []},
            {"id": 56, "type": "COURSE", "itemId": 10, "name": "Curso de patrones", "imageUrl": null,
             "size": null, "quantity": 1, "unitPrice": "599.00", "lineTotal": "599.00", "currency": "MXN",
             "availableStock": null, "available": true, "issues": []}
          ],
          "subtotal": "2299.00", "currency": "MXN", "itemsCount": 2, "unitsCount": 3,
          "requiresAddress": true, "checkoutReady": true
        }
    """

    private fun orderJson(status: String, paymentStatus: String, failure: String? = null) = """
        {
          "id": 100, "status": "$status",
          "items": [{"id": 500, "type": "COURSE", "itemId": 10, "name": "Curso", "imageUrl": null, "size": null,
                     "quantity": 1, "unitPrice": "599.00", "lineTotal": "599.00"}],
          "total": "599.00", "currency": "MXN", "requiresShipping": false, "shipping": null,
          "payment": {"paymentId": "pay_abc", "provider": "SIMULATED", "status": "$paymentStatus",
                      "amount": "599.00", "currency": "MXN", "cardBrand": "VISA", "cardLast4": "4242",
                      "failureCode": ${failure?.let { "\"$it\"" } ?: "null"}, "failureMessage": null},
          "createdAt": "2026-12-07T10:00:00Z", "expiresAt": null, "paidAt": null
        }
    """

    private fun errorJson(status: Int, code: String) =
        """{"timestamp":"2026-12-07T10:00:00Z","status":$status,"code":"$code","message":"x","errors":[]}"""

    // --- Carrito ---

    @Test
    fun `getCart mapea lineas de prenda y curso con dinero como BigDecimal`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody(cartJson))

        val cart = repository.getCart().getOrThrow()

        assertEquals("/api/v1/me/carrito", server.takeRequest().path)
        assertEquals(2, cart.items.size)
        assertEquals(BigDecimal("2299.00"), cart.subtotal)
        assertEquals(3, cart.unitsCount)
        assertTrue(cart.requiresAddress)
        assertTrue(cart.checkoutReady)

        val product = cart.items[0]
        assertEquals(55L, product.lineId)
        assertEquals(CartItemType.PRODUCT, product.type)
        assertEquals(7L, product.itemId)
        assertEquals("M", product.size)
        assertEquals(3, product.availableStock)

        val course = cart.items[1]
        assertEquals(CartItemType.COURSE, course.type)
        assertNull(course.size)
        assertNull(course.availableStock)
    }

    @Test
    fun `getCart de un cliente sin carrito devuelve vacio sin explotar`() = runTest(dispatcher) {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"id": null, "items": [], "subtotal": "0.00", "currency": "MXN", "itemsCount": 0,
                    "unitsCount": 0, "requiresAddress": false, "checkoutReady": false}"""
            )
        )

        val cart = repository.getCart().getOrThrow()

        assertTrue(cart.items.isEmpty())
        assertNull(cart.id)
        assertEquals(BigDecimal("0.00"), cart.subtotal)
    }

    @Test
    fun `addItem de prenda envia type itemId size y quantity`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody(cartJson))

        repository.addItem(CartItemType.PRODUCT, itemId = 7, size = " M ", quantity = 2)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/me/carrito/items", request.path)
        val body = request.body.readUtf8()
        assertTrue(body, body.contains("\"type\":\"PRODUCT\""))
        assertTrue(body, body.contains("\"itemId\":7"))
        assertTrue(body, body.contains("\"size\":\"M\""))
        assertTrue(body, body.contains("\"quantity\":2"))
    }

    @Test
    fun `addItem de curso no manda size ni quantity porque el backend los ignora`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody(cartJson))

        repository.addItem(CartItemType.COURSE, itemId = 10, size = "M", quantity = 5)

        val body = server.takeRequest().body.readUtf8()
        assertTrue(body, body.contains("\"type\":\"COURSE\""))
        assertTrue(body, !body.contains("size"))
        assertTrue(body, !body.contains("quantity"))
    }

    @Test
    fun `updateQuantity usa PATCH sobre el id de la linea`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody(cartJson))

        repository.updateQuantity(lineId = 55, quantity = 3)

        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/me/carrito/items/55", request.path)
        assertEquals("""{"quantity":3}""", request.body.readUtf8())
    }

    @Test
    fun `removeItem usa DELETE sobre la linea`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody(cartJson))

        repository.removeItem(55)

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/v1/me/carrito/items/55", request.path)
    }

    @Test
    fun `clearCart acepta 204 sin cuerpo`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(204))

        val result = repository.clearCart()

        assertTrue(result.isSuccess)
        assertEquals("DELETE", server.takeRequest().method)
    }

    @Test
    fun `addItem sin stock devuelve Conflict con el code INSUFFICIENT_STOCK`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(409).setBody(errorJson(409, "INSUFFICIENT_STOCK")))

        val error = repository.addItem(CartItemType.PRODUCT, 7, "M", 99).exceptionOrNull()

        assertTrue(error is AppError.Conflict)
        assertEquals("INSUFFICIENT_STOCK", (error as AppError.Conflict).code)
    }

    @Test
    fun `addItem de curso ya comprado devuelve Conflict COURSE_ALREADY_OWNED`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(409).setBody(errorJson(409, "COURSE_ALREADY_OWNED")))

        val error = repository.addItem(CartItemType.COURSE, 10).exceptionOrNull()

        assertEquals("COURSE_ALREADY_OWNED", (error as AppError.Conflict).code)
    }

    @Test
    fun `addItem invalido conserva el code INVALID_CART_ITEM`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(400).setBody(errorJson(400, "INVALID_CART_ITEM")))

        val error = repository.addItem(CartItemType.PRODUCT, 7, null, 1).exceptionOrNull()

        assertTrue(error is AppError.Unknown)
        assertEquals("INVALID_CART_ITEM", (error as AppError.Unknown).code)
    }

    // --- Checkout y pago ---

    @Test
    fun `checkout envia Idempotency-Key y addressId, y devuelve orderId y paymentId`() = runTest(dispatcher) {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"orderId": 100, "paymentId": "pay_abc", "total": "2299.00", "currency": "MXN"}""")
        )

        val result = repository.checkout(addressId = 31, idempotencyKey = "key-123").getOrThrow()

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/me/carrito/checkout", request.path)
        assertEquals("key-123", request.getHeader("Idempotency-Key"))
        assertEquals("""{"addressId":31}""", request.body.readUtf8())
        assertEquals(100L, result.orderId)
        assertEquals("pay_abc", result.paymentId)
        assertEquals(BigDecimal("2299.00"), result.total)
    }

    @Test
    fun `checkout sin direccion con prendas devuelve Validation sobre addressId`() = runTest(dispatcher) {
        server.enqueue(
            MockResponse().setResponseCode(400).setBody(
                """{"status":400,"code":"SHIPPING_ADDRESS_REQUIRED","message":"x",
                    "errors":[{"field":"addressId","message":"La dirección es obligatoria"}]}"""
            )
        )

        val error = repository.checkout(addressId = null, idempotencyKey = "k").exceptionOrNull()

        assertTrue(error is AppError.Validation)
        assertEquals("addressId", (error as AppError.Validation).fieldErrors.first().field)
    }

    @Test
    fun `checkout simultaneo con la misma clave devuelve Conflict CHECKOUT_IN_PROGRESS`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(409).setBody(errorJson(409, "CHECKOUT_IN_PROGRESS")))

        val error = repository.checkout(null, "k").exceptionOrNull()

        assertEquals("CHECKOUT_IN_PROGRESS", (error as AppError.Conflict).code)
    }

    @Test
    fun `confirmPayment usa el paymentId en la ruta y manda tarjeta y titular`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody(orderJson("PAID", "APPROVED")))

        val order = repository.confirmPayment("pay_abc", " 4242 4242 4242 4242 ", " Lucía ").getOrThrow()

        val request = server.takeRequest()
        assertEquals("/api/v1/pagos/simulados/pay_abc/confirmar", request.path)
        val body = request.body.readUtf8()
        assertTrue(body, body.contains("\"cardNumber\":\"4242 4242 4242 4242\""))
        assertTrue(body, body.contains("\"holderName\":\"Lucía\""))
        assertEquals(OrderStatus.PAID, order.status)
        assertEquals(PaymentStatus.APPROVED, order.payment?.status)
    }

    @Test
    fun `un rechazo de tarjeta llega como exito con pago DECLINED y orden pendiente`() = runTest(dispatcher) {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody(orderJson("PENDING_PAYMENT", "DECLINED", failure = "insufficient_funds"))
        )

        val result = repository.confirmPayment("pay_abc", "4000 0000 0000 9995", "Lucía")

        // No es un error de red: el ViewModel debe poder reintentar con otra tarjeta.
        assertTrue(result.isSuccess)
        val order = result.getOrThrow()
        assertEquals(OrderStatus.PENDING_PAYMENT, order.status)
        assertEquals(PaymentStatus.DECLINED, order.payment?.status)
        assertEquals("insufficient_funds", order.payment?.failureCode)
    }

    @Test
    fun `confirmPayment de una orden vencida devuelve Conflict ORDER_NOT_PAYABLE`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(409).setBody(errorJson(409, "ORDER_NOT_PAYABLE")))

        val error = repository.confirmPayment("pay_abc", "4242 4242 4242 4242", "L").exceptionOrNull()

        assertEquals("ORDER_NOT_PAYABLE", (error as AppError.Conflict).code)
    }

    @Test
    fun `un estado de orden desconocido no rompe el mapeo`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody(orderJson("ALGO_NUEVO", "OTRO")))

        val order = repository.getOrder(100).getOrThrow()

        assertEquals(OrderStatus.UNKNOWN, order.status)
        assertEquals(PaymentStatus.UNKNOWN, order.payment?.status)
    }

    // --- Pedidos, direcciones e inscripción ---

    @Test
    fun `getMyOrders mapea la pagina de pedidos`() = runTest(dispatcher) {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"content":[{"id":100,"status":"PAID","total":"2299.00","currency":"MXN","itemsCount":2,
                    "requiresShipping":true,"createdAt":"2026-12-07T10:00:00Z","paidAt":"2026-12-07T10:01:30Z"}],
                    "page":0,"size":10,"totalElements":1,"totalPages":1,"last":true}"""
            )
        )

        val page = repository.getMyOrders(page = 0, size = 10).getOrThrow()

        assertEquals("/api/v1/me/pedidos?page=0&size=10", server.takeRequest().path)
        assertEquals(1, page.items.size)
        assertEquals(OrderStatus.PAID, page.items[0].status)
        assertEquals(BigDecimal("2299.00"), page.items[0].total)
        assertTrue(page.last)
    }

    @Test
    fun `createAddress manda los campos recortados y omite los vacios`() = runTest(dispatcher) {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"id":31,"recipientName":"Lucía","phone":"+52 55 1234 5678","line1":"Reforma 123","line2":null,
                    "city":"CDMX","state":"CDMX","postalCode":"06600","country":"México","notes":null,
                    "isDefault":true,"createdAt":"2026-12-07T10:00:00Z"}"""
            )
        )

        val address = repository.createAddress(
            AddressInput(
                recipientName = " Lucía ", phone = "+52 55 1234 5678", line1 = "Reforma 123",
                line2 = "  ", city = "CDMX", state = "CDMX", postalCode = "06600",
                country = "México", notes = null
            ),
            isDefault = true
        ).getOrThrow()

        val body = server.takeRequest().body.readUtf8()
        assertTrue(body, body.contains("\"recipientName\":\"Lucía\""))
        assertTrue(body, body.contains("\"isDefault\":true"))
        assertTrue(body, !body.contains("line2"))
        assertEquals(31L, address.id)
        assertTrue(address.isDefault)
    }

    @Test
    fun `enrollFreeCourse acepta 204 y un curso de pago devuelve COURSE_NOT_FREE`() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(repository.enrollFreeCourse(3).isSuccess)
        assertEquals("/api/v1/cursos/3/inscripcion", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(400).setBody(errorJson(400, "COURSE_NOT_FREE")))
        val error = repository.enrollFreeCourse(10).exceptionOrNull()
        assertEquals("COURSE_NOT_FREE", (error as AppError.Unknown).code)
    }

    private class NoopSession : SessionManager {
        override val token = MutableStateFlow<String?>(null)
        override val role = MutableStateFlow<String?>(null)
        override val isDarkMode = MutableStateFlow<Boolean?>(null)
        override val avatarUri = MutableStateFlow<String?>(null)
        override suspend fun setDarkMode(isDark: Boolean) {}
        override suspend fun setAvatarUri(uri: String) {}
        override suspend fun saveSession(token: String, role: String) {}
        override suspend fun clearSession() {}
    }
}
