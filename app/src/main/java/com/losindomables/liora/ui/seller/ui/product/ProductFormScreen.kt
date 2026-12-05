package com.losindomables.liora.ui.seller.ui.product

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.losindomables.liora.ui.components.LioraPrimaryButton
import com.losindomables.liora.ui.seller.domain.model.ProductField
import com.losindomables.liora.ui.seller.domain.model.ProductFormState
import com.losindomables.liora.ui.seller.ui.components.FormTextField
import com.losindomables.liora.ui.seller.ui.components.MediaType
import com.losindomables.liora.ui.seller.ui.components.MediaPickerField
import com.losindomables.liora.ui.seller.ui.components.SizeSelector

@Composable
fun ProductFormRoute(
    onNavigateBack: () -> Unit,
    viewModel: ProductFormViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    ProductFormScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onPriceChange = viewModel::onPriceChange,
        onStockChange = viewModel::onStockChange,
        onSizeToggle = viewModel::onSizeToggle,
        onImagePicked = { viewModel.onImagePicked(it) },
        onSubmit = viewModel::onSubmit,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormScreen(
    state: ProductFormState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onStockChange: (String) -> Unit,
    onSizeToggle: (String) -> Unit,
    onImagePicked: (android.net.Uri?) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nueva Prenda") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            FormTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = "Nombre de la prenda",
                error = state.errors[ProductField.NAME]
            )

            FormTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = "Descripción",
                singleLine = false,
                minLines = 3,
                error = state.errors[ProductField.DESCRIPTION]
            )

            FormTextField(
                value = state.price,
                onValueChange = onPriceChange,
                label = "Precio (${state.currency})",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                error = state.errors[ProductField.PRICE]
            )

            FormTextField(
                value = state.stock,
                onValueChange = onStockChange,
                label = "Stock",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                error = state.errors[ProductField.STOCK]
            )

            Spacer(modifier = Modifier.height(8.dp))

            SizeSelector(
                selectedSizes = state.sizes,
                onSizeToggle = onSizeToggle
            )

            Spacer(modifier = Modifier.height(16.dp))

            MediaPickerField(
                label = "Portada (Imagen)",
                uri = state.imageUri,
                mediaType = MediaType.IMAGE,
                error = state.errors[ProductField.IMAGE],
                onPicked = onImagePicked
            )

            Spacer(modifier = Modifier.height(32.dp))

            LioraPrimaryButton(
                text = "Publicar",
                onClick = onSubmit
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
