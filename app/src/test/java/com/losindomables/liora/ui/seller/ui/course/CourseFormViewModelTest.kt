package com.losindomables.liora.ui.seller.ui.course

import android.net.fakeTestUri
import com.losindomables.liora.ui.seller.domain.model.CourseField
import com.losindomables.liora.ui.seller.domain.model.FieldError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseFormViewModelTest {

    @Test
    fun `onSubmit with empty fields publishes errors`() {
        val viewModel = CourseFormViewModel()

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertFalse(state.isReady)
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.TITLE])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.DESCRIPTION])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.PRICE])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.COVER_IMAGE])
    }

    @Test
    fun `editing fields clears corresponding error`() {
        val viewModel = CourseFormViewModel()
        viewModel.onSubmit()

        viewModel.onTitleChange("Costura básica")

        val state = viewModel.state.value
        assertNull(state.errors[CourseField.TITLE])
        assertEquals(FieldError.REQUIRED, state.errors[CourseField.DESCRIPTION])
    }

    @Test
    fun `onSubmit with valid fields marks ready`() {
        val viewModel = CourseFormViewModel()
        val mockUri = fakeTestUri()

        viewModel.onTitleChange("Costura básica")
        viewModel.onDescriptionChange("Aprende desde cero")
        viewModel.onPriceChange("499.00")
        viewModel.onCoverImagePicked(mockUri)

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertTrue(state.isReady)
        assertTrue(state.errors.isEmpty())

        viewModel.onReadyHandled()
        assertFalse(viewModel.state.value.isReady)
    }
}
