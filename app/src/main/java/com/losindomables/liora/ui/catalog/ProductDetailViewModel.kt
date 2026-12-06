package com.losindomables.liora.ui.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.toCatalogModelError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

    private val _isServerWakingUp = MutableStateFlow(false)
    val isServerWakingUp: StateFlow<Boolean> = _isServerWakingUp.asStateFlow()

    private var coldStartJob: Job? = null
    private var loadJob: Job? = null

    init {
        loadProduct()
    }

    fun loadProduct() {
        loadJob?.cancel()
        coldStartJob?.cancel()
        _isServerWakingUp.value = false
        _uiState.value = UiState.Loading

        coldStartJob = viewModelScope.launch {
            delay(3000)
            if (_uiState.value is UiState.Loading) {
                _isServerWakingUp.value = true
            }
        }

        loadJob = viewModelScope.launch {
            productRepository.getProduct(productId)
                .onSuccess { product ->
                    coldStartJob?.cancel()
                    _isServerWakingUp.value = false
                    _uiState.value = UiState.Success(product)
                }
                .onFailure { exception ->
                    coldStartJob?.cancel()
                    _isServerWakingUp.value = false
                    _uiState.value = UiState.Error(exception.toCatalogModelError())
                }
        }
    }

    fun retry() {
        loadProduct()
    }
}
