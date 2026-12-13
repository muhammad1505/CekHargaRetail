package app.cekhargaretail.data.repository

import app.cekhargaretail.data.local.ScanHistoryDao
import app.cekhargaretail.data.local.ScanHistoryEntity
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class HistoryRepository(
    private val scanHistoryDao: ScanHistoryDao,
) {
    fun observeRecentScans(limit: Int = 50): Flow<List<ScanHistoryEntity>> =
        scanHistoryDao.observeRecent(limit)

    fun searchScans(query: String): Flow<List<ScanHistoryEntity>> {
        val normalized = query.trim()
        return if (normalized.isEmpty()) {
            scanHistoryDao.observeRecent(100)
        } else {
            scanHistoryDao.search(normalized)
        }
    }

    suspend fun recordScan(barcode: String, productName: String?, retailerId: String?) =
        withContext(Dispatchers.IO) {
            scanHistoryDao.insert(
                ScanHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    barcode = barcode,
                    productName = productName,
                    retailerId = retailerId,
                    scannedAt = System.currentTimeMillis(),
                ),
            )
        }

    suspend fun deleteScan(id: String) = withContext(Dispatchers.IO) {
        scanHistoryDao.delete(id)
    }

    suspend fun clearScans() = withContext(Dispatchers.IO) {
        scanHistoryDao.deleteAll()
    }
}
