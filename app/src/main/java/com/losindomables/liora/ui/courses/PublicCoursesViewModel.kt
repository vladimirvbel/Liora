package com.losindomables.liora.ui.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.domain.CourseLevel
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Catálogo público de cursos publicados (C-01). A diferencia de [CoursesViewModel] (mis cursos),
 * no requiere inscripción y pagina con `getPublishedCourses`.
 *
 * La búsqueda y el filtro por nivel se resuelven en el backend (parámetros `search` y `level`),
 * así que los resultados respetan la paginación en lugar de filtrar solo la página cargada.
 */
class PublicCoursesViewModel(
    private val courseRepository: CourseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<CourseUi>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<CourseUi>>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _loadMoreError = MutableStateFlow(false)
    val loadMoreError: StateFlow<Boolean> = _loadMoreError.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedLevel = MutableStateFlow<CourseLevel?>(null)
    val selectedLevel: StateFlow<CourseLevel?> = _selectedLevel.asStateFlow()

    private var currentPage = 0
    private val pageSize = 10
    var isLastPage = false
        private set

    private var fetchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var searchJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    fun refresh() {
        _isRefreshing.value = true
        load()
    }

    /** La búsqueda se envía al backend tras una pausa, para no pedir en cada tecla. */
    fun onSearchQueryChange(query: String) {
        if (_searchQuery.value == query) return
        _searchQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            load()
        }
    }

    /** Volver a tocar el nivel activo lo deselecciona y vuelve a mostrar todo el catálogo. */
    fun onLevelSelected(level: CourseLevel) {
        searchJob?.cancel()
        _selectedLevel.value = if (_selectedLevel.value == level) null else level
        load()
    }

    private fun load() {
        loadMoreJob?.cancel()
        fetchJob?.cancel()
        _isLoadingMore.value = false
        _loadMoreError.value = false
        currentPage = 0
        isLastPage = false

        if (!_isRefreshing.value) _uiState.value = UiState.Loading

        fetchJob = viewModelScope.launch {
            courseRepository.getPublishedCourses(
                page = 0,
                size = pageSize,
                search = _searchQuery.value.trim().takeIf { it.isNotEmpty() },
                level = _selectedLevel.value
            )
                .onSuccess { paged ->
                    _isRefreshing.value = false
                    isLastPage = paged.last
                    _uiState.value = UiState.Success(paged.items.map { it.toUi() })
                }
                .onFailure { exception ->
                    _isRefreshing.value = false
                    _uiState.value = UiState.Error(exception.toCourseAppError())
                }
        }
    }

    fun loadNextPage() {
        if (_isLoadingMore.value || isLastPage || _uiState.value !is UiState.Success) return

        _loadMoreError.value = false
        _isLoadingMore.value = true
        val nextPage = currentPage + 1

        loadMoreJob = viewModelScope.launch {
            courseRepository.getPublishedCourses(
                page = nextPage,
                size = pageSize,
                search = _searchQuery.value.trim().takeIf { it.isNotEmpty() },
                level = _selectedLevel.value
            )
                .onSuccess { paged ->
                    _isLoadingMore.value = false
                    currentPage = nextPage
                    isLastPage = paged.last
                    val current = (_uiState.value as? UiState.Success)?.data.orEmpty()
                    _uiState.value = UiState.Success(current + paged.items.map { it.toUi() })
                }
                .onFailure {
                    _isLoadingMore.value = false
                    _loadMoreError.value = true
                }
        }
    }

    class Factory(
        private val courseRepository: CourseRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PublicCoursesViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return PublicCoursesViewModel(courseRepository) as T
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 350L
    }
}
