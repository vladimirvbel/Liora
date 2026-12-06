package com.losindomables.liora.ui.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel para la lista de cursos publicados.
 */
class CoursesViewModel(
    private val courseRepository: CourseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<CourseUi>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<CourseUi>>> = _uiState.asStateFlow()

    private val _selectedFilter = MutableStateFlow(CourseFilter.IN_PROGRESS)
    val selectedFilter: StateFlow<CourseFilter> = _selectedFilter.asStateFlow()

    init {
        loadCourses()
    }

    fun onFilterSelected(filter: CourseFilter) {
        _selectedFilter.value = filter
    }

    fun retry() {
        loadCourses()
    }

    private fun loadCourses() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            courseRepository.getCourses()
                .onSuccess { courses ->
                    _uiState.value = UiState.Success(courses.map { it.toUi() })
                }
                .onFailure { exception ->
                    _uiState.value = UiState.Error(exception.toCourseAppError())
                }
        }
    }

    class Factory(
        private val courseRepository: CourseRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CoursesViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CoursesViewModel(courseRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
