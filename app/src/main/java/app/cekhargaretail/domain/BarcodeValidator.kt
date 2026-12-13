package app.cekhargaretail.domain

sealed interface BarcodeValidation {
    data class Valid(val barcode: String, val isGtin: Boolean) : BarcodeValidation
    data class Invalid(val message: String) : BarcodeValidation
}

object BarcodeValidator {
    private val retailCode = Regex("[0-9A-Za-z][0-9A-Za-z._-]{3,31}")

    fun normalize(raw: String): String = raw.trim().replace(" ", "")

    /**
     * Validates GTIN check digits for 8/12/13/14 digit codes. Alphanumeric
     * Code 128 labels are accepted for local retail codes but are not sent to
     * Open Food Facts unless they are numeric.
     */
    fun validate(raw: String): BarcodeValidation {
        val value = normalize(raw)
        if (value.isEmpty()) return BarcodeValidation.Invalid("Barcode tidak boleh kosong")
        if (value.length < 4) return BarcodeValidation.Invalid("Barcode terlalu pendek")
        if (value.length > 32) return BarcodeValidation.Invalid("Barcode terlalu panjang")

        if (value.all(Char::isDigit)) {
            if (value.length !in setOf(4, 6, 8, 12, 13, 14)) {
                return BarcodeValidation.Invalid("Panjang barcode GTIN harus 8, 12, 13, atau 14 digit")
            }
            if (value.length in setOf(8, 12, 13, 14) && !hasValidCheckDigit(value)) {
                return BarcodeValidation.Invalid("Digit pemeriksa barcode tidak valid")
            }
            return BarcodeValidation.Valid(value, isGtin = value.length in setOf(8, 12, 13, 14))
        }

        if (!retailCode.matches(value)) {
            return BarcodeValidation.Invalid("Barcode hanya boleh berisi huruf, angka, titik, garis, atau garis bawah")
        }
        return BarcodeValidation.Valid(value.uppercase(), isGtin = false)
    }

    fun hasValidCheckDigit(code: String): Boolean {
        if (code.length !in setOf(8, 12, 13, 14) || !code.all(Char::isDigit)) return false
        val digits = code.map { it - '0' }
        val checkDigit = digits.last()
        var sum = 0
        var weight = 3
        for (index in digits.lastIndex - 1 downTo 0) {
            sum += digits[index] * weight
            weight = if (weight == 3) 1 else 3
        }
        val expected = (10 - (sum % 10)) % 10
        return expected == checkDigit
    }
}
