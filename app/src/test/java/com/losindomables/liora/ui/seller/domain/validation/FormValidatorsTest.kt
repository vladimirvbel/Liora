package com.losindomables.liora.ui.seller.domain.validation

import com.losindomables.liora.ui.seller.domain.model.FieldError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormValidatorsTest {

    @Test
    fun `validatePrice returns REQUIRED for empty string`() {
        assertEquals(FieldError.REQUIRED, FormValidators.validatePrice(""))
        assertEquals(FieldError.REQUIRED, FormValidators.validatePrice("   "))
    }

    @Test
    fun `validatePrice returns INVALID_FORMAT for non-numeric`() {
        assertEquals(FieldError.INVALID_FORMAT, FormValidators.validatePrice("abc"))
    }

    @Test
    fun `validatePrice returns MUST_BE_POSITIVE for zero or negative`() {
        assertEquals(FieldError.MUST_BE_POSITIVE, FormValidators.validatePrice("0"))
        assertEquals(FieldError.MUST_BE_POSITIVE, FormValidators.validatePrice("-5"))
    }

    @Test
    fun `validatePrice returns null for valid positive numbers`() {
        assertNull(FormValidators.validatePrice("10.99"))
        assertNull(FormValidators.validatePrice("10.999")) // Formato numérico válido en BD, límite de decimales a futuro si se necesita
    }

    @Test
    fun `validateStock returns REQUIRED for empty string`() {
        assertEquals(FieldError.REQUIRED, FormValidators.validateStock(""))
    }

    @Test
    fun `validateStock returns INVALID_FORMAT for decimals or letters`() {
        assertEquals(FieldError.INVALID_FORMAT, FormValidators.validateStock("abc"))
        assertEquals(FieldError.INVALID_FORMAT, FormValidators.validateStock("1.5"))
    }

    @Test
    fun `validateStock returns NEGATIVE_VALUE for negative numbers`() {
        assertEquals(FieldError.NEGATIVE_VALUE, FormValidators.validateStock("-1"))
    }

    @Test
    fun `validateStock returns null for zero or positive integers`() {
        assertNull(FormValidators.validateStock("0"))
        assertNull(FormValidators.validateStock("5"))
    }
}
