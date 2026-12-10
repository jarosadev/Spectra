package com.spectra.app.domain.generator

import com.spectra.app.domain.model.CodeFormat
import java.nio.charset.StandardCharsets

sealed interface ValidationError {
    data object Empty : ValidationError
    data object NonNumeric : ValidationError
    data class InvalidLength(val validLengths: List<Int>) : ValidationError
    data class InvalidChecksum(val expectedDigit: Int, val actualDigit: Int) : ValidationError
    data object NonPrintableAscii : ValidationError
    data class TooLong(val maxLimit: Int) : ValidationError
}

sealed interface ValidationResult {
    data class Valid(
        val normalizedValue: String,
        val autoCompletedCheckDigit: Int? = null,
    ) : ValidationResult

    data class Invalid(val error: ValidationError) : ValidationResult
}

/**
 * Pure-JVM validator and GS1 mod-10 checksum auto-completer for all 8 Spectra formats.
 */
object BarcodeValidator {

    const val CODE_128_MAX_CHARS = 80
    const val TWO_D_MAX_BYTES = 1_800

    fun validate(rawInput: String, format: CodeFormat): ValidationResult {
        val value = rawInput.trim()
        if (value.isEmpty()) return ValidationResult.Invalid(ValidationError.Empty)

        return when (format) {
            CodeFormat.EAN_13 -> validateGs1(value, dataLength = 12)
            CodeFormat.EAN_8 -> validateGs1(value, dataLength = 7)
            CodeFormat.UPC_A -> validateGs1(value, dataLength = 11)
            CodeFormat.CODE_128 -> validateCode128(value)
            CodeFormat.QR_CODE,
            CodeFormat.PDF_417,
            CodeFormat.DATA_MATRIX,
            CodeFormat.AZTEC,
            -> validate2D(value)
        }
    }

    /**
     * Standard GS1 mod-10 check digit calculation for EAN-13 (12), EAN-8 (7), and UPC-A (11).
     * Traverses payload digits right-to-left with alternating weights 3, 1, 3, 1...
     */
    fun computeGs1CheckDigit(dataDigits: String): Int {
        var sum = 0
        var weight = 3
        for (i in dataDigits.length - 1 downTo 0) {
            val digit = dataDigits[i].digitToInt()
            sum += digit * weight
            weight = if (weight == 3) 1 else 3
        }
        return (10 - (sum % 10)) % 10
    }

    private fun validateGs1(value: String, dataLength: Int): ValidationResult {
        if (!value.all { it in '0'..'9' }) {
            return ValidationResult.Invalid(ValidationError.NonNumeric)
        }
        val fullLength = dataLength + 1
        return when (value.length) {
            dataLength -> {
                val checkDigit = computeGs1CheckDigit(value)
                ValidationResult.Valid(
                    normalizedValue = value + checkDigit,
                    autoCompletedCheckDigit = checkDigit,
                )
            }
            fullLength -> {
                val payload = value.substring(0, dataLength)
                val expected = computeGs1CheckDigit(payload)
                val actual = value.last().digitToInt()
                if (actual == expected) {
                    ValidationResult.Valid(normalizedValue = value)
                } else {
                    ValidationResult.Invalid(ValidationError.InvalidChecksum(expectedDigit = expected, actualDigit = actual))
                }
            }
            else -> ValidationResult.Invalid(ValidationError.InvalidLength(listOf(dataLength, fullLength)))
        }
    }

    private fun validateCode128(value: String): ValidationResult {
        if (value.length > CODE_128_MAX_CHARS) {
            return ValidationResult.Invalid(ValidationError.TooLong(CODE_128_MAX_CHARS))
        }
        if (value.any { it.code !in 32..126 }) {
            return ValidationResult.Invalid(ValidationError.NonPrintableAscii)
        }
        return ValidationResult.Valid(normalizedValue = value)
    }

    private fun validate2D(value: String): ValidationResult {
        val byteLen = value.toByteArray(StandardCharsets.UTF_8).size
        if (byteLen > TWO_D_MAX_BYTES) {
            return ValidationResult.Invalid(ValidationError.TooLong(TWO_D_MAX_BYTES))
        }
        return ValidationResult.Valid(normalizedValue = value)
    }
}
