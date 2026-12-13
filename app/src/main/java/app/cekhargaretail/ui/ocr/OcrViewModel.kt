package app.cekhargaretail.ui.ocr

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cekhargaretail.di.AppContainer
import app.cekhargaretail.domain.BarcodeValidation
import app.cekhargaretail.domain.BarcodeValidator
import app.cekhargaretail.domain.PriceOcrParser
import app.cekhargaretail.domain.Rupiah
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

data class OcrUiState(
    val barcode: String = "",
    val imagePath: String? = null,
    val recognizing: Boolean = false,
    val rawText: String? = null,
    val candidates: List<Long> = emptyList(),
    val selectedPrice: String = "",
    val hasExplicitRupiah: Boolean = false,
    val error: String? = null,
) {
    val needsReview: Boolean
        get() = candidates.size != 1 || !hasExplicitRupiah
}

data class OcrEntry(
    val barcode: String,
    val price: Long,
)

class OcrViewModel(
    private val container: AppContainer,
    initialBarcode: String,
) : ViewModel() {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val _state = MutableStateFlow(OcrUiState(barcode = initialBarcode))
    val state: StateFlow<OcrUiState> = _state.asStateFlow()

    fun createCaptureFile(): File = container.photoStore.createOcrCaptureFile()

    fun uriFor(file: File): Uri = container.photoStore.uriFor(file)

    fun deleteCaptureFile(file: File) = container.photoStore.delete(file)

    fun setBarcode(value: String) {
        _state.update {
            it.copy(
                barcode = value.filter(Char::isLetterOrDigit).take(32),
                error = null,
            )
        }
    }

    fun setSelectedPrice(value: String) {
        _state.update {
            it.copy(
                selectedPrice = value.filter(Char::isDigit).take(9),
                error = null,
            )
        }
    }

    fun analyze(file: File) {
        val previous = _state.value.imagePath
        viewModelScope.launch {
            _state.update {
                it.copy(
                    imagePath = file.absolutePath,
                    recognizing = true,
                    rawText = null,
                    candidates = emptyList(),
                    selectedPrice = "",
                    hasExplicitRupiah = false,
                    error = null,
                )
            }
            if (!previous.isNullOrBlank() && previous != file.absolutePath) {
                container.photoStore.delete(previous)
            }
            val bitmap = container.photoStore.loadBitmapForOcr(file)
            if (bitmap == null) {
                _state.update {
                    it.copy(
                        recognizing = false,
                        error = "Foto tidak dapat dibaca. Pilih foto lain.",
                    )
                }
                return@launch
            }
            try {
                val result = recognizer
                    .process(InputImage.fromBitmap(bitmap, 0))
                    .awaitTask()
                val text = result.text.trim()
                val parsed = PriceOcrParser.parse(text)
                _state.update {
                    it.copy(
                        recognizing = false,
                        rawText = text.takeIf { value -> value.isNotEmpty() },
                        candidates = parsed.candidates,
                        selectedPrice = parsed.candidates.singleOrNull()?.toString().orEmpty(),
                        hasExplicitRupiah = parsed.hasExplicitRupiah,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        recognizing = false,
                        error = exception.message ?: "OCR gagal membaca foto",
                    )
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    fun clearImage() {
        _state.value.imagePath?.takeIf { it.isNotBlank() }?.let(container.photoStore::delete)
        _state.update {
            it.copy(
                imagePath = null,
                recognizing = false,
                rawText = null,
                candidates = emptyList(),
                selectedPrice = "",
                hasExplicitRupiah = false,
                error = null,
            )
        }
    }

    fun buildEntry(): OcrEntry? {
        val current = _state.value
        val validation = BarcodeValidator.validate(current.barcode)
        if (validation is BarcodeValidation.Invalid) {
            _state.update { it.copy(error = "Barcode: ${validation.message}") }
            return null
        }
        val price = Rupiah.parse(current.selectedPrice)
        if (price == null || price <= 0L) {
            _state.update { it.copy(error = "Isi harga hasil OCR terlebih dahulu") }
            return null
        }
        return OcrEntry(
            barcode = (validation as BarcodeValidation.Valid).barcode,
            price = price,
        )
    }

    override fun onCleared() {
        recognizer.close()
        _state.value.imagePath?.takeIf { it.isNotBlank() }?.let(container.photoStore::delete)
        super.onCleared()
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> continuation.resume(result) }
    addOnFailureListener { error -> continuation.resumeWithException(error) }
    addOnCanceledListener { continuation.cancel() }
}
