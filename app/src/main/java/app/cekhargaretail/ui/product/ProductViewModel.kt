@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package app.cekhargaretail.ui.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.data.local.BranchEntity
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.PriceFreshnessCalculator
import app.cekhargaretail.domain.PriceResolver
import app.cekhargaretail.domain.model.AppSettings
import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.PriceFreshness
import app.cekhargaretail.domain.model.Product
import app.cekhargaretail.domain.model.ProductLookup
import app.cekhargaretail.domain.model.Retailers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductUiState(
    val barcode: String,
    val product: Product? = null,
    val loading: Boolean = true,
    val lookupDone: Boolean = false,
    val notFound: Boolean = false,
    val lookupError: String? = null,
    val prices: List<PriceCandidate> = emptyList(),
    val selectedRetailerId: String = Retailers.ALFAMIDI,
    val branchId: String? = null,
    val branches: List<BranchEntity> = emptyList(),
    val selectedPrice: PriceCandidate? = null,
    val selectedFreshness: PriceFreshness = PriceFreshness.BELUM_TERSEDIA,
    val isFavorite: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val online: Boolean = true,
    val message: String? = null,
) {
    val branchName: String?
        get() = branches.firstOrNull { it.id == branchId }?.name
}

class ProductViewModel(
    private val container: AppContainer,
    barcode: String,
) : ViewModel() {
    private val normalizedBarcode = barcode.trim()
    private val _state = MutableStateFlow(ProductUiState(barcode = normalizedBarcode))
    val state: StateFlow<ProductUiState> = _state.asStateFlow()
    private val selectedRetailer = MutableStateFlow(Retailers.ALFAMIDI)
    private var recorded = false
    private var preferredRetailerApplied = false

    init {
        viewModelScope.launch {
            container.productRepository.observeProduct(normalizedBarcode).collect { product ->
                _state.update { current ->
                    val resolved = product ?: current.product
                    current.copy(product = resolved)
                }
            }
        }
        viewModelScope.launch {
            container.priceRepository.observePrices(normalizedBarcode).collect { prices ->
                _state.update { it.copy(prices = prices) }
                recomputePrice()
            }
        }
        viewModelScope.launch {
            container.favoriteRepository.observeIsFavorite(normalizedBarcode).collect { favorite ->
                _state.update { it.copy(isFavorite = favorite) }
            }
        }
        viewModelScope.launch {
            container.settingsRepository.settings.collect { settings ->
                val retailer = if (preferredRetailerApplied) {
                    _state.value.selectedRetailerId
                } else {
                    preferredRetailerApplied = true
                    settings.preferredRetailerId
                }
                selectedRetailer.value = retailer
                _state.update { current ->
                    current.copy(
                        settings = settings,
                        selectedRetailerId = retailer,
                        branchId = settings.branchIdFor(retailer),
                    )
                }
                recomputePrice()
            }
        }
        viewModelScope.launch {
            container.networkMonitor.isOnline.collect { online ->
                _state.update { it.copy(online = online) }
            }
        }
        viewModelScope.launch {
            selectedRetailer.flatMapLatest { retailerId ->
                container.branchRepository.observeByRetailer(retailerId)
            }.collect { branches ->
                _state.update { it.copy(branches = branches) }
                recomputePrice()
            }
        }
        loadProduct()
    }

    fun selectRetailer(retailerId: String) {
        if (!Retailers.isValid(retailerId)) return
        selectedRetailer.value = retailerId
        _state.update { current ->
            current.copy(
                selectedRetailerId = retailerId,
                branchId = current.settings.branchIdFor(retailerId),
            )
        }
        recomputePrice()
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            runCatching { container.favoriteRepository.toggle(normalizedBarcode) }
                .onFailure {
                    _state.update { current ->
                        current.copy(message = "Gagal mengubah favorit")
                    }
                }
        }
    }

    fun addToCart() {
        val current = _state.value
        val product = current.product ?: return
        viewModelScope.launch {
            runCatching {
                container.cartRepository.addProduct(
                    product = product,
                    retailerId = current.selectedRetailerId,
                    price = current.selectedPrice,
                )
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        message = if (result.incremented) {
                            "Jumlah ${product.name} ditambah di keranjang"
                        } else {
                            "${product.name} ditambahkan ke keranjang"
                        },
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(message = error.message ?: "Gagal menambah ke keranjang")
                }
            }
        }
    }

    fun retryLookup() {
        recorded = false
        loadProduct()
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun loadProduct() {
        viewModelScope.launch {
            _state.update {
                it.copy(loading = true, lookupError = null, notFound = false)
            }
            val result = container.productRepository.lookup(normalizedBarcode)
            when (result) {
                is ProductLookup.Found -> {
                    _state.update {
                        it.copy(
                            product = result.product,
                            loading = false,
                            lookupDone = true,
                            notFound = false,
                        )
                    }
                    recordScan(result.product.name)
                }
                is ProductLookup.NotFound -> {
                    _state.update {
                        it.copy(
                            loading = false,
                            lookupDone = true,
                            notFound = true,
                        )
                    }
                    recordScan(null)
                }
                is ProductLookup.Error -> {
                    _state.update {
                        it.copy(
                            loading = false,
                            lookupDone = true,
                            notFound = false,
                            lookupError = result.message,
                        )
                    }
                    recordScan(null)
                }
            }
        }
    }

    private fun recordScan(productName: String?) {
        if (recorded) return
        recorded = true
        viewModelScope.launch {
            container.historyRepository.recordScan(
                barcode = normalizedBarcode,
                productName = productName,
                retailerId = _state.value.selectedRetailerId,
            )
        }
    }

    private fun recomputePrice() {
        _state.update { current ->
            val now = System.currentTimeMillis()
            val selected = PriceResolver.select(
                candidates = current.prices,
                retailerId = current.selectedRetailerId,
                branchId = current.branchId,
                now = now,
            )
            current.copy(
                selectedPrice = selected,
                selectedFreshness = PriceFreshnessCalculator.evaluate(
                    observedAt = selected?.observedAt,
                    now = now,
                    freshnessHours = current.settings.freshnessHours,
                    warningDays = current.settings.warningDays,
                ),
            )
        }
    }
}
