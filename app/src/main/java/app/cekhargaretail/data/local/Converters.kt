package app.cekhargaretail.data.local

import androidx.room.TypeConverter
import app.cekhargaretail.domain.model.CartStatus
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.ProductSource
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.SyncStatus
import app.cekhargaretail.domain.model.VerificationStatus

class Converters {
    @TypeConverter
    fun fromProductSource(value: ProductSource): String = value.name

    @TypeConverter
    fun toProductSource(value: String): ProductSource =
        runCatching { ProductSource.valueOf(value) }.getOrDefault(ProductSource.USER)

    @TypeConverter
    fun fromVerificationStatus(value: VerificationStatus): String = value.name

    @TypeConverter
    fun toVerificationStatus(value: String): VerificationStatus =
        runCatching { VerificationStatus.valueOf(value) }
            .getOrDefault(VerificationStatus.UNVERIFIED)

    @TypeConverter
    fun fromPriceSource(value: PriceSource): String = value.name

    @TypeConverter
    fun toPriceSource(value: String): PriceSource =
        runCatching { PriceSource.valueOf(value) }.getOrDefault(PriceSource.MANUAL)

    @TypeConverter
    fun fromReportKind(value: ReportKind): String = value.name

    @TypeConverter
    fun toReportKind(value: String): ReportKind =
        runCatching { ReportKind.valueOf(value) }.getOrDefault(ReportKind.PRICE)

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus =
        runCatching { SyncStatus.valueOf(value) }.getOrDefault(SyncStatus.LOCAL_ONLY)

    @TypeConverter
    fun fromCartStatus(value: CartStatus): String = value.name

    @TypeConverter
    fun toCartStatus(value: String): CartStatus =
        runCatching { CartStatus.valueOf(value) }.getOrDefault(CartStatus.ACTIVE)
}
