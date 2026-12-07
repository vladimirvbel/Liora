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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import com.losindomables.liora.ui.seller.domain.model.LessonField
import com.losindomables.liora.ui.seller.domain.model.LessonFormState
import com.losindomables.liora.ui.seller.ui.components.ConfirmCancelUploadDialog
import com.losindomables.liora.ui.seller.ui.components.FormTextField
import com.losindomables.liora.ui.seller.ui.components.MediaPickerField
import com.losindomables.liora.ui.seller.ui.components.MediaType
import com.losindomables.liora.ui.seller.ui.components.SellerPillButton
import com.losindomables.liora.ui.seller.ui.components.SubmitErrorBanner
import com.losindomables.liora.ui.seller.ui.components.UploadProgressCard
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraCoral
import com.losindomables.liora.ui.theme.LioraRose
import com.losindomables.liora.ui.theme.LioraTheme

@Composable
fun LessonFormRoute(
    courseId: Long,
    onNavigateBack: () -> Unit,
    viewModel: LessonFormViewModel
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.seller_lesson_saved_message)
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            snackbarHostState.showSnackbar(savedMessage)
            viewModel.onSavedHandled()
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

    LessonFormScreen(
        courseId = courseId,
        state = state,
        snackbarHostState = snackbarHostState,
        onTitleChange = viewModel::onTitleChange,
        onOrderChange = viewModel::onOrderChange,
        onVideoPicked = viewModel::onVideoPicked,
        onSubmit = viewModel::onSubmit,
        onCancelSubmit = viewModel::onCancelSubmit,
        onNavigateBack = {
            if (state.isSubmitting) showExitDialog = true else onNavigateBack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonFormScreen(
    courseId: Long,
    state: LessonFormState,
    onTitleChange: (String) -> Unit,
    onOrderChange: (String) -> Unit,
    onVideoPicked: (Uri?) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: () -> Unit,
    onCancelSubmit: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        containerColor = LioraCoral,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Nueva lección",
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
            Surface(
                shape = RoundedCornerShape(50),
                color = LioraRose.copy(alpha = 0.4f)
            ) {
                Text(
                    text = "Curso asociado: #$courseId",
                    style = MaterialTheme.typography.labelLarge,
                    color = LioraBlack,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            MediaPickerField(
                label = "Video de la lección",
                pickerPrompt = "Sube video de la lección",
                uri = state.videoUri,
                mediaType = MediaType.VIDEO,
                error = state.errors[LessonField.VIDEO],
                serverError = state.serverErrors[LessonField.VIDEO],
                enabled = !state.isSubmitting,
                onPicked = onVideoPicked
            )

            FormTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = "Título de la lección",
                placeholder = "Ej. Lección 01 - Toma de medidas",
                error = state.errors[LessonField.TITLE],
                serverError = state.serverErrors[LessonField.TITLE],
                enabled = !state.isSubmitting
            )

            FormTextField(
                value = state.order,
                onValueChange = onOrderChange,
                label = "Orden (opcional)",
                placeholder = "1",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                error = state.errors[LessonField.ORDER],
                serverError = state.serverErrors[LessonField.ORDER],
                enabled = !state.isSubmitting
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (state.isSubmitting) {
                UploadProgressCard(progress = state.uploadProgress, onCancel = onCancelSubmit)
            }
            SubmitErrorBanner(error = state.submitError)

            SellerPillButton(
                text = "SUBIR LECCIÓN",
                onClick = onSubmit,
                enabled = !state.isSubmitting
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LessonFormScreenPreview() {
    LioraTheme {
        LessonFormScreen(
            courseId = 1L,
            state = LessonFormState(),
            onTitleChange = {},
            onOrderChange = {},
            onVideoPicked = {},
            onSubmit = {},
            onNavigateBack = {}
        )
    }
}
