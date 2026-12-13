package app.cekhargaretail.domain.model

data class Retailer(
    val id: String,
    val displayName: String,
)

object Retailers {
    const val ALFAMIDI = "alfamidi"
    const val INDOMARET = "indomaret"

    val all: List<Retailer> = listOf(
        Retailer(ALFAMIDI, "Alfamidi"),
        Retailer(INDOMARET, "Indomaret"),
    )

    fun displayName(id: String): String =
        all.firstOrNull { it.id == id }?.displayName ?: "Toko"

    fun isValid(id: String): Boolean = all.any { it.id == id }
}

enum class ProductSource {
    OPEN_FOOD_FACTS,
    USER,
}

enum class VerificationStatus {
    UNVERIFIED,
    USER_CONFIRMED,
    COMMUNITY_CONFIRMED,
    OFFICIAL_VERIFIED,
}

enum class PriceSource {
    OFFICIAL,
    PUBLIC_CATALOG,
    USER_REPORT,
    MANUAL,
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ReportKind {
    PRICE,
    DIFFERENCE,
}

enum class SyncStatus {
    LOCAL_ONLY,
    PENDING,
    SYNCED,
}

enum class CartStatus {
    ACTIVE,
    SAVED,
}

enum class PriceFreshness {
    TERBARU,
    PERLU_DIPERIKSA,
    KEDALUWARSA,
    BELUM_TERSEDIA,
}

enum class AppliedPrice {
    NORMAL,
    PROMO,
    MEMBER,
    MANUAL,
    UNKNOWN,
}

data class Product(
    val barcode: String,
    val name: String,
    val brand: String?,
    val category: String?,
    val variant: String?,
    val size: String?,
    val imageUrl: String?,
    val localImagePath: String?,
    val verificationStatus: VerificationStatus,
    val source: ProductSource,
    val createdAt: Long,
    val updatedAt: Long,
)

data class PriceCandidate(
    val id: String,
    val barcode: String,
    val retailerId: String,
    val branchId: String?,
    val normalPrice: Long?,
    val promoPrice: Long?,
    val memberPrice: Long?,
    val promoMinQty: Int,
    val promoNote: String?,
    val source: PriceSource,
    val verification: VerificationStatus,
    val observedAt: Long,
    val validUntil: Long?,
    val note: String?,
    val linkedReportId: String?,
) {
    val hasAnyPrice: Boolean
        get() = normalPrice != null || promoPrice != null || memberPrice != null
}

data class AppSettings(
    val preferredRetailerId: String = Retailers.ALFAMIDI,
    val branchIds: Map<String, String> = emptyMap(),
    val freshnessHours: Int = 24,
    val warningDays: Int = 7,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val continuousScan: Boolean = false,
    val memberAlfamidi: Boolean = false,
    val memberIndomaret: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastProductSyncAt: Long? = null,
    val profileName: String = "",
) {
    fun branchIdFor(retailerId: String): String? = branchIds[retailerId]

    fun isMember(retailerId: String): Boolean = when (retailerId) {
        Retailers.ALFAMIDI -> memberAlfamidi
        Retailers.INDOMARET -> memberIndomaret
        else -> false
    }
}

sealed interface ProductLookup {
    data class Found(val product: Product) : ProductLookup
    data class NotFound(val barcode: String) : ProductLookup
    data class Error(val barcode: String, val message: String) : ProductLookup
}
