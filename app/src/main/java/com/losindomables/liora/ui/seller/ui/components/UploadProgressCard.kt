package com.losindomables.liora.ui.seller.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.losindomables.liora.R
import com.losindomables.liora.ui.common.toUserMessage
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraRose

/**
 * Tarjeta con el estado de la subida: porcentaje real mientras se envía a Cloudinary
 * y un indicador indeterminado mientras el backend guarda. Incluye el botón de cancelar.
 */
@Composable
fun UploadProgressCard(
    progress: Float?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val label = when {
                progress == null -> stringResource(R.string.seller_upload_preparing)
                progress >= 1f -> stringResource(R.string.seller_upload_saving)
                else -> stringResource(R.string.seller_upload_progress, (progress * 100).toInt())
            }
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = LioraBlack)

            if (progress == null || progress >= 1f) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = LioraRose)
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = LioraRose
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.seller_upload_cancel))
                }
            }
        }
    }
}

/** Error general del envío (403, red, 5xx...) que no pertenece a ningún campo. */
@Composable
fun SubmitErrorBanner(error: Throwable?, modifier: Modifier = Modifier) {
    if (error == null) return
    val context = LocalContext.current
    val message = (error as? AppError)?.toUserMessage(context)
        ?: stringResource(R.string.error_unknown)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}

/** Confirmación antes de salir con una subida en curso. */
@Composable
fun ConfirmCancelUploadDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.seller_upload_exit_title)) },
        text = { Text(stringResource(R.string.seller_upload_exit_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.seller_upload_exit_confirm), color = Color(0xFFB3261E))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.seller_upload_exit_dismiss))
            }
        }
    )
}
