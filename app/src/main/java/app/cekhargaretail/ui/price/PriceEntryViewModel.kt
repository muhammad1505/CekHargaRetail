@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package app.cekhargaretail.ui.price

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.BranchEntity
import app.cekhargaretail.data.repository.SubmitReportCommand
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.OfficialSources
import app.cekhargaretail.domain.ReportPolicy
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.Retailers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PriceEntryUiState(
    val barcode: String,
    val productName: String? = null,
    val retailerId: String = Retailers.ALFAMIDI,
    val branches: List<BranchEntity> = emptyList(),
    val branchId: String? = null,
    val kind: ReportKind = ReportKind.PRICE,
    val shelfPrice: String = "",
    val checkoutPrice: String = "",
    val promoPrice: String = "",
    val note: String = "",
    val evidenceUri: Uri? = null,
    val sourceUrl: String? = null,
    val saving: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
    val savedDifference: Long? = null,
    val officialUrl: String = "",
) {
    val branchName: String?
        get() = branches.firstOrNull { it.id == branchId }?.name
}

class PriceEntryViewModel(
    private val container: AppContainer,
    barcode: String,
    initialRetailerId: String,
    initialKind: String,
    initialPrice: Long,
) : ViewModel() {
    private val validRetailer = initialRetailerId.takeIf(Retailers::isValid)
        ?: Retailers.ALFAMIDI
    private val validKind = runCatching { ReportKind.valueOf(initialKind) }
        .getOrDefault(ReportKind.PRICE)
    private val _state = MutableStateFlow(
        PriceEntryUiState(
            barcode = barcode,
            retailerId = validRetailer,
            kind = validKind,
            shelfPrice = initialPrice.takeIf { it > 0L }?.toString().orEmpty(),
            officialUrl = OfficialSources.priceLookupUrl(validRetailer, null, barcode),
        ),
    )
    val state: StateFlow<PriceEntryUiState> = _state.asStateFlow()
    private val selectedRetailer = MutableStateFlow(validRetailer)
    private var preferredBranchApplied = false

    init {
        viewModelScope.launch {
            container.productRepository.observeProduct(barcode).collect { product ->
                if (product != null) {
                    _state.update { current ->
                        current.copy(
                            productName = product.name,
                            officialUrl = OfficialSources.priceLookupUrl(
                                current.retailerId,
                                product.name,
                                barcode,
                            ),
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            container.settingsRepository.settings.collect { settings ->
                val branchId = if (preferredBranchApplied) {
                    _state.value.branchId
                } else {
                    preferredBranchApplied = true
                    settings.branchIdFor(selectedRetailer.value)
                }
                _state.update { it.copy(branchId = branchId) }
            }
        }
        viewModelScope.launch {
            selectedRetailer.flatMapLatest { retailerId ->
                container.branchRepository.observeByRetailer(retailerId)
            }.collect { branches ->
                _state.update { current ->
                    current.copy(
                        branches = branches,
                        branchId = current.branchId?.takeIf { id ->
                            branches.any { it.id == id }
                        },
                    )
                }
            }
        }
    }

    fun setKind(kind: ReportKind) {
        _state.update { it.copy(kind = kind, error = null) }
    }

    fun setRetailer(retailerId: String) {
        if (!Retailers.isValid(retailerId)) return
        selectedRetailer.value = retailerId
        viewModelScope.launch {
            val settings = container.settingsRepository.current()
            _state.update { current ->
                current.copy(
                    retailerId = retailerId,
                    branchId = settings.branchIdFor(retailerId),
                    officialUrl = OfficialSources.priceLookupUrl(
                        retailerId,
                        current.productName,
                        current.barcode,
                    ),
                    error = null,
                )
            }
        }
    }

    fun setBranch(branchId: String?) {
        _state.update { it.copy(branchId = branchId) }
    }

    fun setShelfPrice(value: String) = _state.update {
        it.copy(shelfPrice = cleanPriceInput(value), error = null)
    }

    fun setCheckoutPrice(value: String) = _state.update {
        it.copy(checkoutPrice = cleanPriceInput(value), error = null)
    }

    fun setPromoPrice(value: String) = _state.update {
        it.copy(promoPrice = cleanPriceInput(value), error = null)
    }

    fun setNote(value: String) = _state.update {
        it.copy(note = value.take(500), error = null)
    }

    fun setEvidence(uri: Uri?) = _state.update { it.copy(evidenceUri = uri) }

    fun markOfficialSourceOpened(url: String) {
        _state.update { it.copy(sourceUrl = url) }
    }

    fun submit() {
        val current = _state.value
        if (current.saving) return
        val shelf = parsePrice(current.shelfPrice)
        val checkout = parsePrice(current.checkoutPrice)
        val promo = parsePrice(current.promoPrice)
        if (current.shelfPrice.isNotBlank() && shelf == null) {
            _state.update { it.copy(error = "Harga label rak tidak valid") }
            return
        }
        if (current.checkoutPrice.isNotBlank() && checkout == null) {
            _state.update { it.copy(error = "Harga kasir tidak valid") }
            return
        }
        if (current.promoPrice.isNotBlank() && promo == null) {
            _state.update { it.copy(error = "Harga promo tidak valid") }
            return
        }
        val validation = ReportPolicy.validate(current.kind, shelf, checkout, promo)
        if (!validation.isValid) {
            _state.update { it.copy(error = validation.errors.joinToString("\n")) }
            return
        }
        val sourceNote = current.sourceUrl?.let { "Sumber pengecekan: $it" }
        val note = listOfNotNull(
            current.note.trim().takeIf { it.isNotEmpty() },
            sourceNote,
        ).joinToString("\n").takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            val result = container.reportRepository.submitReport(
                SubmitReportCommand(
                    barcode = current.barcode,
                    productName = current.productName,
                    retailerId = current.retailerId,
                    branchId = current.branchId,
                    branchName = current.branchName,
                    kind = current.kind,
                    shelfPrice = shelf,
                    checkoutPrice = if (current.kind == ReportKind.DIFFERENCE) checkout else null,
                    promoPrice = promo,
                    note = note,
                    evidenceUri = current.evidenceUri,
                    reportedAt = System.currentTimeMillis(),
                ),
            )
            result.fold(
                onSuccess = {
                    _state.update { state ->
                        state.copy(
                            saving = false,
                            success = true,
                            error = null,
                            savedDifference = ReportPolicy.difference(shelf, checkout),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            saving = false,
                            error = error.message ?: "Gagal menyimpan laporan",
                        )
                    }
                },
            )
        }
    }

    fun resetForm() {
        _state.update {
            it.copy(
                shelfPrice = "",
                checkoutPrice = "",
                promoPrice = "",
                note = "",
                evidenceUri = null,
                sourceUrl = null,
                saving = false,
                error = null,
                success = false,
                savedDifference = null,
            )
        }
    }

    private fun parsePrice(value: String): Long? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        return Rupiah.parse(trimmed)
    }

    private fun cleanPriceInput(value: String): String {
        val digits = value.filter(Char::isDigit).take(9)
        return digits
    }
}
