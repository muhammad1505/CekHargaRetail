package app.cekhargaretail.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.CartEntity
import app.cekhargaretail.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavedCartsUiState(
    val carts: List<CartEntity> = emptyList(),
    val online: Boolean = true,
    val message: String? = null,
)

class SavedCartsViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<SavedCartsUiState> = combine(
        container.cartRepository.observeSavedCarts(),
        container.networkMonitor.isOnline,
        message,
    ) { carts, online, message ->
        SavedCartsUiState(carts = carts, online = online, message = message)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedCartsUiState(),
    )

    fun restore(cartId: String, onRestored: () -> Unit) {
        viewModelScope.launch {
            container.cartRepository.restoreCart(cartId)
                .onSuccess {
                    message.value = "Daftar dimuat ke keranjang aktif"
                    onRestored()
                }
                .onFailure { message.value = it.message ?: "Gagal memuat daftar" }
        }
    }

    fun delete(cartId: String) {
        viewModelScope.launch {
            container.cartRepository.deleteSavedCart(cartId)
                .onSuccess { message.value = "Daftar tersimpan dihapus" }
                .onFailure { message.value = it.message ?: "Gagal menghapus daftar" }
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
