package com.losindomables.liora.ui.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.losindomables.liora.R
import com.losindomables.liora.courses.domain.CourseLevel
import com.losindomables.liora.ui.cart.AddToCartViewModel
import com.losindomables.liora.ui.cart.toCartErrorMessage
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.components.EmptyView
import com.losindomables.liora.ui.common.components.ErrorView
import com.losindomables.liora.ui.common.components.LoadingView

/**
 * Catálogo público de cursos publicados (C-01). Desde aquí el cliente busca, filtra por nivel,
 * abre un curso y, por el botón de la barra, entra a "Mis cursos".
 */
@Composable
fun PublicCoursesScreen(
    viewModel: PublicCoursesViewModel,
    addToCartViewModel: AddToCartViewModel,
    onCourseClick: (String) -> Unit,
    onNavigateToMyCourses: () -> Unit,
    onNavigateToCart: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val loadMoreError by viewModel.loadMoreError.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedLevel.collectAsStateWithLifecycle()
    val isAdding by addToCartViewModel.isAdding.collectAsStateWithLifecycle()
    val addEvent by addToCartViewModel.event.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(addEvent?.id) {
        val event = addEvent ?: return@LaunchedEffect
        val messageText = if (event.error != null) {
            event.error.toCartErrorMessage(context)
        } else {
            context.getString(event.textRes)
        }
        val result = snackbarHostState.showSnackbar(
            message = messageText,
            actionLabel = if (event.success) context.getString(R.string.cart_open) else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) onNavigateToCart()
        addToCartViewModel.onEventShown()
    }

    PublicCoursesContent(
        uiState = uiState,
        isRefreshing = isRefreshing,
        isLoadingMore = isLoadingMore,
        loadMoreError = loadMoreError,
        searchQuery = searchQuery,
        selectedLevel = selectedLevel,
        isAdding = isAdding,
        snackbarHostState = snackbarHostState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onLevelSelected = viewModel::onLevelSelected,
        onCourseClick = onCourseClick,
        onEnrollClick = { course ->
            // Gratis: inscripción directa. De pago: al carrito (el backend rechaza el atajo).
            val id = course.id.toLongOrNull() ?: return@PublicCoursesContent
            if (course.isFree) {
                addToCartViewModel.enrollFreeCourse(id)
            } else {
                addToCartViewModel.addCourse(id)
            }
        },
        onNavigateToMyCourses = onNavigateToMyCourses,
        onNavigateToCart = onNavigateToCart,
        onRefresh = viewModel::refresh,
        onLoadNextPage = viewModel::loadNextPage,
        onRetry = viewModel::retry
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicCoursesContent(
    uiState: UiState<List<CourseUi>>,
    isRefreshing: Boolean = false,
    isLoadingMore: Boolean = false,
    loadMoreError: Boolean = false,
    searchQuery: String = "",
    selectedLevel: CourseLevel? = null,
    isAdding: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSearchQueryChange: (String) -> Unit = {},
    onLevelSelected: (CourseLevel) -> Unit = {},
    onCourseClick: (String) -> Unit = {},
    onEnrollClick: (CourseUi) -> Unit = {},
    onNavigateToMyCourses: () -> Unit = {},
    onNavigateToCart: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadNextPage: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.public_courses_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = onNavigateToCart) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = stringResource(R.string.cart_open)
                        )
                    }
                    IconButton(onClick = onNavigateToMyCourses) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = stringResource(R.string.my_courses_title)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            CourseSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            CourseLevelFilters(
                selectedLevel = selectedLevel,
                onLevelSelected = onLevelSelected,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when (uiState) {
                    is UiState.Loading -> LoadingView()
                    is UiState.Error -> ErrorView(error = uiState.error, onRetry = onRetry)
                    is UiState.Success -> {
                        if (uiState.data.isEmpty()) {
                            val message = if (searchQuery.isNotBlank() || selectedLevel != null) {
                                stringResource(R.string.public_courses_empty_filtered)
                            } else {
                                stringResource(R.string.courses_empty)
                            }
                            EmptyView(message = message)
                        } else {
                            val listState = rememberLazyListState()
                            val shouldLoadMore by remember {
                                derivedStateOf {
                                    val total = listState.layoutInfo.totalItemsCount
                                    val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                    total > 0 && last >= total - 2
                                }
                            }
                            LaunchedEffect(shouldLoadMore, uiState.data.size) {
                                if (shouldLoadMore && !loadMoreError) onLoadNextPage()
                            }

                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items = uiState.data, key = { it.id }) { course ->
                                    PublicCourseCard(
                                        course = course,
                                        isAdding = isAdding,
                                        onOpen = { onCourseClick(course.id) },
                                        onEnrollClick = { onEnrollClick(course) }
                                    )
                                }

                                if (isLoadingMore) {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                        }
                                    }
                                } else if (loadMoreError) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(R.string.public_courses_load_more_error),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            TextButton(onClick = onLoadNextPage) {
                                                Text(stringResource(R.string.retry))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.public_courses_search_placeholder)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.public_courses_search_clear)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {}),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            unfocusedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            focusedIndicatorColor = MaterialTheme.colorScheme.primary,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun CourseLevelFilters(
    selectedLevel: CourseLevel?,
    onLevelSelected: (CourseLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CourseLevel.entries.forEach { level ->
            val selected = selectedLevel == level
            Surface(
                onClick = { onLevelSelected(level) },
                shape = RoundedCornerShape(24.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(level.labelRes()),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

internal fun CourseLevel.labelRes(): Int = when (this) {
    CourseLevel.BEGINNER -> R.string.course_level_beginner
    CourseLevel.INTERMEDIATE -> R.string.course_level_intermediate
    CourseLevel.ADVANCED -> R.string.course_level_advanced
}

@Composable
private fun PublicCourseCard(
    course: CourseUi,
    isAdding: Boolean,
    onOpen: () -> Unit,
    onEnrollClick: () -> Unit
) {
    ElevatedCard(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (course.thumbnailUrl != null) {
                    AsyncImage(
                        model = course.thumbnailUrl,
                        contentDescription = course.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = course.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.public_courses_card_meta,
                        course.instructorName,
                        course.lessonCount
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (course.priceLabel.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = course.priceLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onEnrollClick,
                    enabled = !isAdding,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            if (course.isFree) R.string.course_enroll_free
                            else R.string.public_courses_enroll
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
