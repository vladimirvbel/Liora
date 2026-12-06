package com.losindomables.liora.ui.seller.ui.components

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

/**
 * Vista previa de imagen seleccionada mediante Coil.
 */
@Composable
fun ImagePreview(
    uri: Uri,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = uri,
        contentDescription = "Vista previa de imagen",
        modifier = modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
}
