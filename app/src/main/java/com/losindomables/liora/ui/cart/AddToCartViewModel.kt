package com.losindomables.liora.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.cart.domain.CartItemType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Resultado puntual de agregar al carrito, para mostrar snackbar una sola vez. */
data class AddToCartEvent(
    val id: Long,
    val success: Boolean,
    val textRes: Int,
    val error: Throwable? = null
)

/**
 * Acción aislada de "agregar al carrito" para el detalle de prenda y el catálogo de cursos,
 * sin cargar todo el carrito (eso lo hace [CartViewModel] en su pantalla).
 */
class AddToCartViewModel(
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _isAdding = MutableStateFlow(false)
    val isAdding: StateFlow<Boolean> = _isAdding.asStateFlow()

    private val _event = MutableStateFlow<AddToCartEvent?>(null)
    val event: StateFlow<AddToCartEvent?> = _event.asStateFlow()

    private var counter = 0L

    fun addProduct(productId: Long, size: String?) {
        add(CartItemType.PRODUCT, productId, size)
    }

    fun addCourse(courseId: Long) {
        add(CartItemType.COURSE, courseId, null)
    }

    /** Cursos gratis: inscripción directa (204), sin pasar por el carrito. */
    fun enrollFreeCourse(courseId: Long) {
        if (_isAdding.value) return
        _isAdding.value = true
        viewModelScope.launch {
            cartRepository.enrollFreeCourse(courseId)
                .onSuccess { emit(true, com.losindomables.liora.R.string.course_enrolled_ok) }
                .onFailure { error -> emit(false, error.toCartMessageRes(), error = error) }
            _isAdding.value = false
        }
    }

    private fun add(type: CartItemType, itemId: Long, size: String?) {
        if (_isAdding.value) return
        _isAdding.value = true
        viewModelScope.launch {
            cartRepository.addItem(type = type, itemId = itemId, size = size, quantity = 1)
                .onSuccess { emit(true, com.losindomables.liora.R.string.cart_added) }
                .onFailure { error -> emit(false, error.toCartMessageRes(), error = error) }
            _isAdding.value = false
        }
    }

    fun onEventShown() {
        _event.value = null
    }

    private fun emit(success: Boolean, textRes: Int, error: Throwable? = null) {
        counter += 1
        _event.value = AddToCartEvent(counter, success, textRes, error)
    }

    class Factory(
        private val cartRepository: CartRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AddToCartViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return AddToCartViewModel(cartRepository) as T
        }
    }
}
