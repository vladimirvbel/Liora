package com.losindomables.liora.ui.seller.ui.product

import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.ProductField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun `onSubmit with valid text fields but no image still publishes image error`() {
        val viewModel = ProductFormViewModel()

        viewModel.onNameChange("Vestido")
        viewModel.onDescriptionChange("Un vestido bonito")
        viewModel.onPriceChange("850.00")
        viewModel.onStockChange("10")

        viewModel.onSubmit()

        val state = viewModel.state.value
        assertFalse(state.isReady)
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.IMAGE])
        assertNull(state.errors[ProductField.NAME])
        assertNull(state.errors[ProductField.PRICE])
    }
}
