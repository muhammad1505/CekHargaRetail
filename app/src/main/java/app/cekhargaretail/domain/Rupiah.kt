package app.cekhargaretail.domain

import java.text.NumberFormat
import java.util.Locale

object Rupiah {
    private val locale = Locale("id", "ID")
    private val formats = ThreadLocal.withInitial {
        NumberFormat.getIntegerInstance(locale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }

    fun format(value: Long?): String {
        if (value == null) return "Harga belum tersedia"
        return "Rp" + formats.get().format(value)
    }

    fun formatPlain(value: Long?): String =
        value?.let { formats.get().format(it) } ?: "-"

    /**
     * Parses common Indonesian input such as "Rp 10.000", "10000", or
     * "10.000". Returns null when no digits are present.
     */
    fun parse(raw: String): Long? {
        val digits = raw.filter(Char::isDigit)
        if (digits.isEmpty() || digits.length > 9) return null
        return digits.toLongOrNull()
    }
}
