package com.losindomables.liora.ui.seller.ui.course

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.losindomables.liora.ui.seller.domain.model.CourseField
import com.losindomables.liora.ui.seller.domain.model.CourseFormState
import com.losindomables.liora.ui.seller.ui.components.ConfirmCancelUploadDialog
import com.losindomables.liora.ui.seller.ui.components.FormTextField
import com.losindomables.liora.ui.seller.ui.components.MediaPickerField
import com.losindomables.liora.ui.seller.ui.components.MediaType
import com.losindomables.liora.ui.seller.ui.components.SellerFormTab
import com.losindomables.liora.ui.seller.ui.components.SellerPillButton
import com.losindomables.liora.ui.seller.ui.components.SellerSegmentedSwitch
import com.losindomables.liora.ui.seller.ui.components.SubmitErrorBanner
import com.losindomables.liora.ui.seller.ui.components.UploadProgressCard
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraCoral
import com.losindomables.liora.ui.theme.LioraTheme

@Composable
fun CourseFormRoute(
    onNavigateBack: () -> Unit,
    onNavigateToLesson: (courseId: Long) -> Unit,
    onSwitchToProduct: () -> Unit = {},
    viewModel: CourseFormViewModel
) {
    val state by viewModel.state.collectAsState()
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.createdCourseId) {
        state.createdCourseId?.let { id ->
            viewModel.onCourseCreatedHandled()
            onNavigateToLesson(id)
        }
    }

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

    CourseFormScreen(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onPriceChange = viewModel::onPriceChange,
        onCoverImagePicked = viewModel::onCoverImagePicked,
        onSubmit = viewModel::onSubmit,
        onCancelSubmit = viewModel::onCancelSubmit,
        onSwitchToProduct = onSwitchToProduct,
        onNavigateBack = {
            if (state.isSubmitting) showExitDialog = true else onNavigateBack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseFormScreen(
    state: CourseFormState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onCoverImagePicked: (Uri?) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: () -> Unit,
    onCancelSubmit: () -> Unit = {},
    onSwitchToProduct: () -> Unit = {}
) {
    Scaffold(
        containerColor = LioraCoral,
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
                selectedTab = SellerFormTab.COURSE,
                onSelectProduct = onSwitchToProduct,
                onSelectCourse = {}
            )

            MediaPickerField(
                label = "Portada del curso",
                pickerPrompt = "Sube portada del curso",
                uri = state.coverImageUri,
                mediaType = MediaType.IMAGE,
                error = state.errors[CourseField.COVER_IMAGE],
                serverError = state.serverErrors[CourseField.COVER_IMAGE],
                enabled = !state.isSubmitting,
                onPicked = onCoverImagePicked
            )

            FormTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = "Título del curso",
                placeholder = "Ej. Curso de costura: patrones básicos",
                error = state.errors[CourseField.TITLE],
                serverError = state.serverErrors[CourseField.TITLE],
                enabled = !state.isSubmitting
            )

            FormTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = "Descripción",
                placeholder = "Aprende desde cero a tomar medidas y trazar patrones",
                singleLine = false,
                minLines = 3,
                error = state.errors[CourseField.DESCRIPTION],
                serverError = state.serverErrors[CourseField.DESCRIPTION],
                enabled = !state.isSubmitting
            )

            FormTextField(
                value = state.price,
                onValueChange = onPriceChange,
                label = "Precio ($)",
                placeholder = "350.00",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                error = state.errors[CourseField.PRICE],
                serverError = state.serverErrors[CourseField.PRICE],
                enabled = !state.isSubmitting
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (state.isSubmitting) {
                UploadProgressCard(progress = state.uploadProgress, onCancel = onCancelSubmit)
            }
            SubmitErrorBanner(error = state.submitError)

            SellerPillButton(
                text = "SUBIR CURSO Y AGREGAR LECCIÓN",
                onClick = onSubmit,
                enabled = !state.isSubmitting
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CourseFormScreenPreview() {
    LioraTheme {
        CourseFormScreen(
            state = CourseFormState(),
            onTitleChange = {},
            onDescriptionChange = {},
            onPriceChange = {},
            onCoverImagePicked = {},
            onSubmit = {},
            onNavigateBack = {}
        )
    }
}
