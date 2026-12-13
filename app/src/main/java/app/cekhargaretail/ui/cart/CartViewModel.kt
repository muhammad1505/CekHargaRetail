package app.cekhargaretail.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.CartEntity
import app.cekhargaretail.data.repository.ResolvedCart
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.QuantityPolicy
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CartUiState(
    val resolved: ResolvedCart? = null,
    val settings: AppSettings = AppSettings(),
    val savedCarts: List<CartEntity> = emptyList(),
    val online: Boolean = true,
    val message: String? = null,
    val saving: Boolean = false,
)

class CartViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)
    private val saving = MutableStateFlow(false)

    private val content = combine(
        container.cartRepository.observeResolvedActiveCart(),
        container.settingsRepository.settings,
        container.cartRepository.observeSavedCarts(),
        container.networkMonitor.isOnline,
    ) { resolved, settings, saved, online ->
        Content(resolved, settings, saved, online)
    }

    val state: StateFlow<CartUiState> = combine(
        content,
        message,
        saving,
    ) { content, message, saving ->
        CartUiState(
            resolved = content.resolved,
            settings = content.settings,
            savedCarts = content.saved,
            online = content.online,
            message = message,
            saving = saving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CartUiState(),
    )

    fun increment(itemId: String) {
        viewModelScope.launch {
            runCatching { container.cartRepository.incrementItem(itemId) }
                .onFailure { message.value = it.message ?: "Gagal mengubah jumlah" }
        }
    }

    fun decrement(itemId: String) {
        viewModelScope.launch {
            runCatching { container.cartRepository.decrementItem(itemId) }
                .onFailure { message.value = it.message ?: "Gagal mengubah jumlah" }
        }
    }

    fun setQuantity(itemId: String, value: Int) {
        viewModelScope.launch {
            runCatching {
                container.cartRepository.setQuantity(
                    itemId,
                    QuantityPolicy.sanitize(value),
                )
            }.onFailure { message.value = it.message ?: "Jumlah tidak valid" }
        }
    }

    fun remove(itemId: String) {
        viewModelScope.launch {
            runCatching { container.cartRepository.removeItem(itemId) }
                .onFailure { message.value = it.message ?: "Gagal menghapus barang" }
        }
    }

    fun selectRetailer(retailerId: String) {
        viewModelScope.launch {
            runCatching { container.cartRepository.setActiveRetailer(retailerId) }
                .onFailure { message.value = it.message ?: "Gagal mengganti toko" }
        }
    }

    fun setManualPrice(itemId: String, priceText: String) {
        viewModelScope.launch {
            val price = priceText.trim().takeIf { it.isNotEmpty() }?.let(Rupiah::parse)
            if (priceText.isNotBlank() && price == null) {
                message.value = "Harga manual tidak valid"
                return@launch
            }
            container.cartRepository.setManualPrice(itemId, price)
                .onSuccess {
                    message.value = if (price == null) {
                        "Harga manual dihapus"
                    } else {
                        "Harga manual ${Rupiah.format(price)} dipakai untuk toko ini"
                    }
                }
                .onFailure { message.value = it.message ?: "Gagal menyimpan harga manual" }
        }
    }

    fun saveCart(title: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            saving.value = true
            container.cartRepository.saveActiveCart(title)
                .onSuccess {
                    message.value = "Daftar belanja disimpan"
                    onSaved()
                }
                .onFailure { error ->
                    message.value = error.message ?: "Gagal menyimpan daftar"
                }
            saving.value = false
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    private data class Content(
        val resolved: ResolvedCart?,
        val settings: AppSettings,
        val saved: List<CartEntity>,
        val online: Boolean,
    )
}
