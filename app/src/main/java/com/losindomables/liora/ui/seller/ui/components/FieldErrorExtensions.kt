package com.losindomables.liora.ui.seller.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.losindomables.liora.R
import com.losindomables.liora.ui.seller.domain.model.FieldError

/**
 * Traduce un [FieldError] a su mensaje localizado en `strings.xml`.
 */
@Composable
fun FieldError.toErrorMessage(): String = when (this) {
    FieldError.REQUIRED -> stringResource(R.string.seller_error_required)
    FieldError.NOT_NUMERIC -> stringResource(R.string.seller_error_not_numeric)
    FieldError.MUST_BE_POSITIVE -> stringResource(R.string.seller_error_must_be_positive)
    FieldError.NEGATIVE_VALUE -> stringResource(R.string.seller_error_negative)
    FieldError.NOT_INTEGER -> stringResource(R.string.seller_error_not_integer)
    FieldError.MAX_TWO_DECIMALS -> stringResource(R.string.seller_error_max_two_decimals)
    FieldError.UNSUPPORTED_FORMAT -> stringResource(R.string.seller_error_unsupported_format)
    FieldError.FILE_TOO_LARGE -> stringResource(R.string.seller_error_file_too_large)
    FieldError.FILE_TOO_LONG -> stringResource(R.string.seller_error_file_too_long)
    FieldError.FILE_EMPTY -> stringResource(R.string.seller_error_file_empty)
    FieldError.FILE_UNREADABLE -> stringResource(R.string.seller_error_file_unreadable)
    FieldError.SIZES_TOO_LONG -> stringResource(R.string.seller_error_sizes_too_long)
}
