package com.losindomables.liora.ui.seller.ui.product

import android.net.fakeTestUri
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.ProductField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductFormViewModelTest {

    @Test
    fun `onSubmit with empty fields publishes errors`() {
        val viewModel = ProductFormViewModel()

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertFalse(state.isReady)
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.NAME])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.DESCRIPTION])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.PRICE])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.STOCK])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.IMAGE])
    }

    @Test
    fun `editing a field clears only its error`() {
        val viewModel = ProductFormViewModel()
        viewModel.onSubmit()

        viewModel.onNameChange("Vestido")

        val state = viewModel.state.value
        assertNull(state.errors[ProductField.NAME])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.DESCRIPTION])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.PRICE])
    }

    @Test
    fun `onSizeToggle adds and removes sizes`() {
        val viewModel = ProductFormViewModel()

        viewModel.onSizeToggle("S")
        viewModel.onSizeToggle("M")
        assertEquals(setOf("S", "M"), viewModel.state.value.sizes)

        viewModel.onSizeToggle("S")
        assertEquals(setOf("M"), viewModel.state.value.sizes)
    }

    @Test
    fun `onSubmit with valid fields and image marks ready`() {
        val viewModel = ProductFormViewModel()
        val mockUri = fakeTestUri()

        viewModel.onNameChange("Vestido")
        viewModel.onDescriptionChange("Un vestido bonito")
        viewModel.onPriceChange("850.00")
        viewModel.onStockChange("10")
        viewModel.onImagePicked(mockUri)

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertTrue(state.isReady)
        assertTrue(state.errors.isEmpty())

        viewModel.onReadyHandled()
        assertFalse(viewModel.state.value.isReady)
    }
}
