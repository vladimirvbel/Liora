package com.losindomables.liora.ui.seller.ui.course

import android.net.fakeTestUri
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.ui.seller.FakeSellerRepository
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.LessonField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LessonFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeSellerRepository
    private lateinit var viewModel: LessonFormViewModel

    private val validVideo = MediaFileInfo("clase.mp4", "video/mp4", 40L * 1024 * 1024, durationSeconds = 600)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeSellerRepository()
        repo.inspectResult = Result.success(validVideo)
        viewModel = LessonFormViewModel(courseId = 9L, repository = repo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `onSubmit with empty fields publishes required errors`() = runTest(dispatcher) {
        viewModel.onSubmit()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(FieldError.REQUIRED, state.errors[LessonField.TITLE])
        assertEquals(FieldError.REQUIRED, state.errors[LessonField.VIDEO])
        assertNull(state.errors[LessonField.ORDER])
        assertEquals(0, repo.uploadCalls)
    }

    @Test
    fun `order must be at least one`() = runTest(dispatcher) {
        viewModel.onTitleChange("Introducción")
        viewModel.onOrderChange("0")
        viewModel.onVideoPicked(fakeTestUri())
        advanceUntilIdle()

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(FieldError.MUST_BE_POSITIVE, viewModel.state.value.errors[LessonField.ORDER])
    }

    @Test
    fun `video over 100 MB is rejected on pick`() = runTest(dispatcher) {
        repo.inspectResult = Result.success(validVideo.copy(sizeBytes = 101L * 1024 * 1024))

        viewModel.onVideoPicked(fakeTestUri())
        advanceUntilIdle()

        assertEquals(FieldError.FILE_TOO_LARGE, viewModel.state.value.errors[LessonField.VIDEO])
        assertNull(viewModel.state.value.videoUri)
    }

    @Test
    fun `video that is not mp4 is rejected on pick`() = runTest(dispatcher) {
        repo.inspectResult = Result.success(validVideo.copy(mimeType = "video/quicktime"))

        viewModel.onVideoPicked(fakeTestUri())
        advanceUntilIdle()

        assertEquals(FieldError.UNSUPPORTED_FORMAT, viewModel.state.value.errors[LessonField.VIDEO])
    }

    @Test
    fun `video with unreadable duration is rejected`() = runTest(dispatcher) {
        repo.inspectResult = Result.success(validVideo.copy(durationSeconds = null))

        viewModel.onVideoPicked(fakeTestUri())
        advanceUntilIdle()

        assertEquals(FieldError.FILE_UNREADABLE, viewModel.state.value.errors[LessonField.VIDEO])
    }

    @Test
    fun `successful submit uploads video and creates the lesson for the course with its duration`() = runTest(dispatcher) {
        viewModel.onTitleChange("Introducción")
        viewModel.onVideoPicked(fakeTestUri())
        advanceUntilIdle()

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(MediaFolder.LESSONS, repo.lastFolder)
        assertEquals(9L, repo.lastCourseId)
        assertEquals(600, repo.lastLesson?.durationSeconds)
        assertNull(repo.lastLesson?.orderIndex)
        assertTrue(viewModel.state.value.isSaved)
        assertEquals("", viewModel.state.value.title)
    }

    @Test
    fun `order conflict 409 is shown on the order field`() = runTest(dispatcher) {
        viewModel.onTitleChange("Introducción")
        viewModel.onOrderChange("2")
        viewModel.onVideoPicked(fakeTestUri())
        advanceUntilIdle()
        repo.createResult = Result.failure(AppError.Conflict("LESSON_ORDER_CONFLICT", "Ya existe una lección con ese orden"))

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals("Ya existe una lección con ese orden", viewModel.state.value.serverErrors[LessonField.ORDER])
        assertEquals(2, repo.lastLesson?.orderIndex)
    }
}
