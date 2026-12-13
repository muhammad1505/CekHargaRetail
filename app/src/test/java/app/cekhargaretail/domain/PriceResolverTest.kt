package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceResolverTest {
    private val now = 1_700_000_000_000L

    private fun price(
        id: String,
        retailerId: String = Retailers.ALFAMIDI,
        branchId: String? = null,
        normal: Long = 10_000,
        source: PriceSource = PriceSource.USER_REPORT,
        verification: VerificationStatus = VerificationStatus.UNVERIFIED,
        observedAt: Long = now - 1_000,
        validUntil: Long? = null,
    ) = PriceCandidate(
        id = id,
        barcode = "4006381333931",
        retailerId = retailerId,
        branchId = branchId,
        normalPrice = normal,
        promoPrice = null,
        memberPrice = null,
        promoMinQty = 1,
        promoNote = null,
        source = source,
        verification = verification,
        observedAt = observedAt,
        validUntil = validUntil,
        note = null,
        linkedReportId = null,
    )

    @Test
    fun `harga resmi menang atas laporan pengguna yang lebih baru`() {
        val selected = PriceResolver.select(
            listOf(
                price("user", observedAt = now - 1_000),
                price(
                    "official",
                    source = PriceSource.OFFICIAL,
                    verification = VerificationStatus.OFFICIAL_VERIFIED,
                    observedAt = now - 500_000,
                ),
            ),
            Retailers.ALFAMIDI,
            null,
            now,
        )
        assertEquals("official", selected?.id)
    }

    @Test
    fun `cabang terpilih diutamakan dalam sumber yang sama`() {
        val selected = PriceResolver.select(
            listOf(
                price("nasional", observedAt = now - 100),
                price("cabang", branchId = "branch-1", observedAt = now - 500),
            ),
            Retailers.ALFAMIDI,
            "branch-1",
            now,
        )
        assertEquals("cabang", selected?.id)
    }

    @Test
    fun `harga cabang lain tidak dipakai saat cabang dipilih`() {
        val selected = PriceResolver.select(
            listOf(price("cabang-lain", branchId = "branch-2")),
            Retailers.ALFAMIDI,
            "branch-1",
            now,
        )
        assertNull(selected)
    }

    @Test
    fun `harga kedaluwarsa tidak dipilih`() {
        val selected = PriceResolver.select(
            listOf(price("expired", validUntil = now - 1)),
            Retailers.ALFAMIDI,
            null,
            now,
        )
        assertNull(selected)
    }

    @Test
    fun `laporan komunitas terkonfirmasi mengalahkan laporan mentah`() {
        val selected = PriceResolver.select(
            listOf(
                price("raw", observedAt = now - 10),
                price(
                    "confirmed",
                    verification = VerificationStatus.COMMUNITY_CONFIRMED,
                    observedAt = now - 100,
                ),
            ),
            Retailers.ALFAMIDI,
            null,
            now,
        )
        assertEquals("confirmed", selected?.id)
    }

    @Test
    fun `toko lain tidak tercampur`() {
        val selected = PriceResolver.select(
            listOf(price("indomaret", retailerId = Retailers.INDOMARET)),
            Retailers.ALFAMIDI,
            null,
            now,
        )
        assertNull(selected)
    }
}
