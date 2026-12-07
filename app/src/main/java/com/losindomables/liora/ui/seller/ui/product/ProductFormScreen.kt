package com.losindomables.liora.ui.seller.ui.product

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.losindomables.liora.R
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.ProductField
import com.losindomables.liora.ui.seller.domain.model.ProductFormState
import com.losindomables.liora.ui.seller.ui.components.ConfirmCancelUploadDialog
import com.losindomables.liora.ui.seller.ui.components.FormTextField
import com.losindomables.liora.ui.seller.ui.components.MediaPickerField
import com.losindomables.liora.ui.seller.ui.components.MediaType
import com.losindomables.liora.ui.seller.ui.components.SellerFormTab
import com.losindomables.liora.ui.seller.ui.components.SellerPillButton
import com.losindomables.liora.ui.seller.ui.components.SellerSegmentedSwitch
import com.losindomables.liora.ui.seller.ui.components.SizeSelector
import com.losindomables.liora.ui.seller.ui.components.SubmitErrorBanner
import com.losindomables.liora.ui.seller.ui.components.UploadProgressCard
import com.losindomables.liora.ui.seller.ui.components.toErrorMessage
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraCoral
import com.losindomables.liora.ui.theme.LioraTheme

@Composable
fun ProductFormRoute(
    onNavigateBack: () -> Unit,
    onSwitchToCourse: () -> Unit = {},
    viewModel: ProductFormViewModel
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.seller_product_saved_message)
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            snackbarHostState.showSnackbar(savedMessage)
            viewModel.onSavedHandled()
        }
    }

    // Con una subida en curso, salir la cancelaría: se pide confirmación.
    BackHandler(enabled = state.isSubmitting) { showExitDialog = true }
    if (showExitDialog) {
        ConfirmCancelUploadDialog(
            onConfirm = {
                showExitDialog = false
                viewModel.onCancelSubmit()
                onNavigateBack()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    ProductFormScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onPriceChange = viewModel::onPriceChange,
        onStockChange = viewModel::onStockChange,
        onSizeToggle = viewModel::onSizeToggle,
        onImagePicked = viewModel::onImagePicked,
        onSubmit = viewModel::onSubmit,
        onCancelSubmit = viewModel::onCancelSubmit,
        onSwitchToCourse = onSwitchToCourse,
        onNavigateBack = {
            if (state.isSubmitting) showExitDialog = true else onNavigateBack()
        }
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
    onImagePicked: (Uri?) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: () -> Unit,
    onCancelSubmit: () -> Unit = {},
    onSwitchToCourse: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        containerColor = LioraCoral,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Subir",
                        fontWeight = FontWeight.SemiBold,
                        color = LioraBlack
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LioraCoral
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = LioraBlack
                        )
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
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SellerSegmentedSwitch(
                selectedTab = SellerFormTab.PRODUCT,
                onSelectProduct = {},
                onSelectCourse = onSwitchToCourse
            )

            MediaPickerField(
                label = "Foto de la prenda",
                pickerPrompt = "Sube fotos de la prenda",
                uri = state.imageUri,
                mediaType = MediaType.IMAGE,
                error = state.errors[ProductField.IMAGE],
                serverError = state.serverErrors[ProductField.IMAGE],
                enabled = !state.isSubmitting,
                onPicked = onImagePicked
            )

            FormTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = "Título de la prenda",
                placeholder = "Ej. Vestido de Lino Natural",
                error = state.errors[ProductField.NAME],
                serverError = state.serverErrors[ProductField.NAME],
                enabled = !state.isSubmitting
            )

            FormTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = "Descripción",
                placeholder = "Describe materiales, detalles y corte",
                singleLine = false,
                minLines = 3,
                error = state.errors[ProductField.DESCRIPTION],
                serverError = state.serverErrors[ProductField.DESCRIPTION],
                enabled = !state.isSubmitting
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormTextField(
                    value = state.price,
                    onValueChange = onPriceChange,
                    label = "Precio (${state.currency})",
                    placeholder = "850.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    error = state.errors[ProductField.PRICE],
                    serverError = state.serverErrors[ProductField.PRICE],
                    enabled = !state.isSubmitting,
                    modifier = Modifier.weight(1f)
                )

                FormTextField(
                    value = state.stock,
                    onValueChange = onStockChange,
                    label = "Cantidad / Stock",
                    placeholder = "10",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    error = state.errors[ProductField.STOCK],
                    serverError = state.serverErrors[ProductField.STOCK],
                    enabled = !state.isSubmitting,
                    modifier = Modifier.weight(1f)
                )
            }

            SizeSelector(
                selectedSizes = state.sizes,
                onSizeToggle = { if (!state.isSubmitting) onSizeToggle(it) }
            )
            (state.errors[ProductField.SIZE]?.toErrorMessage() ?: state.serverErrors[ProductField.SIZE])
                ?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Spacer(modifier = Modifier.height(6.dp))

            if (state.isSubmitting) {
                UploadProgressCard(progress = state.uploadProgress, onCancel = onCancelSubmit)
            }
            SubmitErrorBanner(error = state.submitError)

            SellerPillButton(
                text = "SUBIR PRENDA",
                onClick = onSubmit,
                enabled = !state.isSubmitting
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProductFormScreenPreview() {
    LioraTheme {
        ProductFormScreen(
            state = ProductFormState(sizes = setOf("S", "M")),
            onNameChange = {},
            onDescriptionChange = {},
            onPriceChange = {},
            onStockChange = {},
            onSizeToggle = {},
            onImagePicked = {},
            onSubmit = {},
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProductFormScreenErrorsPreview() {
    LioraTheme {
        ProductFormScreen(
            state = ProductFormState(
                price = "0",
                stock = "-1",
                errors = mapOf(
                    ProductField.NAME to FieldError.REQUIRED,
                    ProductField.PRICE to FieldError.MUST_BE_POSITIVE,
                    ProductField.STOCK to FieldError.NEGATIVE_VALUE,
                    ProductField.IMAGE to FieldError.REQUIRED
                )
            ),
            onNameChange = {},
            onDescriptionChange = {},
            onPriceChange = {},
            onStockChange = {},
            onSizeToggle = {},
            onImagePicked = {},
            onSubmit = {},
            onNavigateBack = {}
        )
    }
}
