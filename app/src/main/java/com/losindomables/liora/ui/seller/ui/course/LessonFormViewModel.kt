package com.losindomables.liora.ui.seller.ui.course

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.data.SellerRepository
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.seller.domain.MediaPolicy
import com.losindomables.liora.seller.domain.NewLesson
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.LessonField
import com.losindomables.liora.ui.seller.domain.model.LessonFormState
import com.losindomables.liora.ui.seller.domain.validation.FormValidators
import com.losindomables.liora.ui.seller.lessonFieldOf
import com.losindomables.liora.ui.seller.mapFields
import com.losindomables.liora.ui.seller.toAppError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LessonFormViewModel(
    private val courseId: Long,
    private val repository: SellerRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LessonFormState())
    val state: StateFlow<LessonFormState> = _state.asStateFlow()

    private var inspectJob: Job? = null
    private var submitJob: Job? = null

    private fun clearError(field: LessonField, transform: (LessonFormState) -> LessonFormState) {
        _state.update {
            transform(it).let { s ->
                s.copy(errors = s.errors - field, serverErrors = s.serverErrors - field)
            }
        }
    }

    fun onTitleChange(title: String) = clearError(LessonField.TITLE) { it.copy(title = title) }

    fun onOrderChange(order: String) = clearError(LessonField.ORDER) { it.copy(order = order) }

    fun onVideoPicked(uri: Uri?) {
        inspectJob?.cancel()
        if (uri == null) {
            clearError(LessonField.VIDEO) {
                it.copy(videoUri = null, videoInfo = null, uploadedVideo = null)
            }
            return
        }
        clearError(LessonField.VIDEO) {
            it.copy(videoUri = uri, videoInfo = null, uploadedVideo = null)
        }
        inspectJob = viewModelScope.launch {
            repository.inspectMedia(uri)
                .onSuccess { info ->
                    val issue = MediaPolicy.validate(info, MediaFolder.LESSONS)
                    _state.update { s ->
                        when {
                            s.videoUri != uri -> s
                            issue != null -> s.copy(
                                videoUri = null,
                                videoInfo = null,
                                errors = s.errors + (LessonField.VIDEO to FormValidators.mediaError(issue))
                            )
                            else -> s.copy(videoInfo = info)
                        }
                    }
                }
                .onFailure {
                    _state.update { s ->
                        if (s.videoUri != uri) s else s.copy(
                            videoUri = null,
                            errors = s.errors + (LessonField.VIDEO to FieldError.FILE_UNREADABLE)
                        )
                    }
                }
        }
    }

    fun onSubmit() {
        val current = _state.value
        if (current.isSubmitting) return

        val errors = mutableMapOf<LessonField, FieldError>()
        FormValidators.validateRequired(current.title)?.let { errors[LessonField.TITLE] = it }
        FormValidators.validateMedia(current.videoUri)?.let { errors[LessonField.VIDEO] = it }
        FormValidators.validateOptionalOrder(current.order)?.let { errors[LessonField.ORDER] = it }

        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors, serverErrors = emptyMap()) }
            return
        }

        val uri = current.videoUri ?: return
        val info = current.videoInfo ?: return
        // MediaPolicy ya garantiza que la duración es válida para LESSONS.
        val duration = info.durationSeconds ?: return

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
            // Si el video ya está en Cloudinary y solo falló el POST, no se resube (hasta 100 MB).
            val uploaded = current.uploadedVideo
                ?: repository.uploadMedia(uri, info, MediaFolder.LESSONS) { progress ->
                    _state.update { it.copy(uploadProgress = progress) }
                }.getOrElse { fail(it); return@launch }

            _state.update { it.copy(uploadedVideo = uploaded, uploadProgress = null) }

            val lesson = NewLesson(
                title = current.title,
                description = null,
                orderIndex = current.order.trim().toIntOrNull(),
                durationSeconds = duration,
                videoPublicId = uploaded.publicId
            )

            repository.createLesson(courseId, lesson)
                .onSuccess { _state.value = LessonFormState(isSaved = true) }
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
                    val mapping = app.mapFields(::lessonFieldOf)
                    base.copy(
                        serverErrors = mapping.byField,
                        submitError = if (mapping.hasUnmapped) app else null
                    )
                }
                is AppError.PayloadTooLarge -> base.copy(
                    errors = s.errors + (LessonField.VIDEO to FieldError.FILE_TOO_LARGE),
                    submitError = null
                )
                // 409 LESSON_ORDER_CONFLICT: el número de orden ya existe en el curso.
                is AppError.Conflict -> base.copy(
                    serverErrors = s.serverErrors + (LessonField.ORDER to (app.message ?: "")),
                    submitError = if (app.message.isNullOrBlank()) app else null
                )
                else -> base.copy(submitError = app)
            }
        }
    }

    class Factory(
        private val courseId: Long,
        private val repository: SellerRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(LessonFormViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return LessonFormViewModel(courseId, repository) as T
        }
    }
}
