@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package app.cekhargaretail.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.PriceReportEntity
import app.cekhargaretail.data.local.ScanHistoryEntity
import app.cekhargaretail.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val scans: List<ScanHistoryEntity> = emptyList(),
    val reports: List<PriceReportEntity> = emptyList(),
    val query: String = "",
    val online: Boolean = true,
    val message: String? = null,
)

class HistoryViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val message = MutableStateFlow<String?>(null)

    private val scans = query.flatMapLatest { container.historyRepository.searchScans(it) }

    val state: StateFlow<HistoryUiState> = combine(
        scans,
        container.reportRepository.observeReports(),
        query,
        container.networkMonitor.isOnline,
        message,
    ) { scans, reports, query, online, message ->
        HistoryUiState(
            scans = scans,
            reports = reports,
            query = query,
            online = online,
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun deleteScan(id: String) {
        viewModelScope.launch {
            runCatching { container.historyRepository.deleteScan(id) }
                .onFailure { message.value = it.message ?: "Gagal menghapus riwayat" }
        }
    }

    fun clearScans() {
        viewModelScope.launch {
            runCatching { container.historyRepository.clearScans() }
                .onSuccess { message.value = "Riwayat scan dihapus" }
                .onFailure { message.value = it.message ?: "Gagal menghapus riwayat" }
        }
    }

    fun confirmReport(reportId: String) {
        viewModelScope.launch {
            container.reportRepository.confirmReport(reportId)
                .onSuccess { message.value = "Laporan ditandai dikonfirmasi pengirim" }
                .onFailure { message.value = it.message ?: "Gagal mengonfirmasi laporan" }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            container.reportRepository.deleteReport(reportId)
                .onSuccess { message.value = "Laporan dihapus" }
                .onFailure { message.value = it.message ?: "Gagal menghapus laporan" }
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
