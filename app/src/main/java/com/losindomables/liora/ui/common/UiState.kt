package com.losindomables.liora.ui.common

import com.losindomables.liora.domain.model.AppError

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val error: AppError) : UiState<Nothing>
}