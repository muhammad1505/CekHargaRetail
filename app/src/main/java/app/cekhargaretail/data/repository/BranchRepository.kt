package app.cekhargaretail.data.repository

import app.cekhargaretail.data.local.BranchDao
import app.cekhargaretail.data.local.BranchEntity
import app.cekhargaretail.domain.model.Retailers
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BranchRepository(
    private val branchDao: BranchDao,
    private val settingsRepository: SettingsRepository,
) {
    fun observeAll(): Flow<List<BranchEntity>> = branchDao.observeAll()

    fun observeByRetailer(retailerId: String): Flow<List<BranchEntity>> =
        branchDao.observeByRetailer(retailerId)

    suspend fun getById(id: String): BranchEntity? = withContext(Dispatchers.IO) {
        branchDao.getById(id)
    }

    suspend fun addBranch(
        retailerId: String,
        name: String,
        address: String,
        province: String,
        city: String,
        district: String,
        latitude: Double?,
        longitude: Double?,
    ): Result<BranchEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(Retailers.isValid(retailerId)) { "Toko tidak valid" }
            require(name.trim().isNotEmpty()) { "Nama cabang wajib diisi" }
            require(province.trim().isNotEmpty()) { "Provinsi wajib diisi" }
            require(city.trim().isNotEmpty()) { "Kabupaten/kota wajib diisi" }
            val now = System.currentTimeMillis()
            val branch = BranchEntity(
                id = UUID.randomUUID().toString(),
                retailerId = retailerId,
                name = name.trim(),
                address = address.trim(),
                province = province.trim(),
                city = city.trim(),
                district = district.trim(),
                latitude = latitude,
                longitude = longitude,
                isUserAdded = true,
                createdAt = now,
                updatedAt = now,
            )
            branchDao.upsert(branch)
            branch
        }
    }

    suspend fun deleteBranch(branchId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val branch = branchDao.getById(branchId)
                ?: throw IllegalArgumentException("Cabang tidak ditemukan")
            branchDao.delete(branch)
            if (settingsRepository.current().branchIdFor(branch.retailerId) == branchId) {
                settingsRepository.setBranch(branch.retailerId, null)
            }
        }
    }

    suspend fun setSelectedBranch(retailerId: String, branchId: String?) {
        settingsRepository.setBranch(retailerId, branchId)
    }
}
