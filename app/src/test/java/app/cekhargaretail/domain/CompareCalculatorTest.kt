package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.Retailers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompareCalculatorTest {
    private fun totals(price: Long?, quantity: Int = 1): CartTotals =
        CartCalculator.calculate(
            listOf(
                CartLineInput(
                    barcode = "4006381333931",
                    name = "Produk",
                    quantity = quantity,
                    normalPrice = price,
                ),
            ),
        )

    @Test
    fun `toko termurah ditentukan bila kedua toko lengkap`() {
        val comparison = CompareCalculator.compare(totals(10_000), totals(9_000))
        assertTrue(comparison.canConclude)
        assertEquals(Retailers.INDOMARET, comparison.cheaperRetailerId)
        assertEquals(1_000, comparison.difference)
    }

    @Test
    fun `harga sama tidak memilih pemenang`() {
        val comparison = CompareCalculator.compare(totals(10_000), totals(10_000))
        assertTrue(comparison.canConclude)
        assertNull(comparison.cheaperRetailerId)
        assertEquals(0, comparison.difference)
    }

    @Test
    fun `harga tidak lengkap tidak boleh menyimpulkan toko termurah`() {
        val comparison = CompareCalculator.compare(totals(10_000), totals(null))
        assertFalse(comparison.canConclude)
        assertNull(comparison.cheaperRetailerId)
        assertFalse(comparison.indomaretComplete)
    }

    @Test
    fun `selisih tetap dilaporkan transparan meski data belum lengkap`() {
        val comparison = CompareCalculator.compare(totals(10_000), totals(8_000))
        assertTrue(comparison.canConclude)
        assertEquals(2_000, comparison.difference)
        assertEquals(10_000, comparison.alfamidiTotal)
        assertEquals(8_000, comparison.indomaretTotal)
    }
}
