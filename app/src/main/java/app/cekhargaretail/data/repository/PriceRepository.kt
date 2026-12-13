package app.cekhargaretail.data.repository

import app.cekhargaretail.data.local.PriceDao
import app.cekhargaretail.data.local.PriceObservationEntity
import app.cekhargaretail.data.toCandidate
import app.cekhargaretail.domain.BarcodeValidation
import app.cekhargaretail.domain.BarcodeValidator
import app.cekhargaretail.domain.ReportPolicy
import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.VerificationStatus
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class PriceRepository(
    private val priceDao: PriceDao,
) {
    fun observePrices(barcode: String): Flow<List<PriceCandidate>> =
        priceDao.observeForBarcode(barcode).map { list -> list.map { it.toCandidate() } }

    fun observePricesForBarcodes(barcodes: List<String>): Flow<List<PriceCandidate>> {
        val distinct = barcodes.distinct().filter { it.isNotBlank() }
        if (distinct.isEmpty()) return flowOf(emptyList())
        return priceDao.observeForBarcodes(distinct).map { list -> list.map { it.toCandidate() } }
    }

    fun observeCount(): Flow<Int> = priceDao.observeCount()

    fun observeLastObservedAt(): Flow<Long?> = priceDao.observeLastObservedAt()

    suspend fun addManualPrice(
        barcode: String,
        retailerId: String,
        branchId: String?,
        normalPrice: Long,
        promoPrice: Long?,
        memberPrice: Long?,
        promoMinQty: Int,
        promoNote: String?,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val validation = BarcodeValidator.validate(barcode)
            if (validation is BarcodeValidation.Invalid) {
                throw IllegalArgumentException(validation.message)
            }
            require(Retailers.isValid(retailerId)) { "Toko tidak valid" }
            ReportPolicy.priceError(normalPrice)?.let { throw IllegalArgumentException(it) }
            promoPrice?.let {
                if (it !in ReportPolicy.MIN_PRICE until normalPrice) {
                    throw IllegalArgumentException("Harga promo harus lebih rendah dari harga normal")
                }
            }
            memberPrice?.let {
                if (it !in ReportPolicy.MIN_PRICE until normalPrice) {
                    throw IllegalArgumentException("Harga member harus lebih rendah dari harga normal")
                }
            }
            require(promoMinQty in 1..99) { "Minimal jumlah promo harus 1 sampai 99" }

            val now = System.currentTimeMillis()
            priceDao.insert(
                PriceObservationEntity(
                    id = UUID.randomUUID().toString(),
                    barcode = (validation as BarcodeValidation.Valid).barcode,
                    retailerId = retailerId,
                    branchId = branchId,
                    normalPrice = normalPrice,
                    promoPrice = promoPrice,
                    memberPrice = memberPrice,
                    promoMinQty = promoMinQty,
                    promoNote = promoNote?.trim()?.takeIf { it.isNotEmpty() },
                    source = PriceSource.MANUAL,
                    verificationStatus = VerificationStatus.UNVERIFIED,
                    observedAt = now,
                    validUntil = null,
                    note = "Harga dimasukkan manual oleh pengguna",
                    linkedReportId = null,
                    createdAt = now,
                ),
            )
        }
    }
}
