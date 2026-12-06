package com.losindomables.liora.ui.catalog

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

class CatalogViewModel(
    private val productRepository: ProductRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Product>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Product>>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _isServerWakingUp = MutableStateFlow(false)
    val isServerWakingUp: StateFlow<Boolean> = _isServerWakingUp.asStateFlow()

    private var currentPage = 0
    private val pageSize = 10
    var isLastPage = false
        private set

    private var coldStartJob: Job? = null

    init {
        loadProducts()
    }

    fun loadProducts() {
        fetchProducts(isPullToRefresh = false)
    }

    fun refresh() {
        fetchProducts(isPullToRefresh = true)
    }

    private fun fetchProducts(isPullToRefresh: Boolean) {
        coldStartJob?.cancel()
        _isServerWakingUp.value = false
        _isLoadingMore.value = false
        currentPage = 0
        isLastPage = false

        if (isPullToRefresh) {
            _isRefreshing.value = true
        } else {
            _uiState.value = UiState.Loading
        }

        coldStartJob = viewModelScope.launch {
            delay(3000)
            if (_uiState.value is UiState.Loading || _isRefreshing.value) {
                _isServerWakingUp.value = true
            }
        }

        viewModelScope.launch {
            productRepository.getProducts(page = 0, size = pageSize)
                .onSuccess { pagedResult ->
                    coldStartJob?.cancel()
                    _isServerWakingUp.value = false
                    _isRefreshing.value = false
                    isLastPage = pagedResult.last
                    _uiState.value = UiState.Success(pagedResult.items)
                }
                .onFailure { exception ->
                    coldStartJob?.cancel()
                    _isServerWakingUp.value = false
                    _isRefreshing.value = false
                    val modelError = mapThrowableToModelError(exception)
                    _uiState.value = UiState.Error(modelError)
                }
        }
    }

    fun loadNextPage() {
        if (_isLoadingMore.value || isLastPage || _uiState.value !is UiState.Success) {
            return
        }

        _isLoadingMore.value = true
        val nextPage = currentPage + 1

        viewModelScope.launch {
            productRepository.getProducts(page = nextPage, size = pageSize)
                .onSuccess { pagedResult ->
                    _isLoadingMore.value = false
                    currentPage = nextPage
                    isLastPage = pagedResult.last
                    val currentList = (_uiState.value as? UiState.Success)?.data.orEmpty()
                    _uiState.value = UiState.Success(currentList + pagedResult.items)
                }
                .onFailure {
                    _isLoadingMore.value = false
                }
        }
    }

    fun retry() {
        loadProducts()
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
