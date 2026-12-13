package app.cekhargaretail.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QuantityPolicyTest {
    @Test
    fun `scan produk yang sama menambah kuantitas`() {
        assertEquals(2, QuantityPolicy.increment(1))
        assertEquals(3, QuantityPolicy.increment(2))
    }

    @Test
    fun `kuantitas tidak turun di bawah satu`() {
        assertEquals(1, QuantityPolicy.decrement(1))
        assertEquals(2, QuantityPolicy.decrement(3))
    }

    @Test
    fun `kuantitas dibatasi maksimum dan input manual disanitasi`() {
        assertEquals(QuantityPolicy.MAX_QUANTITY, QuantityPolicy.increment(99))
        assertEquals(1, QuantityPolicy.sanitize(0))
        assertEquals(99, QuantityPolicy.sanitize(1000))
    }
}
