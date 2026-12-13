package app.cekhargaretail.di

import android.content.Context
import app.cekhargaretail.data.NetworkMonitor
import app.cekhargaretail.data.PhotoStore
import app.cekhargaretail.data.local.AppDatabase
import app.cekhargaretail.data.remote.OpenFoodFactsApi
import app.cekhargaretail.data.repository.BranchRepository
import app.cekhargaretail.data.repository.CartRepository
import app.cekhargaretail.data.repository.FavoriteRepository
import app.cekhargaretail.data.repository.HistoryRepository
import app.cekhargaretail.data.repository.PriceRepository
import app.cekhargaretail.data.repository.ProductRepository
import app.cekhargaretail.data.repository.ReportRepository
import app.cekhargaretail.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.get(applicationContext)
    val settingsRepository = SettingsRepository(applicationContext)
    val networkMonitor = NetworkMonitor(applicationContext)
    val photoStore = PhotoStore(applicationContext)

    private val openFoodFactsApi = OpenFoodFactsApi.create()

    val productRepository = ProductRepository(
        productDao = database.productDao(),
        api = openFoodFactsApi,
        photoStore = photoStore,
    )
    val priceRepository = PriceRepository(database.priceDao())
    val favoriteRepository = FavoriteRepository(database.favoriteDao())
    val historyRepository = HistoryRepository(database.scanHistoryDao())
    val branchRepository = BranchRepository(database.branchDao(), settingsRepository)
    val cartRepository = CartRepository(
        db = database,
        cartDao = database.cartDao(),
        priceDao = database.priceDao(),
        settingsRepository = settingsRepository,
    )
    val reportRepository = ReportRepository(
        db = database,
        reportDao = database.reportDao(),
        priceDao = database.priceDao(),
        photoStore = photoStore,
    )

    init {
        appScope.launch { cartRepository.ensureActiveCart() }
    }

    fun destroy() {
        // App scope lives for the process lifetime; this hook documents intent
        // if the container is replaced during a future process-level refactor.
    }
}
