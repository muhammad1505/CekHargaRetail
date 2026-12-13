package app.cekhargaretail.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidatorTest {
    @Test
    fun `EAN-13 valid diterima`() {
        val result = BarcodeValidator.validate("4006381333931")
        assertTrue(result is BarcodeValidation.Valid)
        assertTrue((result as BarcodeValidation.Valid).isGtin)
    }

    @Test
    fun `EAN-13 dengan digit pemeriksa salah ditolak`() {
        val result = BarcodeValidator.validate("4006381333932")
        assertTrue(result is BarcodeValidation.Invalid)
    }

    @Test
    fun `EAN-8 dan UPC-A valid diterima`() {
        assertTrue(BarcodeValidator.validate("96385074") is BarcodeValidation.Valid)
        assertTrue(BarcodeValidator.validate("036000291452") is BarcodeValidation.Valid)
    }

    @Test
    fun `kode Code 128 alfanumerik diterima`() {
        val result = BarcodeValidator.validate("AB-123456")
        assertTrue(result is BarcodeValidation.Valid)
        assertEquals("AB-123456", (result as BarcodeValidation.Valid).barcode)
    }

    @Test
    fun `spasi dinormalisasi dan barcode kosong ditolak`() {
        assertEquals("4006381333931", BarcodeValidator.normalize(" 4006381333931 "))
        assertTrue(BarcodeValidator.validate("") is BarcodeValidation.Invalid)
        assertTrue(BarcodeValidator.validate("12") is BarcodeValidation.Invalid)
    }
}
