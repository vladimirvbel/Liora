package com.losindomables.liora.data.repository

import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.cart.domain.Address
import com.losindomables.liora.cart.domain.AddressInput
import com.losindomables.liora.cart.domain.Cart
import com.losindomables.liora.cart.domain.CartItemType
import com.losindomables.liora.cart.domain.CheckoutResult
import com.losindomables.liora.cart.domain.Order
import com.losindomables.liora.cart.domain.OrderSummary
import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.data.remote.api.CartApiService
import com.losindomables.liora.data.remote.api.CourseApiService
import com.losindomables.liora.data.remote.dto.AddCartItemRequest
import com.losindomables.liora.data.remote.dto.AddressRequest
import com.losindomables.liora.data.remote.dto.CheckoutRequest
import com.losindomables.liora.data.remote.dto.PaymentConfirmRequest
import com.losindomables.liora.data.remote.dto.UpdateCartItemRequest
import com.losindomables.liora.data.remote.dto.toDomain
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.domain.error.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import retrofit2.Response

class CartRepositoryImpl(
    private val api: CartApiService,
    private val courseApi: CourseApiService,
    private val errorMapper: ErrorMapper,
    private val ioDispatcher: CoroutineDispatcher
) : CartRepository {

    override suspend fun getCart(): Result<Cart> = withContext(ioDispatcher) {
        call { api.getCart() }.map { it.toDomain() }
    }

    override suspend fun addItem(
        type: CartItemType,
        itemId: Long,
        size: String?,
        quantity: Int
    ): Result<Cart> = withContext(ioDispatcher) {
        val body = if (type == CartItemType.COURSE) {
            // El backend ignora size y quantity en cursos (siempre 1); no los mandamos.
            AddCartItemRequest(type = type.name, itemId = itemId)
        } else {
            AddCartItemRequest(
                type = type.name,
                itemId = itemId,
                size = size?.trim()?.takeIf { it.isNotEmpty() },
                quantity = quantity
            )
        }
        call { api.addItem(body) }.map { it.toDomain() }
    }

    override suspend fun updateQuantity(lineId: Long, quantity: Int): Result<Cart> =
        withContext(ioDispatcher) {
            call { api.updateItemQuantity(lineId, UpdateCartItemRequest(quantity)) }
                .map { it.toDomain() }
        }

    override suspend fun removeItem(lineId: Long): Result<Cart> = withContext(ioDispatcher) {
        call { api.removeItem(lineId) }.map { it.toDomain() }
    }

    override suspend fun clearCart(): Result<Unit> = withContext(ioDispatcher) {
        callUnit { api.clearCart() }
    }

    override suspend fun checkout(addressId: Long?, idempotencyKey: String): Result<CheckoutResult> =
        withContext(ioDispatcher) {
            call { api.checkout(idempotencyKey, CheckoutRequest(addressId)) }.map { it.toDomain() }
        }

    override suspend fun confirmPayment(
        paymentId: String,
        cardNumber: String,
        holderName: String
    ): Result<Order> = withContext(ioDispatcher) {
        val body = PaymentConfirmRequest(
            cardNumber = cardNumber.trim(),
            holderName = holderName.trim()
        )
        call { api.confirmPayment(paymentId, body) }.map { it.toDomain() }
    }

    override suspend fun getOrder(orderId: Long): Result<Order> = withContext(ioDispatcher) {
        call { api.getOrder(orderId) }.map { it.toDomain() }
    }

    override suspend fun getMyOrders(page: Int, size: Int): Result<PagedResult<OrderSummary>> =
        withContext(ioDispatcher) {
            call { api.getMyOrders(page = page, size = size) }.map { dto ->
                PagedResult(
                    items = dto.items.orEmpty().map { it.toDomain() },
                    page = dto.page ?: page,
                    size = dto.size ?: size,
                    totalElements = dto.totalElements ?: 0L,
                    totalPages = dto.totalPages ?: 0,
                    last = dto.last ?: true
                )
            }
        }

    override suspend fun getAddresses(): Result<List<Address>> = withContext(ioDispatcher) {
        call { api.getAddresses() }.map { list -> list.map { it.toDomain() } }
    }

    override suspend fun createAddress(input: AddressInput, isDefault: Boolean): Result<Address> =
        withContext(ioDispatcher) {
            val body = AddressRequest(
                recipientName = input.recipientName.trim(),
                phone = input.phone.trim(),
                line1 = input.line1.trim(),
                line2 = input.line2?.trim()?.takeIf { it.isNotEmpty() },
                city = input.city.trim(),
                state = input.state.trim(),
                postalCode = input.postalCode.trim(),
                country = input.country.trim(),
                notes = input.notes?.trim()?.takeIf { it.isNotEmpty() },
                isDefault = isDefault
            )
            call { api.createAddress(body) }.map { it.toDomain() }
        }

    override suspend fun enrollFreeCourse(courseId: Long): Result<Unit> = withContext(ioDispatcher) {
        callUnit { courseApi.enrollFreeCourse(courseId) }
    }

    private suspend fun <T> call(block: suspend () -> Response<T>): Result<T> = try {
        val response = block()
        val body = response.body()
        when {
            !response.isSuccessful -> Result.failure(errorMapper.mapHttpError(response))
            body == null -> Result.failure(AppError.Unknown("Empty response body"))
            else -> Result.success(body)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(errorMapper.mapException(e))
    }

    /** Para 204 sin cuerpo (vaciar carrito, inscripción gratis, borrar dirección). */
    private suspend fun callUnit(block: suspend () -> Response<Unit>): Result<Unit> = try {
        val response = block()
        if (response.isSuccessful) {
            Result.success(Unit)
        } else {
            Result.failure(errorMapper.mapHttpError(response))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(errorMapper.mapException(e))
    }
}
