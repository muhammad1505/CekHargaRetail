package app.cekhargaretail.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceOcrParserTest {
    @Test
    fun `nominal rupiah terbaca`() {
        val result = PriceOcrParser.parse("HARGA Rp 10.000")
        assertEquals(listOf(10_000L), result.candidates)
        assertTrue(result.hasExplicitRupiah)
        assertFalse(result.needsReview)
    }

    @Test
    fun `beberapa nominal menandai hasil perlu dikonfirmasi`() {
        val result = PriceOcrParser.parse("Harga normal 12.000\nPromo Rp 9.500")
        assertTrue(result.candidates.contains(12_000L))
        assertTrue(result.candidates.contains(9_500L))
        assertTrue(result.needsReview)
    }

    @Test
    fun `barcode panjang tidak dianggap harga`() {
        val result = PriceOcrParser.parse("4006381333931")
        assertTrue(result.candidates.isEmpty())
    }

    @Test
    fun `desimal sen tidak menambah nol palsu`() {
        val result = PriceOcrParser.parse("Rp 10.000,00")
        assertEquals(listOf(10_000L), result.candidates)
    }
}
