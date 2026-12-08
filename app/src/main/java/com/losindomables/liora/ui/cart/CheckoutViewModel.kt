package com.losindomables.liora.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.R
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.cart.domain.Address
import com.losindomables.liora.cart.domain.Cart
import com.losindomables.liora.cart.domain.Order
import com.losindomables.liora.cart.domain.OrderStatus
import com.losindomables.liora.cart.domain.PaymentStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Estado de la pasarela. El checkout se hace al entrar (reserva stock 15 min) y el pago
 * puede reintentarse sobre el mismo `paymentId` si la tarjeta es rechazada.
 */
data class CheckoutUiState(
    val isLoading: Boolean = true,
    val cart: Cart? = null,
    val addresses: List<Address> = emptyList(),
    val selectedAddressId: Long? = null,
    val paymentId: String? = null,
    val orderId: Long? = null,
    /** Error que impide continuar (carrito vacío, sin stock, orden vencida). */
    val blockingErrorRes: Int? = null,
    val isPaying: Boolean = false,
    /** Rechazo de tarjeta: se puede reintentar, el stock sigue reservado. */
    val declinedMessageRes: Int? = null,
    val paidOrder: Order? = null,
    val cardNumber: String = "",
    val holderName: String = "",
    val cardError: Int? = null,
    val nameError: Int? = null
) {
    val requiresAddress: Boolean get() = cart?.requiresAddress == true
    val canPay: Boolean
        get() = !isPaying && paymentId != null && paidOrder == null &&
            (!requiresAddress || selectedAddressId != null)
}

class CheckoutViewModel(
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CheckoutUiState())
    val state: StateFlow<CheckoutUiState> = _state.asStateFlow()

    /** Se reusa en reintentos para que el backend no cree una segunda orden. */
    private var idempotencyKey: String = UUID.randomUUID().toString()

    init {
        start()
    }

    fun retry() {
        idempotencyKey = UUID.randomUUID().toString()
        start()
    }

    private fun start() {
        _state.update {
            it.copy(isLoading = true, blockingErrorRes = null, declinedMessageRes = null)
        }
        viewModelScope.launch {
            val cart = cartRepository.getCart().getOrElse { error ->
                _state.update {
                    it.copy(isLoading = false, blockingErrorRes = error.toCartMessageRes())
                }
                return@launch
            }

            if (cart.items.isEmpty()) {
                _state.update {
                    it.copy(isLoading = false, cart = cart, blockingErrorRes = R.string.cart_error_empty)
                }
                return@launch
            }

            // Solo pedimos direcciones si hay productos físicos; un carrito de cursos no las necesita.
            val addresses = if (cart.requiresAddress) {
                cartRepository.getAddresses().getOrElse { emptyList() }
            } else {
                emptyList()
            }
            val preselected = addresses.firstOrNull { it.isDefault }?.id ?: addresses.firstOrNull()?.id

            _state.update {
                it.copy(
                    isLoading = false,
                    cart = cart,
                    addresses = addresses,
                    selectedAddressId = preselected
                )
            }

            // Sin dirección no se puede hacer checkout: esperamos a que el usuario agregue una.
            if (cart.requiresAddress && preselected == null) {
                _state.update { it.copy(blockingErrorRes = R.string.cart_error_address_required) }
                return@launch
            }

            createOrder()
        }
    }

    private suspend fun createOrder() {
        val current = _state.value
        val addressId = if (current.requiresAddress) current.selectedAddressId else null
        cartRepository.checkout(addressId = addressId, idempotencyKey = idempotencyKey)
            .onSuccess { result ->
                _state.update {
                    it.copy(paymentId = result.paymentId, orderId = result.orderId)
                }
            }
            .onFailure { error ->
                _state.update { it.copy(blockingErrorRes = error.toCartMessageRes()) }
            }
    }

    fun onAddressSelected(addressId: Long) {
        _state.update { it.copy(selectedAddressId = addressId) }
    }

    fun onCardNumberChange(value: String) {
        // Solo dígitos y separadores: es lo que acepta el backend (^[0-9 -]{13,25}$).
        val filtered = value.filter { it.isDigit() || it == ' ' || it == '-' }.take(25)
        _state.update { it.copy(cardNumber = filtered, cardError = null, declinedMessageRes = null) }
    }

    fun onHolderNameChange(value: String) {
        _state.update { it.copy(holderName = value.take(120), nameError = null) }
    }

    fun pay() {
        val current = _state.value
        val paymentId = current.paymentId ?: return
        if (current.isPaying) return

        val digits = current.cardNumber.count { it.isDigit() }
        val cardError = if (digits !in 13..19) R.string.payment_error_card_number else null
        val nameError = if (current.holderName.isBlank()) R.string.payment_error_holder_name else null
        if (cardError != null || nameError != null) {
            _state.update { it.copy(cardError = cardError, nameError = nameError) }
            return
        }

        _state.update { it.copy(isPaying = true, declinedMessageRes = null) }
        viewModelScope.launch {
            cartRepository.confirmPayment(
                paymentId = paymentId,
                cardNumber = current.cardNumber,
                holderName = current.holderName
            )
                .onSuccess { order -> handlePaymentResult(order) }
                .onFailure { error ->
                    _state.update {
                        it.copy(isPaying = false, blockingErrorRes = error.toCartMessageRes())
                    }
                }
        }
    }

    /**
     * Un rechazo llega como 200 con `payment.status = DECLINED` y la orden sigue
     * PENDING_PAYMENT, así que no es un error de red: se deja reintentar.
     */
    private fun handlePaymentResult(order: Order) {
        val isApproved = order.payment?.status == PaymentStatus.APPROVED
        val isDeclined = order.payment?.status == PaymentStatus.DECLINED
        when {
            order.status == OrderStatus.PAID && isApproved -> _state.update {
                it.copy(isPaying = false, paidOrder = order)
            }
            isDeclined -> _state.update {
                it.copy(
                    isPaying = false,
                    declinedMessageRes = paymentFailureMessageRes(order.payment?.failureCode)
                )
            }
            order.status == OrderStatus.EXPIRED -> _state.update {
                it.copy(isPaying = false, blockingErrorRes = R.string.cart_error_order_expired)
            }
            else -> _state.update {
                it.copy(isPaying = false, declinedMessageRes = R.string.payment_declined_generic)
            }
        }
    }

    class Factory(
        private val cartRepository: CartRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CheckoutViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return CheckoutViewModel(cartRepository) as T
        }
    }
}
