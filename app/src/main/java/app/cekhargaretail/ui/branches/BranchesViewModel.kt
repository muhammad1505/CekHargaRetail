@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package app.cekhargaretail.ui.branches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.BranchEntity
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.Provinces
import app.cekhargaretail.domain.model.Retailers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BranchesUiState(
    val retailerId: String = Retailers.ALFAMIDI,
    val branches: List<BranchEntity> = emptyList(),
    val selectedBranchId: String? = null,
    val online: Boolean = true,
    val message: String? = null,
)

class BranchesViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val retailerId = MutableStateFlow(Retailers.ALFAMIDI)
    private val message = MutableStateFlow<String?>(null)
    private val _adding = MutableStateFlow(false)
    val adding: StateFlow<Boolean> = _adding.asStateFlow()
    private val _addError = MutableStateFlow<String?>(null)
    val addError: StateFlow<String?> = _addError.asStateFlow()

    private val branches = retailerId.flatMapLatest {
        container.branchRepository.observeByRetailer(it)
    }

    val state: StateFlow<BranchesUiState> = combine(
        branches,
        container.settingsRepository.settings,
        retailerId,
        container.networkMonitor.isOnline,
        message,
    ) { branches, settings, retailerId, online, message ->
        BranchesUiState(
            retailerId = retailerId,
            branches = branches,
            selectedBranchId = settings.branchIdFor(retailerId),
            online = online,
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BranchesUiState(),
    )

    fun selectRetailer(id: String) {
        if (Retailers.isValid(id)) retailerId.value = id
    }

    fun selectBranch(branchId: String?) {
        viewModelScope.launch {
            container.branchRepository.setSelectedBranch(retailerId.value, branchId)
            message.value = if (branchId == null) {
                "Filter cabang dihapus"
            } else {
                "Cabang dipilih untuk ${Retailers.displayName(retailerId.value)}"
            }
        }
    }

    fun addBranch(
        name: String,
        address: String,
        province: String,
        city: String,
        district: String,
        latitudeText: String,
        longitudeText: String,
        onAdded: () -> Unit,
    ) {
        val latitude = latitudeText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val longitude = longitudeText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if (latitudeText.isNotBlank() && (latitude == null || latitude !in -90.0..90.0)) {
            _addError.value = "Latitude harus angka -90 sampai 90"
            return
        }
        if (longitudeText.isNotBlank() && (longitude == null || longitude !in -180.0..180.0)) {
            _addError.value = "Longitude harus angka -180 sampai 180"
            return
        }
        viewModelScope.launch {
            _adding.value = true
            _addError.value = null
            container.branchRepository.addBranch(
                retailerId = retailerId.value,
                name = name,
                address = address,
                province = province,
                city = city,
                district = district,
                latitude = latitude,
                longitude = longitude,
            ).onSuccess {
                _adding.value = false
                _addError.value = null
                message.value = "Cabang ${Retailers.displayName(retailerId.value)} ditambahkan"
                onAdded()
            }.onFailure {
                _adding.value = false
                _addError.value = it.message ?: "Gagal menambah cabang"
            }
        }
    }

    fun clearAddError() {
        _addError.value = null
    }

    fun deleteBranch(branchId: String) {
        viewModelScope.launch {
            container.branchRepository.deleteBranch(branchId)
                .onSuccess { message.value = "Cabang dihapus" }
                .onFailure { message.value = it.message ?: "Gagal menghapus cabang" }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    val provinces: List<String> = Provinces.all
}
