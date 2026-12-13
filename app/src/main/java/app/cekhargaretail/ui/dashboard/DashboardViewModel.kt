@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package app.cekhargaretail.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.PriceReportEntity
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.model.AppSettings
import app.cekhargaretail.domain.model.Product
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardStats(
    val productCount: Int = 0,
    val priceCount: Int = 0,
    val reportCount: Int = 0,
    val lastObservedAt: Long? = null,
)

data class DashboardSearch(
    val query: String = "",
    val localResults: List<Product> = emptyList(),
    val remoteResults: List<Product> = emptyList(),
    val searching: Boolean = false,
    val remoteSearched: Boolean = false,
    val error: String? = null,
) {
    val results: List<Product>
        get() = (localResults + remoteResults).distinctBy { it.barcode }
}

data class DashboardUiState(
    val stats: DashboardStats = DashboardStats(),
    val settings: AppSettings = AppSettings(),
    val online: Boolean = true,
    val recentProducts: List<Product> = emptyList(),
    val recentReports: List<PriceReportEntity> = emptyList(),
    val search: DashboardSearch = DashboardSearch(),
)

private data class DashboardContent(
    val stats: DashboardStats,
    val settings: AppSettings,
    val online: Boolean,
    val recentProducts: List<Product>,
    val recentReports: List<PriceReportEntity>,
)

class DashboardViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val remoteResults = MutableStateFlow<List<Product>>(emptyList())
    private val searching = MutableStateFlow(false)
    private val remoteSearched = MutableStateFlow(false)
    private val searchError = MutableStateFlow<String?>(null)
    private var searchJob: Job? = null

    private val localResults = query.flatMapLatest { value ->
        val normalized = value.trim()
        if (normalized.length < 2) {
            flowOf(emptyList())
        } else {
            container.productRepository.searchLocal(normalized)
        }
    }

    private val stats = combine(
        container.productRepository.observeCount(),
        container.priceRepository.observeCount(),
        container.reportRepository.observeCount(),
        container.priceRepository.observeLastObservedAt(),
    ) { products, prices, reports, lastObserved ->
        DashboardStats(products, prices, reports, lastObserved)
    }

    private val content = combine(
        stats,
        container.settingsRepository.settings,
        container.networkMonitor.isOnline,
        container.productRepository.observeRecentProducts(),
        container.reportRepository.observeRecentReports(5),
    ) { stats, settings, online, products, reports ->
        DashboardContent(stats, settings, online, products, reports)
    }

    private val remoteSearchState = combine(
        remoteResults,
        searching,
        remoteSearched,
        searchError,
    ) { remote, isSearching, wasSearched, error ->
        RemoteSearch(remote, isSearching, wasSearched, error)
    }

    private val searchState = combine(
        query,
        localResults,
        remoteSearchState,
    ) { value, local, remote ->
        DashboardSearch(
            query = value,
            localResults = local,
            remoteResults = remote.results,
            searching = remote.searching,
            remoteSearched = remote.searched,
            error = remote.error,
        )
    }

    val state: StateFlow<DashboardUiState> = combine(
        content,
        searchState,
    ) { content, search ->
        DashboardUiState(
            stats = content.stats,
            settings = content.settings,
            online = content.online,
            recentProducts = content.recentProducts,
            recentReports = content.recentReports,
            search = search,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    fun updateQuery(value: String) {
        query.value = value
        searchJob?.cancel()
        remoteResults.value = emptyList()
        remoteSearched.value = false
        searching.value = false
        searchError.value = null
    }

    fun searchRemote() {
        val value = query.value.trim()
        if (value.length < 2) {
            searchError.value = "Kata pencarian minimal 2 huruf"
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searching.value = true
            searchError.value = null
            val result = container.productRepository.searchRemote(value)
            if (query.value.trim() != value) return@launch
            searching.value = false
            remoteSearched.value = true
            result.fold(
                onSuccess = { remoteResults.value = it },
                onFailure = {
                    remoteResults.value = emptyList()
                    searchError.value = it.message
                        ?: "Pencarian online gagal. Periksa koneksi internet."
                },
            )
        }
    }

    private data class RemoteSearch(
        val results: List<Product>,
        val searching: Boolean,
        val searched: Boolean,
        val error: String?,
    )
}
