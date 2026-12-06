package com.losindomables.liora.ui.common

import com.losindomables.liora.domain.error.AppError

/**
 * Representa el estado común para cargas y recuperaciones de datos en UI.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val error: AppError) : UiState<Nothing>
}
