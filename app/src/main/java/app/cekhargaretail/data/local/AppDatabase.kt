package app.cekhargaretail.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RetailerEntity::class,
        BranchEntity::class,
        ProductEntity::class,
        PriceObservationEntity::class,
        CartEntity::class,
        CartItemEntity::class,
        PriceReportEntity::class,
        ScanHistoryEntity::class,
        FavoriteEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun retailerDao(): RetailerDao
    abstract fun branchDao(): BranchDao
    abstract fun productDao(): ProductDao
    abstract fun priceDao(): PriceDao
    abstract fun cartDao(): CartDao
    abstract fun reportDao(): ReportDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cekharga-retail.db",
                )
                    .addCallback(seedRetailers)
                    .build()
                    .also { instance = it }
            }

        private val seedRetailers = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO retailers (id, displayName) VALUES
                    ('alfamidi', 'Alfamidi'),
                    ('indomaret', 'Indomaret')
                    """.trimIndent(),
                )
            }
        }
    }
}
