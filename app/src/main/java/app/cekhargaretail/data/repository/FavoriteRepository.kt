package app.cekhargaretail.data.repository

import app.cekhargaretail.data.local.FavoriteDao
import app.cekhargaretail.data.local.FavoriteEntity
import app.cekhargaretail.data.local.ProductEntity
import app.cekhargaretail.data.toDomain
import app.cekhargaretail.domain.model.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class FavoriteRepository(
    private val favoriteDao: FavoriteDao,
) {
    fun observeFavoriteProducts(): Flow<List<Product>> =
        favoriteDao.observeFavoriteProducts().map { list -> list.map(ProductEntity::toDomain) }

    fun observeIsFavorite(barcode: String): Flow<Boolean> =
        favoriteDao.observeIsFavorite(barcode)

    suspend fun toggle(barcode: String): Boolean = withContext(Dispatchers.IO) {
        if (favoriteDao.isFavorite(barcode)) {
            favoriteDao.delete(barcode)
            false
        } else {
            favoriteDao.insert(FavoriteEntity(barcode, System.currentTimeMillis()))
            true
        }
    }
}
