package com.losindomables.liora.ui.seller.ui.product

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.ProductField
import com.losindomables.liora.ui.seller.domain.model.ProductFormState
import com.losindomables.liora.ui.seller.domain.validation.FormValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ProductFormViewModel : ViewModel() {

    private val _state = MutableStateFlow(ProductFormState())
    val state: StateFlow<ProductFormState> = _state.asStateFlow()

    fun onNameChange(name: String) {
        _state.update {
            it.copy(name = name, errors = it.errors - ProductField.NAME)
        }
    }

    fun onDescriptionChange(description: String) {
        _state.update {
            it.copy(description = description, errors = it.errors - ProductField.DESCRIPTION)
        }
    }

    fun onCategoryChange(category: String) {
        _state.update { it.copy(category = category) }
    }

    fun onPriceChange(price: String) {
        _state.update {
            it.copy(price = price, errors = it.errors - ProductField.PRICE)
        }
    }

    fun onCurrencyChange(currency: String) {
        _state.update { it.copy(currency = currency) }
    }

    fun onStockChange(stock: String) {
        _state.update {
            it.copy(stock = stock, errors = it.errors - ProductField.STOCK)
        }
    }

    fun onSizeToggle(size: String) {
        _state.update { currentState ->
            val newSizes = if (currentState.sizes.contains(size)) {
                currentState.sizes - size
            } else {
                currentState.sizes + size
            }
            currentState.copy(sizes = newSizes)
        }
    }

    fun onImagePicked(uri: Uri?) {
        _state.update {
            it.copy(imageUri = uri, errors = it.errors - ProductField.IMAGE)
        }
    }

    fun onSubmit() {
        val currentState = _state.value
        val newErrors = mutableMapOf<ProductField, FieldError>()

        FormValidators.validateRequired(currentState.name)?.let { newErrors[ProductField.NAME] = it }
        FormValidators.validateRequired(currentState.description)?.let { newErrors[ProductField.DESCRIPTION] = it }
        FormValidators.validatePrice(currentState.price)?.let { newErrors[ProductField.PRICE] = it }
        FormValidators.validateStock(currentState.stock)?.let { newErrors[ProductField.STOCK] = it }
        FormValidators.validateMedia(currentState.imageUri)?.let { newErrors[ProductField.IMAGE] = it }

        if (newErrors.isEmpty()) {
            _state.update { it.copy(isReady = true, errors = emptyMap()) }
            // TODO #33: llamar al repositorio para crear o actualizar el producto
        } else {
            _state.update { it.copy(errors = newErrors, isReady = false) }
        }
    }

    fun onReadyHandled() {
        _state.update { it.copy(isReady = false) }
    }
}
