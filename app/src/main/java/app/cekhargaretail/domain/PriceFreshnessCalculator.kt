package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.PriceFreshness

object PriceFreshnessCalculator {
    private const val HOUR_MS = 60L * 60L * 1000L
    private const val DAY_MS = 24L * HOUR_MS

    /**
     * @param freshnessHours configured "TERBARU" window (default 24 hours)
     * @param warningDays configured "PERLU DIPERIKSA" window (default 7 days)
     */
    fun evaluate(
        observedAt: Long?,
        now: Long,
        freshnessHours: Int = 24,
        warningDays: Int = 7,
    ): PriceFreshness {
        if (observedAt == null || observedAt <= 0L) return PriceFreshness.BELUM_TERSEDIA
        val age = (now - observedAt).coerceAtLeast(0L)
        val freshWindow = freshnessHours.coerceAtLeast(1) * HOUR_MS
        val warningWindow = warningDays.coerceAtLeast(1) * DAY_MS
        return when {
            age <= freshWindow -> PriceFreshness.TERBARU
            age <= warningWindow -> PriceFreshness.PERLU_DIPERIKSA
            else -> PriceFreshness.KEDALUWARSA
        }
    }
}
