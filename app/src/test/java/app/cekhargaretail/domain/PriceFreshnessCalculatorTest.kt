package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.PriceFreshness
import org.junit.Assert.assertEquals
import org.junit.Test

class PriceFreshnessCalculatorTest {
    private val hour = 60L * 60L * 1000L
    private val day = 24L * hour
    private val now = 1_700_000_000_000L

    @Test
    fun `belum tersedia ketika tidak ada waktu observasi`() {
        assertEquals(
            PriceFreshness.BELUM_TERSEDIA,
            PriceFreshnessCalculator.evaluate(null, now),
        )
    }

    @Test
    fun `tepat 24 jam masih terbaru`() {
        assertEquals(
            PriceFreshness.TERBARU,
            PriceFreshnessCalculator.evaluate(now - 24 * hour, now),
        )
    }

    @Test
    fun `lebih dari 24 jam perlu diperiksa`() {
        assertEquals(
            PriceFreshness.PERLU_DIPERIKSA,
            PriceFreshnessCalculator.evaluate(now - 24 * hour - 1, now),
        )
    }

    @Test
    fun `tujuh hari masih perlu diperiksa dan lewat tujuh hari kedaluwarsa`() {
        assertEquals(
            PriceFreshness.PERLU_DIPERIKSA,
            PriceFreshnessCalculator.evaluate(now - 7 * day, now),
        )
        assertEquals(
            PriceFreshness.KEDALUWARSA,
            PriceFreshnessCalculator.evaluate(now - 7 * day - 1, now),
        )
    }

    @Test
    fun `ambang waktu dapat dikonfigurasi`() {
        assertEquals(
            PriceFreshness.TERBARU,
            PriceFreshnessCalculator.evaluate(now - 2 * hour, now, freshnessHours = 3),
        )
        assertEquals(
            PriceFreshness.PERLU_DIPERIKSA,
            PriceFreshnessCalculator.evaluate(now - 2 * day, now, warningDays = 3),
        )
        assertEquals(
            PriceFreshness.KEDALUWARSA,
            PriceFreshnessCalculator.evaluate(now - 2 * day, now, warningDays = 1),
        )
    }
}
