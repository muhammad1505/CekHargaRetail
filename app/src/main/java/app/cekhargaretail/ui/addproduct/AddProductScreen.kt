@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.addproduct

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.InlineError
import coil.compose.AsyncImage

@Composable
fun AddProductScreen(
    viewModel: AddProductViewModel,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri -> viewModel.setImage(uri) }

    LaunchedEffect(state.savedBarcode) {
        state.savedBarcode?.let(onSaved)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CekTopBar(title = "Tambah produk", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                InfoNotice(
                    text = "Isi data sesuai kemasan. Produk ini disimpan lokal dan ditandai " +
                        "sebagai input pengguna, bukan data resmi toko.",
                )
            }
            if (state.error != null) {
                item { InlineError(message = state.error.orEmpty()) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.barcode,
                        onValueChange = viewModel::setBarcode,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Barcode *") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                        ),
                        supportingText = { Text("GTIN 8/12/13/14 digit atau kode toko") },
                    )
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = viewModel::setName,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nama produk *") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.brand,
                            onValueChange = viewModel::setBrand,
                            modifier = Modifier.weight(1f),
                            label = { Text("Merek") },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = state.size,
                            onValueChange = viewModel::setSize,
                            modifier = Modifier.weight(1f),
                            label = { Text("Ukuran") },
                            singleLine = true,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.variant,
                            onValueChange = viewModel::setVariant,
                            modifier = Modifier.weight(1f),
                            label = { Text("Varian") },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = state.category,
                            onValueChange = viewModel::setCategory,
                            modifier = Modifier.weight(1f),
                            label = { Text("Kategori") },
                            singleLine = true,
                        )
                    }
                }
            }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(16.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.imageUri != null) {
                                AsyncImage(
                                    model = state.imageUri,
                                    contentDescription = "Foto produk",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(42.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { imagePicker.launch("image/*") }) {
                                Text(if (state.imageUri == null) "Pilih foto" else "Ganti foto")
                            }
                            if (state.imageUri != null) {
                                OutlinedButton(onClick = { viewModel.setImage(null) }) {
                                    Text("Hapus foto")
                                }
                            }
                        }
                    }
                }
            }
            item {
                InfoNotice(
                    text = "Foto disimpan di penyimpanan privat aplikasi dan tidak diunggah otomatis.",
                )
            }
            item {
                Button(
                    onClick = viewModel::save,
                    enabled = !state.saving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(if (state.saving) "Menyimpan…" else "Simpan produk")
                }
            }
        }
    }
}
