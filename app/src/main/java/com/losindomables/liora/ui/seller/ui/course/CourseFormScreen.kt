package com.losindomables.liora.ui.seller.ui.course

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
import com.losindomables.liora.ui.seller.domain.model.CourseField
import com.losindomables.liora.ui.seller.domain.model.CourseFormState
import com.losindomables.liora.ui.seller.ui.components.FormTextField
import com.losindomables.liora.ui.seller.ui.components.MediaType
import com.losindomables.liora.ui.seller.ui.components.MediaPickerField

@Composable
fun CourseFormRoute(
    onNavigateBack: () -> Unit,
    onNavigateToLesson: (courseId: Int) -> Unit, // Simulate saving and going to lesson
    viewModel: CourseFormViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    // Temporary logic to navigate when ready
    if (state.isReady) {
        viewModel.onReadyHandled()
        onNavigateToLesson(1) // Mock Course ID
    }

    CourseFormScreen(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onPriceChange = viewModel::onPriceChange,
        onCoverImagePicked = { viewModel.onCoverImagePicked(it) },
        onSubmit = viewModel::onSubmit,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseFormScreen(
    state: CourseFormState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onCoverImagePicked: (android.net.Uri?) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo Curso") },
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
                value = state.title,
                onValueChange = onTitleChange,
                label = "Título del curso",
                error = state.errors[CourseField.TITLE]
            )

            FormTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = "Descripción",
                singleLine = false,
                minLines = 3,
                error = state.errors[CourseField.DESCRIPTION]
            )

            FormTextField(
                value = state.price,
                onValueChange = onPriceChange,
                label = "Precio",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                error = state.errors[CourseField.PRICE]
            )

            Spacer(modifier = Modifier.height(16.dp))

            MediaPickerField(
                label = "Portada del curso (Imagen)",
                uri = state.coverImageUri,
                mediaType = MediaType.IMAGE,
                error = state.errors[CourseField.COVER_IMAGE],
                onPicked = onCoverImagePicked
            )

            Spacer(modifier = Modifier.height(32.dp))

            LioraPrimaryButton(
                text = "Guardar y Agregar Lecciones",
                onClick = onSubmit
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
