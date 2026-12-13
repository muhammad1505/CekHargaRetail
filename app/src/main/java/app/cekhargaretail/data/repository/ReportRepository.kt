package app.cekhargaretail.data.repository

import android.net.Uri
import androidx.room.withTransaction
import app.cekhargaretail.data.PhotoStore
import app.cekhargaretail.data.local.AppDatabase
import app.cekhargaretail.data.local.PriceDao
import app.cekhargaretail.data.local.PriceObservationEntity
import app.cekhargaretail.data.local.PriceReportEntity
import app.cekhargaretail.data.local.ReportDao
import app.cekhargaretail.domain.ReportPolicy
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.SyncStatus
import app.cekhargaretail.domain.model.VerificationStatus
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class SubmitReportCommand(
    val barcode: String,
    val productName: String?,
    val retailerId: String,
    val branchId: String?,
    val branchName: String?,
    val kind: ReportKind,
    val shelfPrice: Long?,
    val checkoutPrice: Long?,
    val promoPrice: Long?,
    val note: String?,
    val evidenceUri: Uri?,
    val reportedAt: Long,
)

class ReportRepository(
    private val db: AppDatabase,
    private val reportDao: ReportDao,
    private val priceDao: PriceDao,
    private val photoStore: PhotoStore,
) {
    fun observeReports(): Flow<List<PriceReportEntity>> = reportDao.observeAll()

    fun observeRecentReports(limit: Int = 5): Flow<List<PriceReportEntity>> =
        reportDao.observeRecent(limit)

    fun observeCount(): Flow<Int> = reportDao.observeCount()

    /**
     * User reports are stored locally and marked LOCAL_ONLY because there is no
     * public backend that can legally accept them. They are never presented as
     * official or verified retailer data.
     */
    suspend fun submitReport(command: SubmitReportCommand): Result<PriceReportEntity> =
        withContext(Dispatchers.IO) {
            var evidencePath: String? = null
            try {
                require(Retailers.isValid(command.retailerId)) { "Toko tidak valid" }
                require(command.barcode.isNotBlank()) { "Barcode tidak valid" }
                require(command.reportedAt > 0L) { "Waktu pengecekan tidak valid" }
                val validation = ReportPolicy.validate(
                    command.kind,
                    command.shelfPrice,
                    command.checkoutPrice,
                    command.promoPrice,
                )
                if (!validation.isValid) {
                    throw IllegalArgumentException(validation.errors.joinToString("\n"))
                }

                val now = System.currentTimeMillis()
                val duplicated = reportDao.countSimilar(
                    barcode = command.barcode,
                    retailerId = command.retailerId,
                    kind = command.kind,
                    shelfPrice = command.shelfPrice,
                    checkoutPrice = command.checkoutPrice,
                    since = now - ReportPolicy.DUPLICATE_WINDOW_MS,
                )
                if (ReportPolicy.isDuplicate(duplicated)) {
                    throw IllegalStateException(
                        "Laporan serupa baru saja dikirim. Ubah data atau tunggu beberapa jam.",
                    )
                }
                val lastHour = reportDao.countCreatedSince(now - 60L * 60L * 1000L)
                val today = reportDao.countCreatedSince(now - 24L * 60L * 60L * 1000L)
                if (ReportPolicy.isRateLimited(lastHour, today)) {
                    throw IllegalStateException(
                        "Batas pengiriman laporan tercapai. Coba lagi nanti.",
                    )
                }

                if (command.evidenceUri != null) {
                    evidencePath = photoStore.copyToPhotos(
                        command.evidenceUri,
                        "evidence_${command.barcode}",
                    )
                    if (evidencePath == null) {
                        throw IllegalStateException("Foto bukti tidak dapat disimpan")
                    }
                }

                val reportId = UUID.randomUUID().toString()
                val observationId = UUID.randomUUID().toString()
                val observedPrice = command.shelfPrice ?: command.checkoutPrice
                val report = PriceReportEntity(
                    id = reportId,
                    barcode = command.barcode,
                    productName = command.productName,
                    retailerId = command.retailerId,
                    branchId = command.branchId,
                    branchName = command.branchName?.trim()?.takeIf { it.isNotEmpty() },
                    kind = command.kind,
                    shelfPrice = command.shelfPrice,
                    checkoutPrice = command.checkoutPrice,
                    promoPrice = command.promoPrice,
                    note = command.note?.trim()?.takeIf { it.isNotEmpty() },
                    evidencePath = evidencePath,
                    reportedAt = command.reportedAt,
                    verificationStatus = VerificationStatus.UNVERIFIED,
                    syncStatus = SyncStatus.LOCAL_ONLY,
                    linkedObservationId = observationId,
                    createdAt = now,
                )
                val observation = PriceObservationEntity(
                    id = observationId,
                    barcode = command.barcode,
                    retailerId = command.retailerId,
                    branchId = command.branchId,
                    normalPrice = observedPrice,
                    promoPrice = command.promoPrice,
                    memberPrice = null,
                    promoMinQty = 1,
                    promoNote = if (command.kind == ReportKind.PRICE) {
                        command.note?.trim()?.takeIf { it.isNotEmpty() }
                    } else {
                        null
                    },
                    source = PriceSource.USER_REPORT,
                    verificationStatus = VerificationStatus.UNVERIFIED,
                    observedAt = command.reportedAt,
                    validUntil = null,
                    note = "Laporan pengguna: ${command.note?.trim().orEmpty()}".trim(),
                    linkedReportId = reportId,
                    createdAt = now,
                )
                db.withTransaction {
                    reportDao.insert(report)
                    priceDao.insert(observation)
                }
                Result.success(report)
            } catch (exception: Exception) {
                photoStore.delete(evidencePath)
                Result.failure(exception)
            }
        }

    suspend fun confirmReport(reportId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            db.withTransaction {
                val report = reportDao.getById(reportId)
                    ?: throw IllegalArgumentException("Laporan tidak ditemukan")
                if (report.verificationStatus == VerificationStatus.OFFICIAL_VERIFIED) {
                    throw IllegalStateException("Data resmi tidak dapat diubah dari laporan pengguna")
                }
                reportDao.updateVerification(reportId, VerificationStatus.USER_CONFIRMED)
                priceDao.updateVerificationByReport(
                    reportId,
                    VerificationStatus.USER_CONFIRMED,
                )
            }
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> = withContext(Dispatchers.IO) {
        var evidencePath: String? = null
        runCatching {
            val report = reportDao.getById(reportId)
            evidencePath = report?.evidencePath
            db.withTransaction {
                priceDao.deleteByReportId(reportId)
                reportDao.delete(reportId)
            }
        }.onSuccess {
            photoStore.delete(evidencePath)
        }
    }
}
