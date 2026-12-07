package com.losindomables.liora.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.cart.domain.Cart
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un mensaje puntual (snackbar) con el id del string a mostrar una sola vez. */
data class CartMessage(val id: Long, val textRes: Int)

/**
 * Carrito del cliente. Carga, cambia cantidades y quita líneas; el checkout vive en
 * [CheckoutViewModel]. Las cantidades se actualizan optimistamente para que la UI responda.
 */
class CartViewModel(
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<Cart>>(UiState.Loading)
    val uiState: StateFlow<UiState<Cart>> = _uiState.asStateFlow()

    private val _mutatingLines = MutableStateFlow<Set<Long>>(emptySet())
    val mutatingLines: StateFlow<Set<Long>> = _mutatingLines.asStateFlow()

    private val _message = MutableStateFlow<CartMessage?>(null)
    val message: StateFlow<CartMessage?> = _message.asStateFlow()

    private var messageСounterSeed = 0L

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            cartRepository.getCart()
                .onSuccess { _uiState.value = UiState.Success(it) }
                .onFailure { _uiState.value = UiState.Error(it.toCartModelError()) }
        }
    }

    fun increment(lineId: Long) {
        val item = currentCart()?.items?.firstOrNull { it.lineId == lineId } ?: return
        val stock = item.availableStock
        if (stock != null && item.quantity >= stock) {
            emitMessage(R_string_insufficient_stock)
            return
        }
        changeQuantity(lineId, item.quantity + 1)
    }

    fun decrement(lineId: Long) {
        val item = currentCart()?.items?.firstOrNull { it.lineId == lineId } ?: return
        if (item.quantity <= 1) return
        changeQuantity(lineId, item.quantity - 1)
    }

    private fun changeQuantity(lineId: Long, quantity: Int) {
        if (lineId in _mutatingLines.value) return
        _mutatingLines.update { it + lineId }
        viewModelScope.launch {
            cartRepository.updateQuantity(lineId, quantity)
                .onSuccess { _uiState.value = UiState.Success(it) }
                .onFailure { emitMessage(it.toCartMessageRes()) }
            _mutatingLines.update { it - lineId }
        }
    }

    fun removeItem(lineId: Long) {
        if (lineId in _mutatingLines.value) return
        _mutatingLines.update { it + lineId }
        viewModelScope.launch {
            cartRepository.removeItem(lineId)
                .onSuccess { _uiState.value = UiState.Success(it) }
                .onFailure { emitMessage(it.toCartMessageRes()) }
            _mutatingLines.update { it - lineId }
        }
    }

    fun onMessageShown() {
        _message.value = null
    }

    private fun currentCart(): Cart? = (_uiState.value as? UiState.Success)?.data

    private fun emitMessage(textRes: Int) {
        messageСounterSeed += 1
        _message.value = CartMessage(messageСounterSeed, textRes)
    }

    private val R_string_insufficient_stock: Int
        get() = com.losindomables.liora.R.string.cart_error_insufficient_stock

    class Factory(
        private val cartRepository: CartRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CartViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return CartViewModel(cartRepository) as T
        }
    }
}
