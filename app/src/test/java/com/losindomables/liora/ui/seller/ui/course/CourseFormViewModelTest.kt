package com.losindomables.liora.ui.seller.ui.course

import android.net.fakeTestUri
import com.losindomables.liora.data.remote.error.FieldErrorDto
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.ui.seller.FakeSellerRepository
import com.losindomables.liora.ui.seller.domain.model.CourseField
import com.losindomables.liora.ui.seller.domain.model.FieldError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CourseFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeSellerRepository
    private lateinit var viewModel: CourseFormViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeSellerRepository()
        viewModel = CourseFormViewModel(repo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun fillValidForm() {
        viewModel.onTitleChange("Costura básica")
        viewModel.onDescriptionChange("Aprende desde cero")
        viewModel.onPriceChange("499.00")
        viewModel.onCoverImagePicked(fakeTestUri())
    }

    @Test
    fun `onSubmit with empty fields publishes errors`() = runTest(dispatcher) {
        viewModel.onSubmit()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.TITLE])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.DESCRIPTION])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.PRICE])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.COVER_IMAGE])
        assertEquals(0, repo.uploadCalls)
    }

    @Test
    fun `editing fields clears corresponding error`() = runTest(dispatcher) {
        viewModel.onSubmit()

        viewModel.onTitleChange("Costura básica")

        val state = viewModel.state.value
        assertNull(state.errors[CourseField.TITLE])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.DESCRIPTION])
    }

    @Test
    fun `successful submit uploads cover, creates a published course and exposes its id`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(MediaFolder.COURSES, repo.lastFolder)
        val course = repo.lastCourse!!
        assertEquals("SEWING_BASICS", course.category)
        assertEquals("BEGINNER", course.level)
        assertEquals("MXN", course.currency)
        assertEquals(true, course.published)
        assertEquals(42L, viewModel.state.value.createdCourseId)

        viewModel.onCourseCreatedHandled()
        assertNull(viewModel.state.value.createdCourseId)
    }

    @Test
    fun `oversized cover is rejected before uploading`() = runTest(dispatcher) {
        repo.inspectResult = Result.success(MediaFileInfo("big.png", "image/png", 9L * 1024 * 1024))

        viewModel.onCoverImagePicked(fakeTestUri())
        advanceUntilIdle()

        assertEquals(FieldError.FILE_TOO_LARGE, viewModel.state.value.errors[CourseField.COVER_IMAGE])
        assertNull(viewModel.state.value.coverImageUri)
    }

    @Test
    fun `backend 400 maps coverPublicId to the cover field`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        repo.createResult = Result.failure(
            AppError.Validation(listOf(FieldErrorDto("coverPublicId", "El publicId no es válido")))
        )

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals("El publicId no es válido", viewModel.state.value.serverErrors[CourseField.COVER_IMAGE])
        assertFalse(viewModel.state.value.isSubmitting)
    }
}
