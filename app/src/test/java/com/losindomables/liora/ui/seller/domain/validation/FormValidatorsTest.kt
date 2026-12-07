package com.losindomables.liora.ui.seller.domain.validation

import com.losindomables.liora.ui.seller.domain.model.FieldError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormValidatorsTest {

    @Test
    fun `validateRequired returns REQUIRED for empty or blank text`() {
        assertEquals(FieldError.REQUIRED, FormValidators.validateRequired(""))
        assertEquals(FieldError.REQUIRED, FormValidators.validateRequired("   "))
        assertNull(FormValidators.validateRequired("Vestido floral"))
    }

    @Test
    fun `validatePrice returns REQUIRED for empty string`() {
        assertEquals(FieldError.REQUIRED, FormValidators.validatePrice(""))
        assertEquals(FieldError.REQUIRED, FormValidators.validatePrice("   "))
    }

    @Test
    fun `validatePrice returns NOT_NUMERIC for non-numeric`() {
        assertEquals(FieldError.NOT_NUMERIC, FormValidators.validatePrice("abc"))
    }

    @Test
    fun `validatePrice returns MUST_BE_POSITIVE for zero or negative`() {
        assertEquals(FieldError.MUST_BE_POSITIVE, FormValidators.validatePrice("0"))
        assertEquals(FieldError.MUST_BE_POSITIVE, FormValidators.validatePrice("-5"))
    }

    @Test
    fun `validatePrice returns MAX_TWO_DECIMALS when scale exceeds 2`() {
        assertEquals(FieldError.MAX_TWO_DECIMALS, FormValidators.validatePrice("10.999"))
    }

    @Test
    fun `validatePrice returns null for valid positive numbers up to 2 decimals`() {
        assertNull(FormValidators.validatePrice("850.00"))
        assertNull(FormValidators.validatePrice("10.5"))
        assertNull(FormValidators.validatePrice("100"))
    }

    @Test
    fun `validateStock returns REQUIRED for empty string`() {
        assertEquals(FieldError.REQUIRED, FormValidators.validateStock(""))
    }

    @Test
    fun `validateStock returns NOT_NUMERIC for letters`() {
        assertEquals(FieldError.NOT_NUMERIC, FormValidators.validateStock("abc"))
    }

    @Test
    fun `validateStock returns NOT_INTEGER for decimals`() {
        assertEquals(FieldError.NOT_INTEGER, FormValidators.validateStock("1.5"))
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

    @Test
    fun `validateOptionalOrder allows blank and validates positive integers`() {
        assertNull(FormValidators.validateOptionalOrder(""))
        assertNull(FormValidators.validateOptionalOrder("   "))
        assertNull(FormValidators.validateOptionalOrder("1"))
        assertEquals(FieldError.NOT_NUMERIC, FormValidators.validateOptionalOrder("abc"))
        assertEquals(FieldError.NOT_INTEGER, FormValidators.validateOptionalOrder("1.5"))
        assertEquals(FieldError.NEGATIVE_VALUE, FormValidators.validateOptionalOrder("-1"))
        // El backend exige orderIndex >= 1.
        assertEquals(FieldError.MUST_BE_POSITIVE, FormValidators.validateOptionalOrder("0"))
    }

    @Test
    fun `sizes are joined with commas and limited to 20 characters`() {
        assertNull(FormValidators.joinSizes(emptySet()))
        assertEquals("S,M", FormValidators.joinSizes(linkedSetOf("S", "M")))
        assertNull(FormValidators.validateSizes(linkedSetOf("XS", "S", "M", "L", "XL")))
        assertEquals(
            FieldError.SIZES_TOO_LONG,
            FormValidators.validateSizes(linkedSetOf("XS", "S", "M", "L", "XL", "Ajustable"))
        )
    }

    @Test
    fun `validateMedia returns REQUIRED when null and null when present`() {
        assertEquals(FieldError.REQUIRED, FormValidators.validateMedia(null))
        assertNull(FormValidators.validateMedia("content://media/1"))
    }
}
