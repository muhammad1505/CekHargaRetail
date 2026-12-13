package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflinePricePolicyTest {
    private fun candidate(id: String) = PriceCandidate(
        id = id,
        barcode = "4006381333931",
        retailerId = Retailers.ALFAMIDI,
        branchId = null,
        normalPrice = 10_000,
        promoPrice = null,
        memberPrice = null,
        promoMinQty = 1,
        promoNote = null,
        source = PriceSource.MANUAL,
        verification = VerificationStatus.UNVERIFIED,
        observedAt = 1_700_000_000_000L,
        validUntil = null,
        note = null,
        linkedReportId = null,
    )

    @Test
    fun `harga lokal tetap dipakai saat tidak ada data jaringan`() {
        val cached = candidate("cache")
        assertEquals("cache", OfflinePricePolicy.choose(null, cached)?.id)
    }

    @Test
    fun `observasi terbaru menang atas snapshot`() {
        val live = candidate("live")
        val cached = candidate("cache")
        assertEquals("live", OfflinePricePolicy.choose(live, cached)?.id)
    }

    @Test
    fun `tanpa data sama sekali mengembalikan null`() {
        assertNull(OfflinePricePolicy.choose(null, null))
    }
}
