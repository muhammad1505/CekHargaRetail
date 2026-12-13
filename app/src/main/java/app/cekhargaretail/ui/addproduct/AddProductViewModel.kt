package app.cekhargaretail.ui.addproduct

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.BarcodeValidation
import app.cekhargaretail.domain.BarcodeValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddProductUiState(
    val barcode: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = "",
    val variant: String = "",
    val size: String = "",
    val imageUri: Uri? = null,
    val saving: Boolean = false,
    val error: String? = null,
    val savedBarcode: String? = null,
)

class AddProductViewModel(
    private val container: AppContainer,
    initialBarcode: String,
) : ViewModel() {
    private val _state = MutableStateFlow(AddProductUiState(barcode = initialBarcode))
    val state: StateFlow<AddProductUiState> = _state.asStateFlow()

    fun setBarcode(value: String) = _state.update { it.copy(barcode = value, error = null) }
    fun setName(value: String) = _state.update { it.copy(name = value, error = null) }
    fun setBrand(value: String) = _state.update { it.copy(brand = value) }
    fun setCategory(value: String) = _state.update { it.copy(category = value) }
    fun setVariant(value: String) = _state.update { it.copy(variant = value) }
    fun setSize(value: String) = _state.update { it.copy(size = value) }
    fun setImage(uri: Uri?) = _state.update { it.copy(imageUri = uri) }

    fun save() {
        val current = _state.value
        if (current.saving) return
        val validation = BarcodeValidator.validate(current.barcode)
        if (validation is BarcodeValidation.Invalid) {
            _state.update { it.copy(error = validation.message) }
            return
        }
        if (current.name.trim().isEmpty()) {
            _state.update { it.copy(error = "Nama produk wajib diisi") }
            return
        }
        val normalized = (validation as BarcodeValidation.Valid).barcode
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            container.productRepository.addManualProduct(
                barcode = normalized,
                name = current.name,
                brand = current.brand,
                category = current.category,
                variant = current.variant,
                size = current.size,
                imageUri = current.imageUri,
            ).onSuccess { product ->
                _state.update {
                    it.copy(saving = false, savedBarcode = product.barcode)
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        saving = false,
                        error = error.message ?: "Gagal menyimpan produk",
                    )
                }
            }
        }
    }
}
