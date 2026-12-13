package app.cekhargaretail.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.model.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val products: List<Product> = emptyList(),
    val online: Boolean = true,
    val message: String? = null,
)

class FavoritesViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<FavoritesUiState> = combine(
        container.favoriteRepository.observeFavoriteProducts(),
        container.networkMonitor.isOnline,
        message,
    ) { products, online, message ->
        FavoritesUiState(products, online, message)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState(),
    )

    fun remove(barcode: String) {
        viewModelScope.launch {
            runCatching { container.favoriteRepository.toggle(barcode) }
                .onSuccess { message.value = "Dihapus dari favorit" }
                .onFailure { message.value = it.message ?: "Gagal menghapus favorit" }
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
