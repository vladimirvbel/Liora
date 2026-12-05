package com.losindomables.liora.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.losindomables.liora.R
import com.losindomables.liora.domain.model.AppError

@Composable
fun AppError.toUserMessage(): String {
    return when (this) {
        is AppError.NetworkError -> stringResource(R.string.error_network)
        is AppError.ServerError -> stringResource(R.string.error_server, this.code)
        is AppError.NotFound -> stringResource(R.string.error_not_found)
        is AppError.UnknownError -> this.message ?: stringResource(R.string.error_unknown)
    }
}