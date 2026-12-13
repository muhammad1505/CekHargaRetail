package app.cekhargaretail.ui.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.repository.CartComparison
import app.cekhargaretail.data.repository.ResolvedCart
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.CompareCalculator
import app.cekhargaretail.domain.StoreComparison
import app.cekhargaretail.domain.model.AppSettings
import app.cekhargaretail.domain.model.Retailers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class CompareUiState(
    val loading: Boolean = true,
    val comparison: CartComparison? = null,
    val views: List<ResolvedCart> = emptyList(),
    val storeComparison: StoreComparison? = null,
    val settings: AppSettings = AppSettings(),
) {
    val alfamidi: ResolvedCart?
        get() = views.firstOrNull { it.cart.retailerId == Retailers.ALFAMIDI }
            ?: views.firstOrNull()
    val indomaret: ResolvedCart?
        get() = views.firstOrNull { it.cart.retailerId == Retailers.INDOMARET }
            ?: views.getOrNull(1)
}

class CompareViewModel(container: AppContainer) : ViewModel() {
    val state: StateFlow<CompareUiState> = combine(
        container.cartRepository.observeComparison(),
        container.settingsRepository.settings,
    ) { comparison, settings ->
        val views = comparison?.views.orEmpty().sortedBy { view ->
            Retailers.all.indexOfFirst { it.id == view.cart.retailerId }
        }
        val alfamidi = views.firstOrNull { it.cart.retailerId == Retailers.ALFAMIDI }
        val indomaret = views.firstOrNull { it.cart.retailerId == Retailers.INDOMARET }
        val storeComparison = if (alfamidi != null && indomaret != null) {
            CompareCalculator.compare(alfamidi.totals, indomaret.totals)
        } else {
            null
        }
        CompareUiState(
            loading = false,
            comparison = comparison,
            views = views,
            storeComparison = storeComparison,
            settings = settings,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CompareUiState(),
    )
}
