package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.AppliedPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CartCalculatorTest {
    private fun line(
        barcode: String = "4006381333931",
        name: String = "Produk",
        quantity: Int = 1,
        normal: Long? = 10_000,
        promo: Long? = null,
        member: Long? = null,
        minQty: Int = 1,
        manual: Long? = null,
        memberPricing: Boolean = false,
    ) = CartLineInput(
        barcode = barcode,
        name = name,
        quantity = quantity,
        normalPrice = normal,
        promoPrice = promo,
        memberPrice = member,
        promoMinQty = minQty,
        manualUnitPrice = manual,
        memberPricing = memberPricing,
    )

    @Test
    fun `subtotal dan total beberapa barang dihitung benar`() {
        val totals = CartCalculator.calculate(
            listOf(
                line(quantity = 2, normal = 10_000),
                line(barcode = "96385074", name = "Produk B", quantity = 3, normal = 5_000),
            ),
        )
        assertEquals(2, totals.itemTypeCount)
        assertEquals(5, totals.unitCount)
        assertEquals(35_000, totals.normalTotal)
        assertEquals(35_000, totals.effectiveTotal)
        assertEquals(20_000L, totals.lines[0].subtotal)
        assertEquals(15_000L, totals.lines[1].subtotal)
        assertTrue(totals.complete)
    }

    @Test
    fun `promo hanya berlaku saat minimal jumlah terpenuhi`() {
        val notEligible = CartCalculator.calculate(
            listOf(line(quantity = 1, normal = 10_000, promo = 8_000, minQty = 2)),
        )
        assertEquals(10_000, notEligible.effectiveTotal)
        assertEquals(0, notEligible.promoDiscount)

        val eligible = CartCalculator.calculate(
            listOf(line(quantity = 2, normal = 10_000, promo = 8_000, minQty = 2)),
        )
        assertEquals(16_000, eligible.effectiveTotal)
        assertEquals(4_000, eligible.promoDiscount)
        assertEquals(AppliedPrice.PROMO, eligible.lines[0].appliedPrice)
    }

    @Test
    fun `harga member hanya dipakai bila pengguna mengaktifkan member`() {
        val disabled = CartCalculator.calculate(
            listOf(line(quantity = 2, normal = 10_000, member = 9_000, memberPricing = false)),
        )
        assertEquals(20_000, disabled.effectiveTotal)
        assertEquals(0, disabled.memberDiscount)

        val enabled = CartCalculator.calculate(
            listOf(line(quantity = 2, normal = 10_000, member = 9_000, memberPricing = true)),
        )
        assertEquals(18_000, enabled.effectiveTotal)
        assertEquals(2_000, enabled.memberDiscount)
        assertEquals(AppliedPrice.MEMBER, enabled.lines[0].appliedPrice)
    }

    @Test
    fun `harga terendah dipilih saat promo dan member sama-sama memenuhi syarat`() {
        val totals = CartCalculator.calculate(
            listOf(
                line(
                    quantity = 2,
                    normal = 10_000,
                    promo = 8_500,
                    member = 9_000,
                    memberPricing = true,
                    minQty = 2,
                ),
            ),
        )
        assertEquals(17_000, totals.effectiveTotal)
        assertEquals(3_000, totals.promoDiscount)
        assertEquals(0, totals.memberDiscount)
    }

    @Test
    fun `produk tanpa harga ditandai belum lengkap dan tidak masuk total`() {
        val totals = CartCalculator.calculate(
            listOf(
                line(normal = 10_000),
                line(barcode = "96385074", name = "Tanpa Harga", normal = null),
            ),
        )
        assertEquals(1, totals.unknownLineCount)
        assertFalse(totals.complete)
        assertEquals(10_000, totals.effectiveTotal)
        assertNull(totals.lines[1].subtotal)
        assertEquals(AppliedPrice.UNKNOWN, totals.lines[1].appliedPrice)
    }

    @Test
    fun `harga manual mengesampingkan harga referensi`() {
        val totals = CartCalculator.calculate(
            listOf(line(quantity = 2, normal = 12_000, manual = 11_500)),
        )
        assertEquals(23_000, totals.effectiveTotal)
        assertEquals(1_000, totals.manualSavings)
        assertEquals(AppliedPrice.MANUAL, totals.lines[0].appliedPrice)
    }

    @Test
    fun `varian bernama sama dengan barcode berbeda tetap dua jenis barang`() {
        val totals = CartCalculator.calculate(
            listOf(
                line(barcode = "1111111111116", name = "Kopi Susu"),
                line(barcode = "2222222222224", name = "Kopi Susu"),
            ),
        )
        assertEquals(2, totals.itemTypeCount)
        assertEquals(2, totals.unitCount)
        assertEquals(2, totals.lines.map { it.barcode }.distinct().size)
    }

    @Test
    fun `kuantitas nol diabaikan dari perhitungan`() {
        val totals = CartCalculator.calculate(listOf(line(quantity = 0)))
        assertEquals(0, totals.itemTypeCount)
        assertEquals(0, totals.unitCount)
        assertEquals(0, totals.effectiveTotal)
    }
}
