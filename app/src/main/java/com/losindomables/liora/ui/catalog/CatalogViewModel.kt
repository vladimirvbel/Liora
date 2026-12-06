package com.losindomables.liora.ui.catalog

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

class CatalogViewModel(
    private val productRepository: ProductRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Product>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Product>>> = _uiState.asStateFlow()

    init {
        loadProducts()
    }

    private fun loadProducts() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            productRepository.getProducts()
                .onSuccess { pagedResult ->
                    _uiState.value = UiState.Success(pagedResult.items)
                }
                .onFailure { exception ->
                    _uiState.value = UiState.Error(
                        AppError.NetworkError(exception.message) // Adaptado de tu FakeProductRepository
                    )
                }
        }
    }

    fun retry() {
        loadProducts()
    }
}