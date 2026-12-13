package app.cekhargaretail.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.RetailerEntity
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.model.AppSettings
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val clearing: Boolean = false,
    val message: String? = null,
)

class SettingsViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)
    private val clearing = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState> = combine(
        container.settingsRepository.settings,
        clearing,
        message,
    ) { settings, clearing, message ->
        SettingsUiState(settings, clearing, message)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { container.settingsRepository.setThemeMode(mode) }
    }

    fun setFreshness(hours: Int, warningDays: Int) {
        viewModelScope.launch {
            container.settingsRepository.setFreshness(hours, warningDays)
        }
    }

    fun setSound(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setSoundEnabled(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setContinuous(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setContinuousScan(enabled) }
    }

    fun setMember(retailerId: String, enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setMember(retailerId, enabled)
        }
    }

    fun clearScanHistory() {
        viewModelScope.launch {
            runCatching { container.historyRepository.clearScans() }
                .onSuccess { message.value = "Riwayat scan dihapus" }
                .onFailure { message.value = it.message ?: "Gagal menghapus riwayat" }
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            clearing.value = true
            runCatching {
                withContext(Dispatchers.IO) {
                    container.database.clearAllTables()
                    container.database.retailerDao().upsertAll(
                        Retailers.all.map { RetailerEntity(it.id, it.displayName) },
                    )
                    container.photoStore.clearAll()
                    container.settingsRepository.clear()
                }
            }.onSuccess {
                message.value = "Semua data lokal dihapus"
            }.onFailure {
                message.value = it.message ?: "Gagal menghapus data lokal"
            }
            clearing.value = false
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
