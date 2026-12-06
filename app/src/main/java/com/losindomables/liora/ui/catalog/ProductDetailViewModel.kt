package com.losindomables.liora.ui.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.domain.error.AppException
import com.losindomables.liora.domain.model.AppError
import com.losindomables.liora.domain.error.AppError as DomainAppError
import com.losindomables.liora.ui.common.UiState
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

    init {
        loadProduct()
    }

    fun loadProduct() {
        coldStartJob?.cancel()
        _isServerWakingUp.value = false
        _uiState.value = UiState.Loading

        coldStartJob = viewModelScope.launch {
            delay(3000)
            if (_uiState.value is UiState.Loading) {
                _isServerWakingUp.value = true
            }
        }

        viewModelScope.launch {
            productRepository.getProduct(productId)
                .onSuccess { product ->
                    coldStartJob?.cancel()
                    _isServerWakingUp.value = false
                    _uiState.value = UiState.Success(product)
                }
                .onFailure { exception ->
                    coldStartJob?.cancel()
                    _isServerWakingUp.value = false
                    val modelError = mapThrowableToModelError(exception)
                    _uiState.value = UiState.Error(modelError)
                }
        }
    }

    fun retry() {
        loadProduct()
    }

    private fun mapThrowableToModelError(exception: Throwable): AppError {
        val domainError = (exception as? AppException)?.appError
        return when (domainError) {
            is DomainAppError.Network -> AppError.NetworkError(domainError.exception?.message ?: exception.message)
            is DomainAppError.Server -> AppError.ServerError(domainError.code)
            is DomainAppError.NotFound -> AppError.NotFound
            is DomainAppError.Unknown -> AppError.UnknownError(domainError.message ?: exception.message)
            null -> {
                if (exception.message?.contains("no encontrado", ignoreCase = true) == true) {
                    AppError.NotFound
                } else {
                    AppError.NetworkError(exception.message)
                }
            }
            else -> AppError.UnknownError(exception.message)
        }
    }
}
