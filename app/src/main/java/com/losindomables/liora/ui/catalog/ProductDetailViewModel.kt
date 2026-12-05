package com.losindomables.liora.ui.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.domain.model.AppError
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository
) : ViewModel() {

    private val productId: Long = checkNotNull(savedStateHandle["productId"]) {
        "productId is required"
    }

    private val _uiState = MutableStateFlow<UiState<Product>>(UiState.Loading)
    val uiState: StateFlow<UiState<Product>> = _uiState.asStateFlow()

    init {
        loadProduct()
    }

    private fun loadProduct() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            productRepository.getProduct(productId)
                .onSuccess { product ->
                    _uiState.value = UiState.Success(product)
                }
                .onFailure { exception ->
                    val error = if (exception.message?.contains("no encontrado", ignoreCase = true) == true) {
                        AppError.NotFound
                    } else {
                        AppError.NetworkError(exception.message)
                    }
                    _uiState.value = UiState.Error(error)
                }
        }
    }

    fun retry() {
        loadProduct()
    }
}