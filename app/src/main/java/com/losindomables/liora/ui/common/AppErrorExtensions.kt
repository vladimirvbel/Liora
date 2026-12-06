package com.losindomables.liora.ui.common

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.losindomables.liora.R
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.domain.model.AppError as ModelAppError

/**
 * Traduce un `AppError` de dominio a un mensaje amigable para el usuario usando los recursos
 * de strings del sistema. De esta forma no acoplamos los textos literales a la lógica del ViewModel.
 */
fun AppError.toUserMessage(context: Context): String {
    return when (this) {
        is AppError.Unauthorized -> context.getString(R.string.error_unauthorized)
        is AppError.Forbidden -> context.getString(R.string.error_forbidden)
        is AppError.NotFound -> context.getString(R.string.error_not_found)
        is AppError.Network -> context.getString(R.string.error_network)
        is AppError.Server -> context.getString(R.string.error_server, this.code)
        is AppError.Validation -> {
            val sb = StringBuilder(context.getString(R.string.error_validation))
            this.fieldErrors.forEach { fieldError ->
                sb.append("\n- ${fieldError.field}: ${fieldError.message}")
            }
            sb.toString()
        }
        is AppError.Unknown -> this.message ?: context.getString(R.string.error_unknown)
    }
}

@Composable
fun ModelAppError.toUserMessage(): String {
    return when (this) {
        is ModelAppError.NetworkError -> stringResource(R.string.error_network)
        is ModelAppError.ServerError -> stringResource(R.string.error_server, this.code)
        is ModelAppError.NotFound -> stringResource(R.string.error_not_found)
        is ModelAppError.UnknownError -> this.message ?: stringResource(R.string.error_unknown)
    }
}
