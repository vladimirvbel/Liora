package com.losindomables.liora.ui.seller.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.losindomables.liora.ui.seller.domain.model.FieldError

@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: FieldError? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = {
            if (error != null) {
                Text(text = error.toErrorMessage())
            }
        },
        keyboardOptions = keyboardOptions,
        singleLine = singleLine,
        minLines = minLines,
        modifier = modifier.fillMaxWidth()
    )
}

fun FieldError.toErrorMessage(): String = when (this) {
    FieldError.REQUIRED -> "Este campo es requerido"
    FieldError.INVALID_FORMAT -> "Formato inválido"
    FieldError.MUST_BE_POSITIVE -> "El valor debe ser mayor a cero"
    FieldError.NEGATIVE_VALUE -> "El valor no puede ser negativo"
}
