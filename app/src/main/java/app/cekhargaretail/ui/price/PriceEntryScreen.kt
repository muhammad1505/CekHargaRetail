@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.price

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.domain.OfficialSources
import app.cekhargaretail.domain.ReportPolicy
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.InlineError
import app.cekhargaretail.ui.components.RetailerSelector
import app.cekhargaretail.ui.components.SectionHeader
import app.cekhargaretail.ui.formatDateTime
import app.cekhargaretail.ui.openExternalUrl
import coil.compose.AsyncImage

@Composable
fun PriceEntryScreen(
    viewModel: PriceEntryViewModel,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri -> viewModel.setEvidence(uri) }

    Column(modifier = Modifier.fillMaxSize()) {
        CekTopBar(
            title = if (state.success) "Laporan tersimpan" else "Tambah harga",
            onBack = onBack,
        )
        if (state.success) {
            SuccessContent(
                state = state,
                onOpenProduct = { onOpenProduct(state.barcode) },
                onAddAnother = viewModel::resetForm,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    InfoNotice(
                        text = "Catat harga yang benar-benar Anda lihat. Laporan disimpan lokal " +
                            "sebagai data pengguna yang belum terverifikasi, bukan harga resmi toko.",
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.kind == ReportKind.PRICE,
                            onClick = { viewModel.setKind(ReportKind.PRICE) },
                            label = { Text("Harga label") },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = state.kind == ReportKind.DIFFERENCE,
                            onClick = { viewModel.setKind(ReportKind.DIFFERENCE) },
                            label = { Text("Selisih rak vs kasir") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    SectionHeader(
                        title = "Toko dan cabang",
                        subtitle = if (state.branchName != null) {
                            state.branchName
                        } else {
                            "Semua cabang"
                        },
                    )
                }
                item {
                    RetailerSelector(
                        selectedRetailerId = state.retailerId,
                        onSelect = viewModel::setRetailer,
                    )
                }
                item {
                    BranchDropdown(
                        branches = state.branches,
                        selectedBranchId = state.branchId,
                        onSelect = viewModel::setBranch,
                    )
                }
                item {
                    OutlinedTextField(
                        value = state.shelfPrice,
                        onValueChange = viewModel::setShelfPrice,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Harga label rak *") },
                        prefix = { Text("Rp") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = { Text("Harga yang tercetak di label rak") },
                    )
                }
                if (state.kind == ReportKind.DIFFERENCE) {
                    item {
                        OutlinedTextField(
                            value = state.checkoutPrice,
                            onValueChange = viewModel::setCheckoutPrice,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Harga di kasir *") },
                            prefix = { Text("Rp") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            supportingText = { Text("Harga yang muncul saat dibayar") },
                        )
                    }
                    item {
                        val shelf = Rupiah.parse(state.shelfPrice)
                        val checkout = Rupiah.parse(state.checkoutPrice)
                        val difference = ReportPolicy.difference(shelf, checkout)
                        if (difference != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Selisih",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    Text(
                                        text = when {
                                            difference > 0 -> "Kasir lebih mahal ${Rupiah.format(difference)}"
                                            difference < 0 -> "Kasir lebih murah ${Rupiah.format(-difference)}"
                                            else -> "Harga rak dan kasir sama"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = state.promoPrice,
                        onValueChange = viewModel::setPromoPrice,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Harga promo (opsional)") },
                        prefix = { Text("Rp") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                item {
                    OutlinedTextField(
                        value = state.note,
                        onValueChange = viewModel::setNote,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Catatan (opsional)") },
                        minLines = 2,
                        maxLines = 4,
                        supportingText = { Text("Contoh: promo berlaku sampai Minggu") },
                    )
                }
                item {
                    OfficialSourceSection(
                        state = state,
                        onOpen = {
                            val url = OfficialSources.priceLookupUrl(
                                state.retailerId,
                                state.productName,
                                state.barcode,
                            )
                            viewModel.markOfficialSourceOpened(url)
                            context.openExternalUrl(url)
                        },
                    )
                }
                item {
                    PhotoEvidenceSection(
                        state = state,
                        onPick = { photoPicker.launch("image/*") },
                        onClear = { viewModel.setEvidence(null) },
                    )
                }
                if (state.error != null) {
                    item { InlineError(message = state.error.orEmpty()) }
                }
                item {
                    Text(
                        text = "Waktu pengecekan: ${formatDateTime(System.currentTimeMillis())} · " +
                            "laporan belum dibagikan ke server",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Button(
                        onClick = viewModel::submit,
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
                        Text(if (state.saving) "Menyimpan…" else "Simpan laporan harga")
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchDropdown(
    branches: List<app.cekhargaretail.data.local.BranchEntity>,
    selectedBranchId: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = branches.firstOrNull { it.id == selectedBranchId }?.name
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = "Cabang",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = selectedName ?: "Semua cabang",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("Semua cabang") },
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            branches.forEach { branch ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(branch.name)
                            Text(
                                text = listOf(branch.city, branch.province)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(branch.id)
                    },
                )
            }
        }
    }
}

@Composable
private fun OfficialSourceSection(
    state: PriceEntryUiState,
    onOpen: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Harga terbaru di platform",
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Buka katalog resmi ${Retailers.displayName(state.retailerId)} di browser. " +
                    "Aplikasi tidak menyalin data platform secara otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onOpen) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Buka katalog ${Retailers.displayName(state.retailerId)}")
            }
            if (state.sourceUrl != null) {
                Text(
                    text = "Sumber akan dicatat: ${state.sourceUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun PhotoEvidenceSection(
    state: PriceEntryUiState,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Foto bukti (opsional)",
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Foto disimpan privat di perangkat ini dan tidak diunggah otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            if (state.evidenceUri != null) {
                AsyncImage(
                    model = state.evidenceUri,
                    contentDescription = "Bukti harga",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(14.dp),
                        ),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPick) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (state.evidenceUri == null) "Pilih foto" else "Ganti foto")
                }
                if (state.evidenceUri != null) {
                    TextButton(onClick = onClear) { Text("Hapus") }
                }
            }
        }
    }
}

@Composable
private fun SuccessContent(
    state: PriceEntryUiState,
    onOpenProduct: () -> Unit,
    onAddAnother: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Laporan harga tersimpan",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Tersimpan lokal untuk ${Retailers.displayName(state.retailerId)}" +
                    (state.branchName?.let { " · $it" } ?: " · semua cabang"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.savedDifference?.let { difference ->
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Hasil cek selisih", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = when {
                                difference > 0 -> "Kasir lebih mahal ${Rupiah.format(difference)}"
                                difference < 0 -> "Kasir lebih murah ${Rupiah.format(-difference)}"
                                else -> "Harga rak dan kasir sama"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        item {
            InfoNotice(
                text = "Status sinkronisasi: LOCAL_ONLY. Belum ada server publik yang sah untuk " +
                    "menerima laporan ini, jadi laporan hanya ada di perangkat Anda dan tidak " +
                    "diklaim sebagai harga resmi.",
            )
        }
        item {
            Button(onClick = onOpenProduct, modifier = Modifier.fillMaxWidth()) {
                Text("Lihat detail produk")
            }
        }
        item {
            OutlinedButton(onClick = onAddAnother, modifier = Modifier.fillMaxWidth()) {
                Text("Tambah laporan lain")
            }
        }
        item {
            TextButton(onClick = onOpenProduct) {
                Text("Kembali ke produk")
            }
        }
    }
}
