package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.ReportKind

data class ReportValidation(
    val isValid: Boolean,
    val errors: List<String>,
)

object ReportPolicy {
    const val MIN_PRICE = 1L
    const val MAX_PRICE = 100_000_000L
    const val DUPLICATE_WINDOW_MS = 6L * 60L * 60L * 1000L
    const val MAX_PER_HOUR = 10
    const val MAX_PER_DAY = 30

    fun validate(
        kind: ReportKind,
        shelfPrice: Long?,
        checkoutPrice: Long?,
        promoPrice: Long?,
    ): ReportValidation {
        val errors = mutableListOf<String>()
        if (shelfPrice == null && checkoutPrice == null) {
            errors += "Isi minimal harga label rak atau harga kasir"
        }
        listOf("Harga label rak" to shelfPrice, "Harga kasir" to checkoutPrice, "Harga promo" to promoPrice)
            .forEach { (label, value) ->
                if (value != null && value !in MIN_PRICE..MAX_PRICE) {
                    errors += "$label tidak valid"
                }
            }
        if (kind == ReportKind.DIFFERENCE) {
            if (shelfPrice == null) errors += "Harga label rak wajib diisi untuk cek selisih"
            if (checkoutPrice == null) errors += "Harga kasir wajib diisi untuk cek selisih"
        }
        if (shelfPrice != null && promoPrice != null && promoPrice > shelfPrice) {
            errors += "Harga promo tidak boleh lebih tinggi dari harga label"
        }
        return ReportValidation(errors.isEmpty(), errors)
    }

    fun difference(shelfPrice: Long?, checkoutPrice: Long?): Long? {
        if (shelfPrice == null || checkoutPrice == null) return null
        if (shelfPrice !in MIN_PRICE..MAX_PRICE || checkoutPrice !in MIN_PRICE..MAX_PRICE) {
            return null
        }
        return checkoutPrice - shelfPrice
    }

    fun isDuplicate(existingCount: Int): Boolean = existingCount > 0

    fun isRateLimited(countLastHour: Int, countToday: Int): Boolean =
        countLastHour >= MAX_PER_HOUR || countToday >= MAX_PER_DAY

    fun priceError(value: Long?): String? = when {
        value == null -> "Harga wajib diisi"
        value !in MIN_PRICE..MAX_PRICE -> "Harga harus antara Rp1 dan Rp100.000.000"
        else -> null
    }
}
