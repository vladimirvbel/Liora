package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.AddCartItemRequest
import com.losindomables.liora.data.remote.dto.AddressDto
import com.losindomables.liora.data.remote.dto.AddressRequest
import com.losindomables.liora.data.remote.dto.CartDto
import com.losindomables.liora.data.remote.dto.CheckoutRequest
import com.losindomables.liora.data.remote.dto.CheckoutResponseDto
import com.losindomables.liora.data.remote.dto.OrderDto
import com.losindomables.liora.data.remote.dto.OrderSummaryDto
import com.losindomables.liora.data.remote.dto.PagedResultDto
import com.losindomables.liora.data.remote.dto.PaymentConfirmRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Carrito, checkout, pago simulado, órdenes y direcciones. Todo requiere JWT y rol CLIENTE.
 */
interface CartApiService {

    @GET("api/v1/me/carrito")
    suspend fun getCart(): Response<CartDto>

    @POST("api/v1/me/carrito/items")
    suspend fun addItem(@Body body: AddCartItemRequest): Response<CartDto>

    /** `lineId` es `items[].id` (la línea), no el id del producto o curso. */
    @PATCH("api/v1/me/carrito/items/{lineId}")
    suspend fun updateItemQuantity(
        @Path("lineId") lineId: Long,
        @Body body: com.losindomables.liora.data.remote.dto.UpdateCartItemRequest
    ): Response<CartDto>

    @DELETE("api/v1/me/carrito/items/{lineId}")
    suspend fun removeItem(@Path("lineId") lineId: Long): Response<CartDto>

    @DELETE("api/v1/me/carrito")
    suspend fun clearCart(): Response<Unit>

    /**
     * O-01. `Idempotency-Key` evita una orden duplicada si el usuario toca dos veces;
     * reintentar con la misma clave devuelve la orden ya creada.
     */
    @POST("api/v1/me/carrito/checkout")
    suspend fun checkout(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CheckoutRequest
    ): Response<CheckoutResponseDto>

    /** O-04. El `paymentId` ("pay_...") viene del checkout, no es el orderId. */
    @POST("api/v1/pagos/simulados/{paymentId}/confirmar")
    suspend fun confirmPayment(
        @Path("paymentId") paymentId: String,
        @Body body: PaymentConfirmRequest
    ): Response<OrderDto>

    @GET("api/v1/ordenes/{id}")
    suspend fun getOrder(@Path("id") id: Long): Response<OrderDto>

    @GET("api/v1/me/pedidos")
    suspend fun getMyOrders(
        @Query("page") page: Int? = null,
        @Query("size") size: Int? = null
    ): Response<PagedResultDto<OrderSummaryDto>>

    @GET("api/v1/me/pedidos/{id}")
    suspend fun getMyOrder(@Path("id") id: Long): Response<OrderDto>

    @GET("api/v1/me/direcciones")
    suspend fun getAddresses(): Response<List<AddressDto>>

    @POST("api/v1/me/direcciones")
    suspend fun createAddress(@Body body: AddressRequest): Response<AddressDto>

    @PUT("api/v1/me/direcciones/{id}")
    suspend fun updateAddress(@Path("id") id: Long, @Body body: AddressRequest): Response<AddressDto>

    @DELETE("api/v1/me/direcciones/{id}")
    suspend fun deleteAddress(@Path("id") id: Long): Response<Unit>
}
