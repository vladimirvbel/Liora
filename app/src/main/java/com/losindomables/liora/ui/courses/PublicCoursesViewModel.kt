package com.losindomables.liora.ui.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Catálogo público de cursos publicados (C-01). A diferencia de [CoursesViewModel] (mis cursos),
 * no requiere inscripción y pagina con `getPublishedCourses`.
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

    private var currentPage = 0
    private val pageSize = 10
    var isLastPage = false
        private set

    private var fetchJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    fun refresh() {
        _isRefreshing.value = true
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
            courseRepository.getPublishedCourses(page = 0, size = pageSize)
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
            courseRepository.getPublishedCourses(page = nextPage, size = pageSize)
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
}
