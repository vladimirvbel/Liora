package com.losindomables.liora.ui.seller.ui.course

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.data.SellerRepository
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.seller.domain.MediaPolicy
import com.losindomables.liora.seller.domain.NewCourse
import com.losindomables.liora.ui.seller.courseFieldOf
import com.losindomables.liora.ui.seller.domain.model.CourseField
import com.losindomables.liora.ui.seller.domain.model.CourseFormState
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.validation.FormValidators
import com.losindomables.liora.ui.seller.mapFields
import com.losindomables.liora.ui.seller.toAppError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CourseFormViewModel(
    private val repository: SellerRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CourseFormState())
    val state: StateFlow<CourseFormState> = _state.asStateFlow()

    private var inspectJob: Job? = null
    private var submitJob: Job? = null

    private fun clearError(field: CourseField, transform: (CourseFormState) -> CourseFormState) {
        _state.update {
            transform(it).let { s ->
                s.copy(errors = s.errors - field, serverErrors = s.serverErrors - field)
            }
        }
    }

    fun onTitleChange(title: String) = clearError(CourseField.TITLE) { it.copy(title = title) }

    fun onDescriptionChange(description: String) =
        clearError(CourseField.DESCRIPTION) { it.copy(description = description) }

    fun onLevelChange(level: String) {
        _state.update { it.copy(level = level) }
    }

    fun onCategoryChange(category: String) {
        _state.update { it.copy(category = category) }
    }

    fun onPriceChange(price: String) = clearError(CourseField.PRICE) { it.copy(price = price) }

    fun onCoverImagePicked(uri: Uri?) {
        inspectJob?.cancel()
        if (uri == null) {
            clearError(CourseField.COVER_IMAGE) {
                it.copy(coverImageUri = null, coverInfo = null, uploadedCover = null)
            }
            return
        }
        clearError(CourseField.COVER_IMAGE) {
            it.copy(coverImageUri = uri, coverInfo = null, uploadedCover = null)
        }
        inspectJob = viewModelScope.launch {
            repository.inspectMedia(uri)
                .onSuccess { info ->
                    val issue = MediaPolicy.validate(info, MediaFolder.COURSES)
                    _state.update { s ->
                        when {
                            s.coverImageUri != uri -> s
                            issue != null -> s.copy(
                                coverImageUri = null,
                                coverInfo = null,
                                errors = s.errors + (CourseField.COVER_IMAGE to FormValidators.mediaError(issue))
                            )
                            else -> s.copy(coverInfo = info)
                        }
                    }
                }
                .onFailure {
                    _state.update { s ->
                        if (s.coverImageUri != uri) s else s.copy(
                            coverImageUri = null,
                            errors = s.errors + (CourseField.COVER_IMAGE to FieldError.FILE_UNREADABLE)
                        )
                    }
                }
        }
    }

    fun onSubmit() {
        val current = _state.value
        if (current.isSubmitting) return

        val errors = mutableMapOf<CourseField, FieldError>()
        FormValidators.validateRequired(current.title)?.let { errors[CourseField.TITLE] = it }
        FormValidators.validateRequired(current.description)?.let { errors[CourseField.DESCRIPTION] = it }
        FormValidators.validatePrice(current.price)?.let { errors[CourseField.PRICE] = it }
        FormValidators.validateMedia(current.coverImageUri)?.let { errors[CourseField.COVER_IMAGE] = it }

        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors, serverErrors = emptyMap()) }
            return
        }

        val uri = current.coverImageUri ?: return
        val info = current.coverInfo ?: return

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
            val uploaded = current.uploadedCover
                ?: repository.uploadMedia(uri, info, MediaFolder.COURSES) { progress ->
                    _state.update { it.copy(uploadProgress = progress) }
                }.getOrElse { fail(it); return@launch }

            _state.update { it.copy(uploadedCover = uploaded, uploadProgress = null) }

            val course = NewCourse(
                title = current.title,
                description = current.description,
                category = current.category,
                level = current.level,
                price = current.price.trim().toBigDecimal(),
                currency = current.currency,
                coverPublicId = uploaded.publicId,
                // No hay endpoint de "publicar": se publica al crear para que el cliente lo vea.
                published = true
            )

            repository.createCourse(course)
                .onSuccess { id -> _state.value = CourseFormState(createdCourseId = id) }
                .onFailure { fail(it) }
        }
    }

    fun onCancelSubmit() {
        submitJob?.cancel()
        _state.update { it.copy(isSubmitting = false, uploadProgress = null) }
    }

    fun onCourseCreatedHandled() {
        _state.update { it.copy(createdCourseId = null) }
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
                    val mapping = app.mapFields(::courseFieldOf)
                    base.copy(
                        serverErrors = mapping.byField,
                        submitError = if (mapping.hasUnmapped) app else null
                    )
                }
                is AppError.PayloadTooLarge -> base.copy(
                    errors = s.errors + (CourseField.COVER_IMAGE to FieldError.FILE_TOO_LARGE),
                    submitError = null
                )
                else -> base.copy(submitError = app)
            }
        }
    }

    class Factory(private val repository: SellerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CourseFormViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return CourseFormViewModel(repository) as T
        }
    }
}
