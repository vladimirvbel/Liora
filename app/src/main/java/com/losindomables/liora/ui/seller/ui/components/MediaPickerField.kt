package com.losindomables.liora.ui.seller.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraRose

enum class MediaType { IMAGE, VIDEO }

/**
 * Selector punteado estilo Figma con vista previa lateral para imagen o video
 * usando Photo Picker sin permisos de almacenamiento.
 */
@Composable
fun MediaPickerField(
    label: String,
    uri: Uri?,
    mediaType: MediaType,
    error: FieldError?,
    onPicked: (Uri?) -> Unit,
    modifier: Modifier = Modifier,
    serverError: String? = null,
    enabled: Boolean = true,
    pickerPrompt: String = if (mediaType == MediaType.IMAGE) "Sube imagen" else "Sube video"
) {
    val isImage = mediaType == MediaType.IMAGE
    val visualMediaType = if (isImage) {
        ActivityResultContracts.PickVisualMedia.ImageOnly
    } else {
        ActivityResultContracts.PickVisualMedia.VideoOnly
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            onPicked(pickedUri)
        }
    }

    val hasError = error != null || serverError != null
    val dashBorderColor = if (hasError) {
        MaterialTheme.colorScheme.error
    } else {
        Color(0xFF9C8F8F)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(168.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.55f))
                    .drawBehind {
                        drawRoundRect(
                            color = dashBorderColor,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            ),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                        )
                    }
                    .clickable(enabled = enabled) {
                        launcher.launch(PickVisualMediaRequest(visualMediaType))
                    }
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isImage) Icons.Default.Checkroom else Icons.Default.VideoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = LioraBlack
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pickerPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = LioraBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(LioraRose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Seleccionar",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (uri != null) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                    ) {
                        if (isImage) {
                            ImagePreview(uri = uri)
                        } else {
                            VideoPreview(uri = uri)
                        }

                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Archivo seleccionado",
                            tint = Color(0xFF5D5353),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }

                    TextButton(onClick = { onPicked(null) }, enabled = enabled) {
                        Text("Quitar")
                    }
                }
            }
        }

        if (hasError) {
            Text(
                text = serverError ?: error?.toErrorMessage().orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp, start = 12.dp)
            )
        }
    }
}
