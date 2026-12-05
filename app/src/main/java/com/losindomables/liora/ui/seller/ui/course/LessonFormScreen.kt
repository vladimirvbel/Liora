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
import com.losindomables.liora.ui.seller.domain.model.LessonField
import com.losindomables.liora.ui.seller.domain.model.LessonFormState
import com.losindomables.liora.ui.seller.ui.components.FormTextField
import com.losindomables.liora.ui.seller.ui.components.MediaType
import com.losindomables.liora.ui.seller.ui.components.MediaPickerField

@Composable
fun LessonFormRoute(
    courseId: Int, // P-03 indicates it might be linked to a Course
    onNavigateBack: () -> Unit,
    viewModel: LessonFormViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LessonFormScreen(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onOrderChange = viewModel::onOrderChange,
        onVideoPicked = { viewModel.onVideoPicked(it) },
        onSubmit = viewModel::onSubmit,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonFormScreen(
    state: LessonFormState,
    onTitleChange: (String) -> Unit,
    onOrderChange: (String) -> Unit,
    onVideoPicked: (android.net.Uri?) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nueva Lección") },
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
                label = "Título de la lección",
                error = state.errors[LessonField.TITLE]
            )

            FormTextField(
                value = state.order,
                onValueChange = onOrderChange,
                label = "Orden (opcional)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                error = state.errors[LessonField.ORDER]
            )

            Spacer(modifier = Modifier.height(16.dp))

            MediaPickerField(
                label = "Video de la lección",
                uri = state.videoUri,
                mediaType = MediaType.VIDEO,
                error = state.errors[LessonField.VIDEO],
                onPicked = onVideoPicked
            )

            Spacer(modifier = Modifier.height(32.dp))

            LioraPrimaryButton(
                text = "Publicar Lección",
                onClick = onSubmit
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
