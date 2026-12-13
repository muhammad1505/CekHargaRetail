package app.cekhargaretail.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountUiState(
    val settings: AppSettings = AppSettings(),
    val message: String? = null,
)

class AccountViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<AccountUiState> = combine(
        container.settingsRepository.settings,
        message,
    ) { settings, message ->
        AccountUiState(settings = settings, message = message)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountUiState(),
    )

    fun saveName(name: String) {
        viewModelScope.launch {
            container.settingsRepository.setProfileName(name)
            message.value = if (name.isBlank()) {
                "Nama profil lokal dihapus"
            } else {
                "Nama profil disimpan di perangkat ini"
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
