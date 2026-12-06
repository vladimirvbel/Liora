package com.losindomables.liora.ui.seller.ui.course

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.losindomables.liora.ui.seller.domain.model.CourseField
import com.losindomables.liora.ui.seller.domain.model.CourseFormState
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.validation.FormValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CourseFormViewModel : ViewModel() {

    private val _state = MutableStateFlow(CourseFormState())
    val state: StateFlow<CourseFormState> = _state.asStateFlow()

    fun onTitleChange(title: String) {
        _state.update {
            it.copy(title = title, errors = it.errors - CourseField.TITLE)
        }
    }

    fun onDescriptionChange(description: String) {
        _state.update {
            it.copy(description = description, errors = it.errors - CourseField.DESCRIPTION)
        }
    }

    fun onLevelChange(level: String) {
        _state.update { it.copy(level = level) }
    }

    fun onCategoryChange(category: String) {
        _state.update { it.copy(category = category) }
    }

    fun onPriceChange(price: String) {
        _state.update {
            it.copy(price = price, errors = it.errors - CourseField.PRICE)
        }
    }

    fun onCoverImagePicked(uri: Uri?) {
        _state.update {
            it.copy(coverImageUri = uri, errors = it.errors - CourseField.COVER_IMAGE)
        }
    }

    fun onSubmit() {
        val currentState = _state.value
        val newErrors = mutableMapOf<CourseField, FieldError>()

        FormValidators.validateRequired(currentState.title)?.let { newErrors[CourseField.TITLE] = it }
        FormValidators.validateRequired(currentState.description)?.let { newErrors[CourseField.DESCRIPTION] = it }
        FormValidators.validatePrice(currentState.price)?.let { newErrors[CourseField.PRICE] = it }
        FormValidators.validateMedia(currentState.coverImageUri)?.let { newErrors[CourseField.COVER_IMAGE] = it }

        if (newErrors.isEmpty()) {
            _state.update { it.copy(isReady = true, errors = emptyMap()) }
            // TODO #33: llamar al repositorio para crear o actualizar el curso
        } else {
            _state.update { it.copy(errors = newErrors, isReady = false) }
        }
    }

    fun onReadyHandled() {
        _state.update { it.copy(isReady = false) }
    }
}
