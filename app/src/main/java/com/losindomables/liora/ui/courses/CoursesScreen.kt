package com.losindomables.liora.ui.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.losindomables.liora.R
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.components.EmptyView
import com.losindomables.liora.ui.common.components.ErrorView
import com.losindomables.liora.ui.common.components.LoadingView
import com.losindomables.liora.ui.theme.LioraTheme

@Composable
fun CoursesScreen(
    viewModel: CoursesViewModel,
    onCourseClick: (String) -> Unit,
    onBackClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()

    CoursesScreenContent(
        uiState = uiState,
        selectedFilter = selectedFilter,
        onFilterSelected = viewModel::onFilterSelected,
        onCourseClick = onCourseClick,
        onRetry = viewModel::retry,
        onBackClick = onBackClick,
        onProfileClick = onProfileClick,
        modifier = modifier
    )
}

@Composable
fun CoursesScreenContent(
    uiState: UiState<List<CourseUi>>,
    selectedFilter: CourseFilter,
    onFilterSelected: (CourseFilter) -> Unit,
    onCourseClick: (String) -> Unit,
    onRetry: () -> Unit,
    onBackClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MyCoursesHeader(
            onBackClick = onBackClick,
            onProfileClick = onProfileClick
        )

        CourseFilterRow(
            selectedFilter = selectedFilter,
            onFilterSelected = onFilterSelected
        )

        when (uiState) {
            is UiState.Loading -> LoadingView(modifier = Modifier.weight(1f))
            is UiState.Error -> ErrorView(
                error = uiState.error,
                onRetry = onRetry,
                modifier = Modifier.weight(1f)
            )
            is UiState.Success -> {
                val filteredCourses = when (selectedFilter) {
                    CourseFilter.IN_PROGRESS -> uiState.data.filter { !it.isCompleted }
                    CourseFilter.COMPLETED -> uiState.data.filter { it.isCompleted }
                }

                if (filteredCourses.isEmpty()) {
                    val emptyMessage = if (selectedFilter == CourseFilter.COMPLETED && uiState.data.isNotEmpty()) {
                        stringResource(R.string.my_courses_empty_completed)
                    } else {
                        stringResource(R.string.courses_empty)
                    }
                    EmptyView(
                        message = emptyMessage,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(
                            items = filteredCourses,
                            key = { it.id }
                        ) { course ->
                            MyCourseCard(
                                course = course,
                                onClick = { onCourseClick(course.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyCoursesHeader(
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.course_player_back)
                    )
                }

                Text(
                    text = stringResource(R.string.my_courses_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onProfileClick) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = stringResource(R.string.my_courses_profile)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun CourseFilterRow(
    selectedFilter: CourseFilter,
    onFilterSelected: (CourseFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CourseFilterPill(
            text = stringResource(R.string.my_courses_filter_in_progress),
            selected = selectedFilter == CourseFilter.IN_PROGRESS,
            onClick = { onFilterSelected(CourseFilter.IN_PROGRESS) }
        )
        CourseFilterPill(
            text = stringResource(R.string.my_courses_filter_completed),
            selected = selectedFilter == CourseFilter.COMPLETED,
            onClick = { onFilterSelected(CourseFilter.COMPLETED) }
        )
    }
}

@Composable
private fun CourseFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = if (selected) 4.dp else 2.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
        )
    }
}

@Composable
fun MyCourseCard(
    course: CourseUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actionLabel = when {
        course.progressPercent >= 100 -> stringResource(R.string.my_courses_action_review)
        course.progressPercent > 0 -> stringResource(R.string.my_courses_action_continue)
        else -> stringResource(R.string.my_courses_action_start)
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 3.dp,
            pressedElevation = 6.dp
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            var imageState by remember(course.thumbnailUrl) {
                mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
            }

            Box(
                modifier = Modifier
                    .width(114.dp)
                    .height(172.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = course.thumbnailUrl,
                    contentDescription = course.title,
                    contentScale = ContentScale.Crop,
                    onState = { imageState = it },
                    modifier = Modifier.fillMaxSize()
                )
                when (imageState) {
                    is AsyncImagePainter.State.Loading,
                    is AsyncImagePainter.State.Empty -> CourseCoverPlaceholder(isError = false)
                    is AsyncImagePainter.State.Error -> CourseCoverPlaceholder(isError = true)
                    is AsyncImagePainter.State.Success -> Unit
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 172.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = course.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = course.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    CourseLinearProgressBar(progressPercent = course.progressPercent)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.my_courses_progress_completed,
                            course.progressPercent
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.End)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(14.dp), clip = false)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseLinearProgressBar(
    progressPercent: Int,
    modifier: Modifier = Modifier
) {
    val fraction = (progressPercent.coerceIn(0, 100)) / 100f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun CourseCoverPlaceholder(
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (isError) {
            Icon(
                imageVector = Icons.Default.BrokenImage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        } else {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

private val previewCourses = listOf(
    CourseUi(
        id = "course-1",
        title = "Curso de costura de patrones básicos",
        description = "Costura de Patrones Básicos, domina la costura de Patrones Básicos.",
        thumbnailUrl = null,
        instructorName = "Atelier Liora",
        lessonCount = 3,
        progressPercent = 65
    ),
    CourseUi(
        id = "course-2",
        title = "Aprende costura en máquina",
        description = "Iniciación a la Costura a Máquina y acabados profesionales.",
        thumbnailUrl = null,
        instructorName = "Sofía Méndez",
        lessonCount = 3,
        progressPercent = 65
    ),
    CourseUi(
        id = "course-3",
        title = "Costura de Prendas para Niños",
        description = "Costura prendas para niños. Patrones cómodos y confección paso a paso.",
        thumbnailUrl = null,
        instructorName = "Valentina Cruz",
        lessonCount = 3,
        progressPercent = 0
    )
)

@Preview(showBackground = true, name = "My Courses Light")
@Composable
private fun CoursesScreenLightPreview() {
    LioraTheme(darkTheme = false) {
        CoursesScreenContent(
            uiState = UiState.Success(previewCourses),
            selectedFilter = CourseFilter.IN_PROGRESS,
            onFilterSelected = {},
            onCourseClick = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true, name = "My Courses Dark")
@Composable
private fun CoursesScreenDarkPreview() {
    LioraTheme(darkTheme = true) {
        CoursesScreenContent(
            uiState = UiState.Success(previewCourses),
            selectedFilter = CourseFilter.IN_PROGRESS,
            onFilterSelected = {},
            onCourseClick = {},
            onRetry = {}
        )
    }
}
