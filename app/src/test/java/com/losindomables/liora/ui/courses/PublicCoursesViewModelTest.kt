package com.losindomables.liora.ui.courses

import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.CourseLevel
import com.losindomables.liora.domain.error.AppError as DomainAppError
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PublicCoursesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun course(id: String) = Course(
        id = id,
        title = "Curso $id",
        description = "Desc",
        thumbnailUrl = null,
        instructorName = "Ana",
        lessons = emptyList(),
        lessonCount = 4
    )

    private fun page(items: List<Course>, page: Int = 0, last: Boolean = true) =
        PagedResult(items, page, 10, items.size.toLong(), 1, last)

    @Test
    fun `init loads the public catalog`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(page(listOf(course("1"), course("2"))))

        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertEquals(2, (state as UiState.Success).data.size)
        assertEquals("Curso 1", state.data[0].title)
        assertEquals(4, state.data[0].lessonCount)
        // Usa el catálogo público, no "mis cursos".
        assertEquals(0, repo.myCoursesCalls)
        assertEquals(1, repo.publicCalls)
    }

    @Test
    fun `empty catalog emits an empty success`() = runTest(dispatcher) {
        val viewModel = PublicCoursesViewModel(FakePublicCoursesRepository(page(emptyList())))
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertTrue((state as UiState.Success).data.isEmpty())
    }

    @Test
    fun `a 403 is surfaced as an error state`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(result = Result.failure(DomainAppError.Forbidden))

        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Error)
        assertEquals(AppError.Forbidden, (state as UiState.Error).error)
    }

    @Test
    fun `selecting a level reloads from page 0 with that level and toggles off`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(page(listOf(course("1"))))
        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.onLevelSelected(CourseLevel.INTERMEDIATE)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(CourseLevel.INTERMEDIATE, viewModel.selectedLevel.value)
        assertEquals(CourseLevel.INTERMEDIATE, repo.requestedLevels.last())

        // Tocar el mismo nivel lo desactiva.
        viewModel.onLevelSelected(CourseLevel.INTERMEDIATE)
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.selectedLevel.value)
        assertNull(repo.requestedLevels.last())
        assertEquals(listOf(0, 0, 0), repo.requestedPages)
    }

    @Test
    fun `search is debounced and sent trimmed to the backend`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(page(listOf(course("1"))))
        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.onSearchQueryChange("pat")
        viewModel.onSearchQueryChange("patron ")
        dispatcher.scheduler.advanceUntilIdle()

        // Solo una petición extra pese a dos cambios seguidos.
        assertEquals(2, repo.publicCalls)
        assertEquals("patron", repo.requestedSearches.last())
    }

    @Test
    fun `blank search is sent as null`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(page(listOf(course("1"))))
        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.onSearchQueryChange("   ")
        dispatcher.scheduler.advanceUntilIdle()

        assertNull(repo.requestedSearches.last())
    }

    @Test
    fun `loadNextPage appends the following page and stops at the last one`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(page(listOf(course("1")), last = false))
        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        repo.result = Result.success(page(listOf(course("2")), page = 1, last = true))
        viewModel.loadNextPage()
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as UiState.Success
        assertEquals(listOf("1", "2"), state.data.map { it.id })
        assertTrue(viewModel.isLastPage)

        // En la última página ya no pide más.
        viewModel.loadNextPage()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, repo.publicCalls)
    }

    @Test
    fun `a failed next page keeps the loaded items and flags the error`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(page(listOf(course("1")), last = false))
        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        repo.result = Result.failure(DomainAppError.Network())
        viewModel.loadNextPage()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value is UiState.Success)
        assertEquals(1, (viewModel.uiState.value as UiState.Success).data.size)
        assertTrue(viewModel.loadMoreError.value)
        assertFalse(viewModel.isLoadingMore.value)
    }

    @Test
    fun `refresh restarts from the first page`() = runTest(dispatcher) {
        val repo = FakePublicCoursesRepository(page(listOf(course("1")), last = false))
        val viewModel = PublicCoursesViewModel(repo)
        dispatcher.scheduler.advanceUntilIdle()

        repo.result = Result.success(page(listOf(course("9"))))
        viewModel.refresh()
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as UiState.Success
        assertEquals(listOf("9"), state.data.map { it.id })
        assertFalse(viewModel.isRefreshing.value)
        assertEquals(listOf(0, 0), repo.requestedPages)
    }

    private class FakePublicCoursesRepository(
        var result: Result<PagedResult<Course>>
    ) : CourseRepository {
        constructor(page: PagedResult<Course>) : this(Result.success(page))

        var publicCalls = 0
        var myCoursesCalls = 0
        val requestedPages = mutableListOf<Int>()
        val requestedSearches = mutableListOf<String?>()
        val requestedLevels = mutableListOf<CourseLevel?>()

        override suspend fun getPublishedCourses(
            page: Int,
            size: Int,
            search: String?,
            level: CourseLevel?
        ): Result<PagedResult<Course>> {
            publicCalls++
            requestedPages += page
            requestedSearches += search
            requestedLevels += level
            return result
        }

        override suspend fun getCourses(): Result<List<Course>> {
            myCoursesCalls++
            return Result.failure(UnsupportedOperationException("Not used"))
        }

        override suspend fun getCourse(courseId: String): Result<Course> =
            Result.failure(UnsupportedOperationException("Not used"))
    }
}
