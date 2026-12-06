package com.losindomables.liora.ui.courses

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel del reproductor de lecciones de un curso.
 * Mantiene el orden por [LessonUi.order] y persiste la lección activa y posición en [SavedStateHandle].
 */
class LessonPlayerViewModel(
    private val courseRepository: CourseRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val courseId: String = checkNotNull(savedStateHandle.get<String>(COURSE_ID_KEY)) {
        "courseId is required"
    }

    private val _uiState = MutableStateFlow<UiState<LessonPlayerContentUi>>(UiState.Loading)
    val uiState: StateFlow<UiState<LessonPlayerContentUi>> = _uiState.asStateFlow()

    init {
        loadCourse()
    }

    fun retry() {
        loadCourse()
    }

    fun onLessonSelected(lessonId: String) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        if (current.selectedLessonId == lessonId) return
        if (current.lessons.none { it.id == lessonId }) return

        savedStateHandle[SELECTED_LESSON_ID_KEY] = lessonId
        savedStateHandle[POSITION_MS_KEY] = 0L
        _uiState.value = UiState.Success(
            current.copy(
                selectedLessonId = lessonId,
                initialPositionMs = 0L
            )
        )
    }

    fun savePlaybackPosition(positionMs: Long) {
        savedStateHandle[POSITION_MS_KEY] = positionMs.coerceAtLeast(0L)
    }

    fun getSavedPositionMs(): Long = savedStateHandle.get<Long>(POSITION_MS_KEY) ?: 0L

    fun onSendForumQuestion(questionText: String) {
        val trimmed = questionText.trim()
        if (trimmed.isEmpty()) return
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        val newQuestion = CourseQuestionUi(
            id = "q-${current.totalForumQuestionsCount + 1}",
            authorHandle = "@tu",
            timeAgo = "ahora",
            question = trimmed,
            tutorRepliesCount = 0
        )
        _uiState.value = UiState.Success(
            current.copy(
                forumQuestions = listOf(newQuestion) + current.forumQuestions,
                totalForumQuestionsCount = current.totalForumQuestionsCount + 1
            )
        )
    }

    private fun loadCourse() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            courseRepository.getCourse(courseId)
                .onSuccess { course ->
                    val orderedLessons = course.lessons
                        .sortedBy { it.order }
                        .map { it.toUi() }

                    val persistedLessonId = savedStateHandle.get<String>(SELECTED_LESSON_ID_KEY)
                    val activeLessonId = persistedLessonId
                        ?.takeIf { id -> orderedLessons.any { it.id == id } }
                        ?: orderedLessons.firstOrNull()?.id

                    savedStateHandle[SELECTED_LESSON_ID_KEY] = activeLessonId

                    _uiState.value = UiState.Success(
                        LessonPlayerContentUi(
                            courseTitle = course.title,
                            lessons = orderedLessons,
                            selectedLessonId = activeLessonId,
                            initialPositionMs = getSavedPositionMs()
                        )
                    )
                }
                .onFailure { exception ->
                    _uiState.value = UiState.Error(exception.toCourseAppError())
                }
        }
    }

    class Factory(
        private val courseRepository: CourseRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            if (modelClass.isAssignableFrom(LessonPlayerViewModel::class.java)) {
                val savedStateHandle = extras.createSavedStateHandle()
                @Suppress("UNCHECKED_CAST")
                return LessonPlayerViewModel(courseRepository, savedStateHandle) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        const val COURSE_ID_KEY = "courseId"
        const val SELECTED_LESSON_ID_KEY = "selectedLessonId"
        const val POSITION_MS_KEY = "playbackPositionMs"
    }
}
