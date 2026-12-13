package app.cekhargaretail.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.cekhargaretail.domain.model.CartStatus
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.ProductSource
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.SyncStatus
import app.cekhargaretail.domain.model.VerificationStatus

@Entity(tableName = "retailers")
data class RetailerEntity(
    @PrimaryKey val id: String,
    val displayName: String,
)

@Entity(tableName = "branches", indices = [Index("retailerId")])
data class BranchEntity(
    @PrimaryKey val id: String,
    val retailerId: String,
    val name: String,
    val address: String,
    val province: String,
    val city: String,
    val district: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isUserAdded: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "products", indices = [Index("name"), Index("brand")])
data class ProductEntity(
    @PrimaryKey val barcode: String,
    val name: String,
    val brand: String? = null,
    val category: String? = null,
    val variant: String? = null,
    val size: String? = null,
    val imageUrl: String? = null,
    val localImagePath: String? = null,
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    val source: ProductSource = ProductSource.USER,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "price_observations",
    indices = [Index("barcode"), Index("retailerId"), Index("branchId"), Index("observedAt"), Index("linkedReportId")],
)
data class PriceObservationEntity(
    @PrimaryKey val id: String,
    val barcode: String,
    val retailerId: String,
    val branchId: String?,
    val normalPrice: Long?,
    val promoPrice: Long?,
    val memberPrice: Long?,
    val promoMinQty: Int = 1,
    val promoNote: String? = null,
    val source: PriceSource,
    val verificationStatus: VerificationStatus,
    val observedAt: Long,
    val validUntil: Long? = null,
    val note: String? = null,
    val linkedReportId: String? = null,
    val createdAt: Long,
)

@Entity(tableName = "carts", indices = [Index("status")])
data class CartEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val retailerId: String,
    val status: CartStatus,
    val title: String? = null,
    val updatedAt: Long,
)

@Entity(
    tableName = "cart_items",
    indices = [
        Index("cartId"),
        Index(value = ["cartId", "barcode"], unique = true),
    ],
)
data class CartItemEntity(
    @PrimaryKey val id: String,
    val cartId: String,
    val barcode: String,
    val productName: String,
    val imageUrl: String? = null,
    val localImagePath: String? = null,
    val size: String? = null,
    val quantity: Int,
    val unitPrice: Long? = null,
    val promoPrice: Long? = null,
    val memberPrice: Long? = null,
    val promoMinQty: Int = 1,
    val promoNote: String? = null,
    val priceRetailerId: String? = null,
    val priceSource: PriceSource? = null,
    val priceVerification: VerificationStatus? = null,
    val priceObservedAt: Long? = null,
    val validUntil: Long? = null,
    val manualUnitPrice: Long? = null,
    val manualPriceRetailerId: String? = null,
    val addedAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "price_reports",
    indices = [Index("barcode"), Index("reportedAt"), Index("createdAt")],
)
data class PriceReportEntity(
    @PrimaryKey val id: String,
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
    val evidencePath: String?,
    val reportedAt: Long,
    val verificationStatus: VerificationStatus,
    val syncStatus: SyncStatus,
    val linkedObservationId: String?,
    val createdAt: Long,
)

@Entity(tableName = "scan_history", indices = [Index("scannedAt")])
data class ScanHistoryEntity(
    @PrimaryKey val id: String,
    val barcode: String,
    val productName: String?,
    val retailerId: String?,
    val scannedAt: Long,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val barcode: String,
    val addedAt: Long,
)
