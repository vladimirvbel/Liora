package com.losindomables.liora.ui.courses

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
class CoursesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init loads courses successfully into UiState Success`() = runTest(testDispatcher) {
        val fakeRepo = FakeCoursesTestRepository(
            coursesResult = Result.success(
                listOf(
                    Course(
                        id = "c1",
                        title = "Patronaje",
                        description = "Bases",
                        thumbnailUrl = "https://example.com/1.jpg",
                        instructorName = "Liora",
                        lessons = listOf(
                            Lesson("l1", "c1", "Intro", "", "https://example.com/v.mp4", 1)
                        ),
                        progressPercent = 65
                    ),
                    Course(
                        id = "c2",
                        title = "Costura",
                        description = "Máquina",
                        thumbnailUrl = null,
                        instructorName = "Sofía",
                        lessons = emptyList()
                    )
                )
            )
        )

        val viewModel = CoursesViewModel(fakeRepo)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        val courses = (state as UiState.Success).data
        assertEquals(2, courses.size)
        assertEquals("c1", courses[0].id)
        assertEquals("Patronaje", courses[0].title)
        assertEquals(1, courses[0].lessonCount)
        assertEquals(65, courses[0].progressPercent)
        assertEquals(1, fakeRepo.getCoursesCallCount)
    }

    @Test
    fun `onFilterSelected updates selected filter between in progress and completed`() = runTest(testDispatcher) {
        val fakeRepo = FakeCoursesTestRepository(coursesResult = Result.success(emptyList()))
        val viewModel = CoursesViewModel(fakeRepo)

        assertEquals(CourseFilter.IN_PROGRESS, viewModel.selectedFilter.value)
        viewModel.onFilterSelected(CourseFilter.COMPLETED)
        assertEquals(CourseFilter.COMPLETED, viewModel.selectedFilter.value)
    }

    @Test
    fun `init emits UiState Error when repository fails`() = runTest(testDispatcher) {
        val fakeRepo = FakeCoursesTestRepository(
            coursesResult = Result.failure(Exception("Sin conexión"))
        )

        val viewModel = CoursesViewModel(fakeRepo)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Error)
        assertTrue((state as UiState.Error).error is AppError.NetworkError)
    }

    @Test
    fun `retry reloads courses and recovers from previous error`() = runTest(testDispatcher) {
        val fakeRepo = FakeCoursesTestRepository(
            coursesResult = Result.failure(Exception("Sin conexión"))
        )

        val viewModel = CoursesViewModel(fakeRepo)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value is UiState.Error)

        fakeRepo.coursesResult = Result.success(
            listOf(
                Course("c1", "Patronaje", "Bases", null, "Liora", lessons = emptyList())
            )
        )
        viewModel.retry()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertEquals(1, (state as UiState.Success).data.size)
        assertEquals(2, fakeRepo.getCoursesCallCount)
    }

    @Test
    fun `init emits empty list when repository returns no courses`() = runTest(testDispatcher) {
        val fakeRepo = FakeCoursesTestRepository(coursesResult = Result.success(emptyList()))

        val viewModel = CoursesViewModel(fakeRepo)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertTrue((state as UiState.Success).data.isEmpty())
    }

    private class FakeCoursesTestRepository(
        var coursesResult: Result<List<Course>>
    ) : CourseRepository {
        var getCoursesCallCount = 0

        override suspend fun getCourses(): Result<List<Course>> {
            getCoursesCallCount++
            return coursesResult
        }

        override suspend fun getPublishedCourses(
            page: Int,
            size: Int,
            search: String?,
            level: com.losindomables.liora.courses.domain.CourseLevel?
        ): Result<com.losindomables.liora.catalog.domain.PagedResult<Course>> =
            Result.failure(UnsupportedOperationException("Not used"))

        override suspend fun getCourse(courseId: String): Result<Course> {
            return Result.failure(UnsupportedOperationException("Not used in CoursesViewModelTest"))
        }
    }
}
