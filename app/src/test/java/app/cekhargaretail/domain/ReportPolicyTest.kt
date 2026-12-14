package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.ReportKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportPolicyTest {
    @Test
    fun `laporan selisih wajib punya harga rak dan kasir`() {
        val missing = ReportPolicy.validate(ReportKind.DIFFERENCE, 10_000, null, null)
        assertFalse(missing.isValid)
        assertTrue(missing.errors.any { it.contains("kasir") })

        val valid = ReportPolicy.validate(ReportKind.DIFFERENCE, 10_000, 12_000, null)
        assertTrue(valid.isValid)
    }

    @Test
    fun `harga tidak valid dan promo lebih tinggi ditolak`() {
        assertFalse(ReportPolicy.validate(ReportKind.PRICE, 0, null, null).isValid)
        assertFalse(ReportPolicy.validate(ReportKind.PRICE, 10_000, null, 11_000).isValid)
        assertTrue(ReportPolicy.validate(ReportKind.PRICE, 10_000, null, 8_000).isValid)
    }

    @Test
    fun `selisih positif ketika kasir lebih mahal dan negatif ketika lebih murah`() {
        assertEquals(2_000L, ReportPolicy.difference(10_000, 12_000))
        assertEquals(-1_000L, ReportPolicy.difference(10_000, 9_000))
        assertNull(ReportPolicy.difference(null, 9_000))
    }

    @Test
    fun `laporan duplikat dan batas kirim terdeteksi`() {
        assertTrue(ReportPolicy.isDuplicate(1))
        assertFalse(ReportPolicy.isDuplicate(0))
        assertTrue(ReportPolicy.isRateLimited(10, 1))
        assertTrue(ReportPolicy.isRateLimited(1, 30))
        assertFalse(ReportPolicy.isRateLimited(9, 29))
    }
}
