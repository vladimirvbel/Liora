package com.losindomables.liora.ui.seller.ui.product

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.data.SellerRepository
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.seller.domain.MediaPolicy
import com.losindomables.liora.seller.domain.NewProduct
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.ProductField
import com.losindomables.liora.ui.seller.domain.model.ProductFormState
import com.losindomables.liora.ui.seller.domain.validation.FormValidators
import com.losindomables.liora.ui.seller.mapFields
import com.losindomables.liora.ui.seller.productFieldOf
import com.losindomables.liora.ui.seller.toAppError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProductFormViewModel(
    private val repository: SellerRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ProductFormState())
    val state: StateFlow<ProductFormState> = _state.asStateFlow()

    private var inspectJob: Job? = null
    private var submitJob: Job? = null

    private fun clearError(field: ProductField, transform: (ProductFormState) -> ProductFormState) {
        _state.update {
            transform(it).let { s ->
                s.copy(errors = s.errors - field, serverErrors = s.serverErrors - field)
            }
        }
    }

    fun onNameChange(name: String) = clearError(ProductField.NAME) { it.copy(name = name) }

    fun onDescriptionChange(description: String) =
        clearError(ProductField.DESCRIPTION) { it.copy(description = description) }

    fun onCategoryChange(category: String) {
        _state.update { it.copy(category = category) }
    }

    fun onPriceChange(price: String) = clearError(ProductField.PRICE) { it.copy(price = price) }

    fun onCurrencyChange(currency: String) {
        _state.update { it.copy(currency = currency) }
    }

    fun onStockChange(stock: String) = clearError(ProductField.STOCK) { it.copy(stock = stock) }

    fun onSizeToggle(size: String) = clearError(ProductField.SIZE) { current ->
        val newSizes = if (current.sizes.contains(size)) current.sizes - size else current.sizes + size
        current.copy(sizes = newSizes)
    }

    /** Valida formato y tamaño apenas se elige el archivo, antes de gastar datos subiéndolo. */
    fun onImagePicked(uri: Uri?) {
        inspectJob?.cancel()
        if (uri == null) {
            clearError(ProductField.IMAGE) {
                it.copy(imageUri = null, imageInfo = null, uploadedImage = null)
            }
            return
        }
        clearError(ProductField.IMAGE) {
            it.copy(imageUri = uri, imageInfo = null, uploadedImage = null)
        }
        inspectJob = viewModelScope.launch {
            repository.inspectMedia(uri)
                .onSuccess { info ->
                    val issue = MediaPolicy.validate(info, MediaFolder.PRODUCTS)
                    _state.update { s ->
                        when {
                            s.imageUri != uri -> s
                            issue != null -> s.copy(
                                imageUri = null,
                                imageInfo = null,
                                errors = s.errors + (ProductField.IMAGE to FormValidators.mediaError(issue))
                            )
                            else -> s.copy(imageInfo = info)
                        }
                    }
                }
                .onFailure {
                    _state.update { s ->
                        if (s.imageUri != uri) s else s.copy(
                            imageUri = null,
                            errors = s.errors + (ProductField.IMAGE to FieldError.FILE_UNREADABLE)
                        )
                    }
                }
        }
    }

    fun onSubmit() {
        val current = _state.value
        if (current.isSubmitting) return

        val errors = mutableMapOf<ProductField, FieldError>()
        FormValidators.validateRequired(current.name)?.let { errors[ProductField.NAME] = it }
        FormValidators.validateRequired(current.description)?.let { errors[ProductField.DESCRIPTION] = it }
        FormValidators.validatePrice(current.price)?.let { errors[ProductField.PRICE] = it }
        FormValidators.validateStock(current.stock)?.let { errors[ProductField.STOCK] = it }
        FormValidators.validateSizes(current.sizes)?.let { errors[ProductField.SIZE] = it }
        FormValidators.validateMedia(current.imageUri)?.let { errors[ProductField.IMAGE] = it }

        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors, serverErrors = emptyMap()) }
            return
        }

        val uri = current.imageUri ?: return
        // Aún se está leyendo el archivo: el botón volverá a funcionar cuando termine.
        val info = current.imageInfo ?: return

        _state.update {
            it.copy(
                isSubmitting = true,
                uploadProgress = null,
                submitError = null,
                errors = emptyMap(),
                serverErrors = emptyMap()
            )
        }

        submitJob = viewModelScope.launch {
            // Si la subida ya terminó y solo falló el POST, se reutiliza el archivo (no se resube).
            val uploaded = current.uploadedImage
                ?: repository.uploadMedia(uri, info, MediaFolder.PRODUCTS) { progress ->
                    _state.update { it.copy(uploadProgress = progress) }
                }.getOrElse { fail(it); return@launch }

            _state.update { it.copy(uploadedImage = uploaded, uploadProgress = null) }

            val product = NewProduct(
                name = current.name,
                description = current.description,
                price = current.price.trim().toBigDecimal(),
                currency = current.currency,
                size = FormValidators.joinSizes(current.sizes),
                stock = current.stock.trim().toInt(),
                imagePublicId = uploaded.publicId,
                active = current.active
            )

            repository.createProduct(product)
                .onSuccess { _state.value = ProductFormState(isSaved = true) }
                .onFailure { fail(it) }
        }
    }

    fun onCancelSubmit() {
        submitJob?.cancel()
        _state.update { it.copy(isSubmitting = false, uploadProgress = null) }
    }

    fun onSavedHandled() {
        _state.update { it.copy(isSaved = false) }
    }

    fun onSubmitErrorDismissed() {
        _state.update { it.copy(submitError = null) }
    }

    private fun fail(error: Throwable) {
        val app = error.toAppError()
        _state.update { s ->
            val base = s.copy(isSubmitting = false, uploadProgress = null)
            when (app) {
                is AppError.Validation -> {
                    val mapping = app.mapFields(::productFieldOf)
                    base.copy(
                        serverErrors = mapping.byField,
                        submitError = if (mapping.hasUnmapped) app else null
                    )
                }
                is AppError.PayloadTooLarge -> base.copy(
                    errors = s.errors + (ProductField.IMAGE to FieldError.FILE_TOO_LARGE),
                    submitError = null
                )
                else -> base.copy(submitError = app)
            }
        }
    }

    class Factory(private val repository: SellerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ProductFormViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return ProductFormViewModel(repository) as T
        }
    }
}
