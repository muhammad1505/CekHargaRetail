@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.ocr

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.di.LocalAppContainer
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.InlineError
import app.cekhargaretail.ui.components.SectionHeader
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun OcrScreen(
    viewModel: OcrViewModel,
    onBack: () -> Unit,
    onContinue: (String, Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showRawText by rememberSaveable { mutableStateOf(false) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCaptureFile
        pendingCaptureFile = null
        if (success && file != null) {
            viewModel.analyze(file)
        } else {
            file?.let(viewModel::deleteCaptureFile)
        }
    }

    fun capture() {
        val file = viewModel.createCaptureFile()
        pendingCaptureFile = file
        takePictureLauncher.launch(viewModel.uriFor(file))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            capture()
        } else {
            localError = "Izin kamera ditolak. Pilih foto dari galeri."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val file = container.photoStore.copyToCache(uri, "ocr_pick")
            if (file == null) {
                localError = "Foto tidak dapat dibaca. Coba foto lain."
            } else {
                localError = null
                viewModel.analyze(file)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CekTopBar(title = "OCR label harga", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                InfoNotice(
                    text = "OCR membaca angka dari foto label secara lokal. Hasil bisa salah " +
                        "karena pantulan, tulisan kecil, atau format promo. Periksa label fisik " +
                        "dan konfirmasi harga sebelum menyimpan.",
                )
            }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (state.imagePath == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(16.dp),
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.DocumentScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(42.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Belum ada foto label",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "Ambil foto label rak atau pilih dari galeri.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            AsyncImage(
                                model = File(state.imagePath.orEmpty()),
                                contentDescription = "Foto label harga",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(16.dp),
                                    ),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    localError = null
                                    if (ContextCompatCheck.hasCamera(context)) {
                                        capture()
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.imagePath == null) "Ambil foto" else "Foto baru")
                            }
                            OutlinedButton(
                                onClick = {
                                    localError = null
                                    galleryLauncher.launch("image/*")
                                },
                            ) {
                                Icon(
                                    Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Galeri")
                            }
                            if (state.imagePath != null) {
                                TextButton(
                                    onClick = {
                                        viewModel.clearImage()
                                        showRawText = false
                                    },
                                ) {
                                    Text("Hapus")
                                }
                            }
                        }
                        if (state.recognizing) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Membaca teks…",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            localError?.let { error ->
                item { InlineError(message = error) }
            }
            state.error?.let { error ->
                item { InlineError(message = error) }
            }

            if (state.rawText != null && !state.recognizing) {
                item {
                    SectionHeader(
                        title = "Konfirmasi harga",
                        subtitle = "Pilih angka yang benar atau ketik ulang",
                    )
                }
                if (state.candidates.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Kandidat angka dari foto:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            state.candidates.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { candidate ->
                                        FilterChip(
                                            selected = state.selectedPrice == candidate.toString(),
                                            onClick = {
                                                viewModel.setSelectedPrice(candidate.toString())
                                            },
                                            label = { Text(Rupiah.format(candidate)) },
                                        )
                                    }
                                }
                            }
                            if (state.needsReview) {
                                Text(
                                    text = "OCR menemukan lebih dari satu angka atau tidak ada " +
                                        "tulisan \"Rp\". Periksa kembali sebelum melanjutkan.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = state.selectedPrice,
                        onValueChange = viewModel::setSelectedPrice,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Harga label (dikonfirmasi)") },
                        prefix = { Text("Rp") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            Text("Ketik ulang jika hasil OCR salah. Harga belum tersimpan.")
                        },
                    )
                }
                item {
                    OutlinedTextField(
                        value = state.barcode,
                        onValueChange = viewModel::setBarcode,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Barcode produk *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        supportingText = {
                            Text("Scan barcode di menu Scan atau ketik manual.")
                        },
                    )
                }
                item {
                    Button(
                        onClick = {
                            viewModel.buildEntry()?.let { entry ->
                                onContinue(entry.barcode, entry.price)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Lanjut catat harga")
                    }
                }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            TextButton(onClick = { showRawText = !showRawText }) {
                                Icon(
                                    Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (showRawText) "Sembunyikan teks OCR" else "Lihat teks OCR")
                            }
                            if (showRawText) {
                                Text(
                                    text = state.rawText.orEmpty().ifBlank { "(tidak ada teks)" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                item {
                    InfoNotice(
                        text = "Harga akan disimpan sebagai observasi pengguna dengan sumber " +
                            "USER_REPORT setelah Anda menyelesaikan formulir. Bukan harga resmi " +
                            "platform dan tidak menggantikan data resmi toko.",
                    )
                }
            } else if (state.imagePath != null && !state.recognizing && state.rawText == null) {
                item {
                    InfoNotice(
                        text = "Tidak ada teks yang berhasil dibaca. Ambil foto lebih dekat dengan " +
                            "pencahayaan cukup, atau gunakan input harga manual dari halaman produk.",
                        icon = Icons.Rounded.Image,
                    )
                }
            }
        }
    }
}

private object ContextCompatCheck {
    fun hasCamera(context: android.content.Context): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
}
