package com.spectra.app.domain

import com.spectra.app.domain.generator.BarcodeValidator
import com.spectra.app.domain.generator.ValidationError
import com.spectra.app.domain.generator.ValidationResult
import com.spectra.app.domain.model.CodeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidatorTest {

    @Test
    fun ean13AutoCompletesAndValidatesCheckDigit() {
        val completed = BarcodeValidator.validate("400638133393", CodeFormat.EAN_13) as ValidationResult.Valid
        assertEquals("4006381333931", completed.normalizedValue)
        assertEquals(1, completed.autoCompletedCheckDigit)

        val valid = BarcodeValidator.validate("4006381333931", CodeFormat.EAN_13) as ValidationResult.Valid
        assertEquals("4006381333931", valid.normalizedValue)
        assertNull(valid.autoCompletedCheckDigit)

        val badChecksum = BarcodeValidator.validate("4006381333939", CodeFormat.EAN_13) as ValidationResult.Invalid
        assertEquals(ValidationError.InvalidChecksum(expectedDigit = 1, actualDigit = 9), badChecksum.error)

        val badLen = BarcodeValidator.validate("12345", CodeFormat.EAN_13) as ValidationResult.Invalid
        assertEquals(ValidationError.InvalidLength(listOf(12, 13)), badLen.error)

        val nonNumeric = BarcodeValidator.validate("40063813339A", CodeFormat.EAN_13) as ValidationResult.Invalid
        assertEquals(ValidationError.NonNumeric, nonNumeric.error)
    }

    @Test
    fun ean8AutoCompletesAndValidatesCheckDigit() {
        val completed = BarcodeValidator.validate("9638507", CodeFormat.EAN_8) as ValidationResult.Valid
        assertEquals("96385074", completed.normalizedValue)
        assertEquals(4, completed.autoCompletedCheckDigit)

        val valid = BarcodeValidator.validate("96385074", CodeFormat.EAN_8) as ValidationResult.Valid
        assertEquals("96385074", valid.normalizedValue)

        val mismatch = BarcodeValidator.validate("96385070", CodeFormat.EAN_8) as ValidationResult.Invalid
        assertEquals(ValidationError.InvalidChecksum(expectedDigit = 4, actualDigit = 0), mismatch.error)
    }

    @Test
    fun upcAAutoCompletesAndValidatesCheckDigit() {
        val completed = BarcodeValidator.validate("03600029145", CodeFormat.UPC_A) as ValidationResult.Valid
        assertEquals("036000291452", completed.normalizedValue)
        assertEquals(2, completed.autoCompletedCheckDigit)

        val valid = BarcodeValidator.validate("036000291452", CodeFormat.UPC_A) as ValidationResult.Valid
        assertEquals("036000291452", valid.normalizedValue)

        val mismatch = BarcodeValidator.validate("036000291459", CodeFormat.UPC_A) as ValidationResult.Invalid
        assertEquals(ValidationError.InvalidChecksum(expectedDigit = 2, actualDigit = 9), mismatch.error)
    }

    @Test
    fun code128EnforcesPrintableAsciiAndLength() {
        val ok = BarcodeValidator.validate("SKU-2026_001", CodeFormat.CODE_128) as ValidationResult.Valid
        assertEquals("SKU-2026_001", ok.normalizedValue)

        val nonAscii = BarcodeValidator.validate("CAFÉ-123", CodeFormat.CODE_128) as ValidationResult.Invalid
        assertEquals(ValidationError.NonPrintableAscii, nonAscii.error)

        val tooLong = BarcodeValidator.validate("A".repeat(81), CodeFormat.CODE_128) as ValidationResult.Invalid
        assertEquals(ValidationError.TooLong(80), tooLong.error)
    }

    @Test
    fun twoDFormatsAllowUtf8WithinCapacity() {
        for (fmt in listOf(CodeFormat.QR_CODE, CodeFormat.PDF_417, CodeFormat.DATA_MATRIX, CodeFormat.AZTEC)) {
            assertTrue(BarcodeValidator.validate("Hola España 🚀", fmt) is ValidationResult.Valid)
            assertTrue(BarcodeValidator.validate("   ", fmt) is ValidationResult.Invalid)
            val huge = BarcodeValidator.validate("é".repeat(1_000), fmt) as ValidationResult.Invalid // 2000 UTF-8 bytes
            assertEquals(ValidationError.TooLong(1_800), huge.error)
        }
    }
}
