package com.losindomables.liora.ui.seller.ui.course

import android.net.fakeTestUri
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.LessonField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonFormViewModelTest {

    @Test
    fun `onSubmit with empty fields publishes required errors`() {
        val viewModel = LessonFormViewModel()

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertFalse(state.isReady)
        assertEquals(FieldError.REQUIRED, state.errors[LessonField.TITLE])
        assertEquals(FieldError.REQUIRED, state.errors[LessonField.VIDEO])
        assertNull(state.errors[LessonField.ORDER])
    }

    @Test
    fun `onSubmit with invalid optional order publishes order error`() {
        val viewModel = LessonFormViewModel()
        val mockUri = fakeTestUri()

        viewModel.onTitleChange("Introducción")
        viewModel.onOrderChange("-1")
        viewModel.onVideoPicked(mockUri)

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertFalse(state.isReady)
        assertEquals(FieldError.NEGATIVE_VALUE, state.errors[LessonField.ORDER])
    }

    @Test
    fun `onSubmit with valid data and blank optional order marks ready`() {
        val viewModel = LessonFormViewModel()
        val mockUri = fakeTestUri()

        viewModel.onTitleChange("Introducción")
        viewModel.onVideoPicked(mockUri)

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertTrue(state.isReady)
        assertTrue(state.errors.isEmpty())

        viewModel.onReadyHandled()
        assertFalse(viewModel.state.value.isReady)
    }
}
