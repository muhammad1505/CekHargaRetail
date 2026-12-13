package app.cekhargaretail.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.VerificationStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface RetailerDao {
    @Query("SELECT * FROM retailers ORDER BY displayName")
    fun observeAll(): Flow<List<RetailerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(retailers: List<RetailerEntity>)
}

@Dao
interface BranchDao {
    @Query("SELECT * FROM branches ORDER BY province, city, name COLLATE NOCASE")
    fun observeAll(): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches WHERE retailerId = :retailerId ORDER BY name COLLATE NOCASE")
    fun observeByRetailer(retailerId: String): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches WHERE id = :id")
    suspend fun getById(id: String): BranchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(branch: BranchEntity)

    @Delete
    suspend fun delete(branch: BranchEntity)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    fun observeByBarcode(barcode: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE barcode IN (:barcodes)")
    suspend fun getByBarcodes(barcodes: List<String>): List<ProductEntity>

    @Query(
        """
        SELECT * FROM products
        WHERE name LIKE '%' || :query || '%'
           OR IFNULL(brand, '') LIKE '%' || :query || '%'
           OR barcode LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC
        LIMIT 50
        """,
    )
    fun search(query: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(product: ProductEntity)

    @Query(
        """
        SELECT * FROM products
        WHERE source = 'OPEN_FOOD_FACTS' AND updatedAt < :cutoff
        ORDER BY updatedAt ASC
        LIMIT :limit
        """,
    )
    suspend fun staleOpenFoodFacts(cutoff: Long, limit: Int): List<ProductEntity>

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface PriceDao {
    @Query(
        "SELECT * FROM price_observations WHERE barcode = :barcode ORDER BY observedAt DESC",
    )
    fun observeForBarcode(barcode: String): Flow<List<PriceObservationEntity>>

    @Query(
        "SELECT * FROM price_observations WHERE barcode IN (:barcodes) ORDER BY observedAt DESC",
    )
    fun observeForBarcodes(barcodes: List<String>): Flow<List<PriceObservationEntity>>

    @Query("SELECT COUNT(*) FROM price_observations")
    fun observeCount(): Flow<Int>

    @Query("SELECT MAX(observedAt) FROM price_observations")
    fun observeLastObservedAt(): Flow<Long?>

    @Query(
        """
        SELECT COUNT(*) FROM price_observations
        WHERE observedAt > :since
        """,
    )
    suspend fun countSince(since: Long): Int

    @Query(
        """
        SELECT COUNT(*) FROM price_observations
        WHERE barcode = :barcode
          AND retailerId = :retailerId
          AND IFNULL(branchId, '') = IFNULL(:branchId, '')
          AND IFNULL(normalPrice, -1) = IFNULL(:normalPrice, -1)
          AND IFNULL(promoPrice, -1) = IFNULL(:promoPrice, -1)
          AND observedAt > :since
        """,
    )
    suspend fun countSimilar(
        barcode: String,
        retailerId: String,
        branchId: String?,
        normalPrice: Long?,
        promoPrice: Long?,
        since: Long,
    ): Int

    @Insert
    suspend fun insert(observation: PriceObservationEntity)

    @Query(
        "UPDATE price_observations SET verificationStatus = :status WHERE linkedReportId = :reportId",
    )
    suspend fun updateVerificationByReport(reportId: String, status: VerificationStatus)

    @Query("DELETE FROM price_observations WHERE linkedReportId = :reportId")
    suspend fun deleteByReportId(reportId: String)

    @Query("DELETE FROM price_observations")
    suspend fun deleteAll()
}

@Dao
interface CartDao {
    @Query("SELECT * FROM carts WHERE status = 'ACTIVE' ORDER BY createdAt DESC LIMIT 1")
    fun observeActive(): Flow<CartEntity?>

    @Query("SELECT * FROM carts WHERE status = 'ACTIVE' ORDER BY createdAt DESC LIMIT 1")
    suspend fun getActive(): CartEntity?

    @Query("SELECT * FROM carts WHERE id = :cartId")
    fun observeCart(cartId: String): Flow<CartEntity?>

    @Query("SELECT * FROM carts WHERE id = :cartId")
    suspend fun getCart(cartId: String): CartEntity?

    @Query("SELECT * FROM carts WHERE status = 'SAVED' ORDER BY updatedAt DESC")
    fun observeSaved(): Flow<List<CartEntity>>

    @Insert
    suspend fun insertCart(cart: CartEntity)

    @Update
    suspend fun updateCart(cart: CartEntity)

    @Query("DELETE FROM carts WHERE id = :cartId")
    suspend fun deleteCart(cartId: String)

    @Query("SELECT * FROM cart_items WHERE cartId = :cartId ORDER BY addedAt ASC")
    fun observeItems(cartId: String): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE cartId = :cartId ORDER BY addedAt ASC")
    suspend fun getItems(cartId: String): List<CartItemEntity>

    @Query("SELECT * FROM cart_items WHERE cartId = :cartId AND barcode = :barcode LIMIT 1")
    suspend fun getItem(cartId: String, barcode: String): CartItemEntity?

    @Query("SELECT * FROM cart_items WHERE id = :itemId LIMIT 1")
    suspend fun getItemById(itemId: String): CartItemEntity?

    @Insert
    suspend fun insertItem(item: CartItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<CartItemEntity>)

    @Update
    suspend fun updateItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: String)

    @Query("DELETE FROM cart_items WHERE cartId = :cartId")
    suspend fun deleteItems(cartId: String)

    @Query("SELECT COUNT(*) FROM cart_items WHERE cartId = :cartId")
    suspend fun countItems(cartId: String): Int
}

@Dao
interface ReportDao {
    @Query("SELECT * FROM price_reports ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PriceReportEntity>>

    @Query("SELECT * FROM price_reports ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PriceReportEntity>>

    @Query("SELECT COUNT(*) FROM price_reports")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM price_reports WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PriceReportEntity?

    @Query("SELECT COUNT(*) FROM price_reports WHERE createdAt > :since")
    suspend fun countCreatedSince(since: Long): Int

    @Query(
        """
        SELECT COUNT(*) FROM price_reports
        WHERE barcode = :barcode
          AND retailerId = :retailerId
          AND kind = :kind
          AND IFNULL(shelfPrice, -1) = IFNULL(:shelfPrice, -1)
          AND IFNULL(checkoutPrice, -1) = IFNULL(:checkoutPrice, -1)
          AND createdAt > :since
        """,
    )
    suspend fun countSimilar(
        barcode: String,
        retailerId: String,
        kind: ReportKind,
        shelfPrice: Long?,
        checkoutPrice: Long?,
        since: Long,
    ): Int

    @Insert
    suspend fun insert(report: PriceReportEntity)

    @Query("UPDATE price_reports SET verificationStatus = :status WHERE id = :id")
    suspend fun updateVerification(id: String, status: VerificationStatus)

    @Query("DELETE FROM price_reports WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM price_reports")
    suspend fun deleteAll()
}

@Dao
interface ScanHistoryDao {
    @Query("SELECT * FROM scan_history ORDER BY scannedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ScanHistoryEntity>>

    @Query(
        """
        SELECT * FROM scan_history
        WHERE barcode LIKE '%' || :query || '%'
           OR IFNULL(productName, '') LIKE '%' || :query || '%'
        ORDER BY scannedAt DESC
        LIMIT 100
        """,
    )
    fun search(query: String): Flow<List<ScanHistoryEntity>>

    @Insert
    suspend fun insert(scan: ScanHistoryEntity)

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM scan_history")
    suspend fun deleteAll()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE barcode = :barcode)")
    fun observeIsFavorite(barcode: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE barcode = :barcode)")
    suspend fun isFavorite(barcode: String): Boolean

    @Query(
        """
        SELECT products.* FROM products
        INNER JOIN favorites ON favorites.barcode = products.barcode
        ORDER BY favorites.addedAt DESC
        """,
    )
    fun observeFavoriteProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE barcode = :barcode")
    suspend fun delete(barcode: String)
}
