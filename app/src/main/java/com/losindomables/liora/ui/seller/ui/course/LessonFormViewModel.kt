package com.losindomables.liora.ui.seller.ui.course

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.LessonField
import com.losindomables.liora.ui.seller.domain.model.LessonFormState
import com.losindomables.liora.ui.seller.domain.validation.FormValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LessonFormViewModel : ViewModel() {

    private val _state = MutableStateFlow(LessonFormState())
    val state: StateFlow<LessonFormState> = _state.asStateFlow()

    fun onTitleChange(title: String) {
        _state.update {
            it.copy(title = title, errors = it.errors - LessonField.TITLE)
        }
    }

    fun onOrderChange(order: String) {
        _state.update {
            it.copy(order = order, errors = it.errors - LessonField.ORDER)
        }
    }

    fun onVideoPicked(uri: Uri?) {
        _state.update {
            it.copy(videoUri = uri, errors = it.errors - LessonField.VIDEO)
        }
    }

    fun onSubmit() {
        val currentState = _state.value
        val newErrors = mutableMapOf<LessonField, FieldError>()

        FormValidators.validateRequired(currentState.title)?.let { newErrors[LessonField.TITLE] = it }
        FormValidators.validateMedia(currentState.videoUri)?.let { newErrors[LessonField.VIDEO] = it }

        // Optional: Validate order as stock just to ensure it's a positive integer, or assume it's optional
        if (currentState.order.isNotBlank()) {
            FormValidators.validateStock(currentState.order)?.let { newErrors[LessonField.ORDER] = it }
        }

        if (newErrors.isEmpty()) {
            _state.update { it.copy(isReady = true, errors = emptyMap()) }
            // TODO #33: llamar al repositorio para crear o actualizar la lección
        } else {
            _state.update { it.copy(errors = newErrors, isReady = false) }
        }
    }

    fun onReadyHandled() {
        _state.update { it.copy(isReady = false) }
    }
}
