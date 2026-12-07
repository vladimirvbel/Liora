package com.losindomables.liora.ui.courses

import androidx.lifecycle.SavedStateHandle
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.Lesson
import com.losindomables.liora.domain.model.AppError
import com.losindomables.liora.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LessonPlayerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    // IDs deliberadamente inversos al campo `order` para validar ordenamiento por `order` y no por `id`
    private val unorderedLessons = listOf(
        Lesson("lesson-a", "c1", "Tercera por orden", "", "https://example.com/3.mp4", order = 3),
        Lesson("lesson-b", "c1", "Primera por orden", "", "https://example.com/1.mp4", order = 1),
        Lesson("lesson-c", "c1", "Segunda por orden", "", "https://example.com/2.mp4", order = 2)
    )

    private val sampleCourse = Course(
        id = "c1",
        title = "Patronaje Avanzado",
        description = "Curso completo",
        thumbnailUrl = null,
        instructorName = "Liora",
        lessons = unorderedLessons
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadCourse sorts lessons by order not by id and selects first lesson`() = runTest(testDispatcher) {
        val fakeRepo = FakeCourseDetailTestRepository(Result.success(sampleCourse))
        val savedStateHandle = SavedStateHandle(mapOf(LessonPlayerViewModel.COURSE_ID_KEY to "c1"))

        val viewModel = LessonPlayerViewModel(fakeRepo, savedStateHandle)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        val content = (state as UiState.Success).data
        assertEquals(listOf("lesson-b", "lesson-c", "lesson-a"), content.lessons.map { it.id })
        assertEquals(listOf(1, 2, 3), content.lessons.map { it.order })
        assertEquals("lesson-b", content.selectedLessonId)
        assertEquals("https://example.com/1.mp4", content.selectedLesson?.videoUrl)
    }

    @Test
    fun `onLessonSelected updates active lesson and resets position without reloading repository`() = runTest(testDispatcher) {
        val fakeRepo = FakeCourseDetailTestRepository(Result.success(sampleCourse))
        val savedStateHandle = SavedStateHandle(
            mapOf(
                LessonPlayerViewModel.COURSE_ID_KEY to "c1",
                LessonPlayerViewModel.POSITION_MS_KEY to 15_000L
            )
        )

        val viewModel = LessonPlayerViewModel(fakeRepo, savedStateHandle)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onLessonSelected("lesson-a")

        val content = (viewModel.uiState.value as UiState.Success).data
        assertEquals("lesson-a", content.selectedLessonId)
        assertEquals("https://example.com/3.mp4", content.selectedLesson?.videoUrl)
        assertEquals(0L, viewModel.getSavedPositionMs())
        assertEquals("lesson-a", savedStateHandle.get<String>(LessonPlayerViewModel.SELECTED_LESSON_ID_KEY))
        assertEquals(1, fakeRepo.getCourseCallCount)
    }

    @Test
    fun `loadCourse restores selected lesson and playback position from SavedStateHandle`() = runTest(testDispatcher) {
        val fakeRepo = FakeCourseDetailTestRepository(Result.success(sampleCourse))
        val savedStateHandle = SavedStateHandle(
            mapOf(
                LessonPlayerViewModel.COURSE_ID_KEY to "c1",
                LessonPlayerViewModel.SELECTED_LESSON_ID_KEY to "lesson-c",
                LessonPlayerViewModel.POSITION_MS_KEY to 42_000L
            )
        )

        val viewModel = LessonPlayerViewModel(fakeRepo, savedStateHandle)
        testDispatcher.scheduler.advanceUntilIdle()

        val content = (viewModel.uiState.value as UiState.Success).data
        assertEquals("lesson-c", content.selectedLessonId)
        assertEquals(42_000L, content.initialPositionMs)
        assertEquals(42_000L, viewModel.getSavedPositionMs())
    }

    @Test
    fun `loadCourse emits UiState Error when repository fails and retry recovers`() = runTest(testDispatcher) {
        val fakeRepo = FakeCourseDetailTestRepository(
            Result.failure(Exception("Curso no encontrado"))
        )
        val savedStateHandle = SavedStateHandle(mapOf(LessonPlayerViewModel.COURSE_ID_KEY to "c1"))

        val viewModel = LessonPlayerViewModel(fakeRepo, savedStateHandle)
        testDispatcher.scheduler.advanceUntilIdle()

        val errorState = viewModel.uiState.value
        assertTrue(errorState is UiState.Error)
        assertEquals(AppError.NotFound, (errorState as UiState.Error).error)

        fakeRepo.courseResult = Result.success(sampleCourse)
        viewModel.retry()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value is UiState.Success)
        assertEquals(2, fakeRepo.getCourseCallCount)
    }

    private class FakeCourseDetailTestRepository(
        var courseResult: Result<Course>
    ) : CourseRepository {
        var getCourseCallCount = 0

        override suspend fun getCourses(): Result<List<Course>> {
            return Result.failure(UnsupportedOperationException("Not used in LessonPlayerViewModelTest"))
        }

        override suspend fun getPublishedCourses(
            page: Int,
            size: Int,
            search: String?,
            level: com.losindomables.liora.courses.domain.CourseLevel?
        ): Result<com.losindomables.liora.catalog.domain.PagedResult<Course>> =
            Result.failure(UnsupportedOperationException("Not used"))

        override suspend fun getCourse(courseId: String): Result<Course> {
            getCourseCallCount++
            return courseResult
        }
    }
}
