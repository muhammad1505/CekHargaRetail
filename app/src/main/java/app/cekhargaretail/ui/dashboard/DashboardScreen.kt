@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.dashboard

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PriceCheck
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.data.local.PriceReportEntity
import app.cekhargaretail.domain.OfficialSources
import app.cekhargaretail.domain.ReportPolicy
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.PriceFreshness
import app.cekhargaretail.domain.model.Product
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.FreshnessChip
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.InlineError
import app.cekhargaretail.ui.components.OfflineBanner
import app.cekhargaretail.ui.components.ProductRow
import app.cekhargaretail.ui.components.SectionHeader
import app.cekhargaretail.ui.components.StatTile
import app.cekhargaretail.ui.formatDateTime
import app.cekhargaretail.ui.openExternalUrl
import app.cekhargaretail.ui.theme.HeroGreenEnd
import app.cekhargaretail.ui.theme.HeroGreenStart
import app.cekhargaretail.ui.timeAgo

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenScanner: () -> Unit,
    onOpenOcr: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenCompare: () -> Unit,
    onOpenSavedCarts: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        CekTopBar(
            title = "CekHarga Retail",
            actions = {
                IconButton(onClick = onOpenAccount) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = "Akun")
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan")
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { OfflineBanner(visible = !state.online) }
            item {
                HeroCard(
                    retailerName = Retailers.displayName(state.settings.preferredRetailerId),
                    onScan = onOpenScanner,
                    onOcr = onOpenOcr,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        icon = Icons.Rounded.Inventory2,
                        label = "Produk tersimpan",
                        value = state.stats.productCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = Icons.Rounded.PriceCheck,
                        label = "Observasi harga",
                        value = state.stats.priceCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = Icons.Rounded.History,
                        label = "Laporan lokal",
                        value = state.stats.reportCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = state.search.query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (state.search.searching) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(onClick = viewModel::searchRemote) {
                                Icon(Icons.Rounded.Bolt, contentDescription = "Cari online")
                            }
                        }
                    },
                    placeholder = { Text("Cari nama produk atau barcode") },
                    supportingText = {
                        Text("Pencarian online memakai metadata Open Food Facts, bukan harga.")
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = ImeAction.Search,
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { viewModel.searchRemote() },
                    ),
                )
            }

            if (state.search.query.isNotBlank()) {
                item {
                    SearchResults(
                        state = state,
                        onSearchRemote = viewModel::searchRemote,
                        onOpenProduct = onOpenProduct,
                    )
                }
            } else {
                item {
                    SectionHeader(
                        title = "Aksi cepat",
                        subtitle = "Scan, cek label, dan bandingkan tanpa akun",
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickAction(
                            icon = Icons.Rounded.QrCodeScanner,
                            title = "Scan barcode",
                            subtitle = "Kamera atau input manual",
                            onClick = onOpenScanner,
                            modifier = Modifier.weight(1f),
                        )
                        QuickAction(
                            icon = Icons.Rounded.DocumentScanner,
                            title = "OCR harga",
                            subtitle = "Foto label harga rak",
                            onClick = onOpenOcr,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickAction(
                            icon = Icons.Rounded.CompareArrows,
                            title = "Bandingkan toko",
                            subtitle = "Dari daftar belanja aktif",
                            onClick = onOpenCompare,
                            modifier = Modifier.weight(1f),
                        )
                        QuickAction(
                            icon = Icons.Rounded.ShoppingCartCheckout,
                            title = "Daftar tersimpan",
                            subtitle = "Lanjutkan belanja",
                            onClick = onOpenSavedCarts,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    SectionHeader(
                        title = "Sumber resmi",
                        subtitle = "Buka katalog dan akun platform di browser",
                    )
                }
                item {
                    InfoNotice(
                        text = "Belum ada API harga resmi Alfamidi/Indomaret yang dapat diakses aplikasi. " +
                            "Harga di sini adalah referensi/observasi, bukan harga resmi otomatis. " +
                            "Selalu cek platform resmi sebelum membayar.",
                        icon = Icons.Rounded.Storefront,
                    )
                }
                items(Retailers.all) { retailer ->
                    OfficialSourceCard(
                        retailerId = retailer.id,
                        onOpenCatalog = {
                            context.openExternalUrl(
                                OfficialSources.priceLookupUrl(retailer.id, null, null),
                            )
                        },
                        onOpenAccount = {
                            context.openExternalUrl(OfficialSources.accountUrl(retailer.id))
                        },
                    )
                }
                item {
                    SectionHeader(
                        title = "Harga terbaru",
                        subtitle = "Laporan pengguna tersimpan lokal",
                        actionLabel = "Riwayat",
                        onAction = onOpenHistory,
                    )
                }
                item {
                    if (state.recentReports.isEmpty()) {
                        InfoNotice(
                            text = "Belum ada laporan harga. Tambahkan dari halaman produk setelah " +
                                "melihat label harga atau membuka platform resmi.",
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.recentReports.forEach { report ->
                                ReportMiniRow(report = report)
                            }
                        }
                    }
                }
                if (state.recentProducts.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Produk terakhir",
                            subtitle = "Tersimpan di perangkat ini",
                        )
                    }
                    items(state.recentProducts, key = { it.barcode }) { product ->
                        ProductRow(
                            name = product.name,
                            brand = product.brand,
                            size = product.size,
                            barcode = product.barcode,
                            imageUrl = product.imageUrl,
                            localImagePath = product.localImagePath,
                            onClick = { onOpenProduct(product.barcode) },
                        )
                    }
                }
                item {
                    Text(
                        text = "Pembaruan data produk: " +
                            formatDateTime(state.settings.lastProductSyncAt) +
                            (state.stats.lastObservedAt?.let {
                                " · Harga terakhir: ${timeAgo(it)}"
                            } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCard(
    retailerName: String,
    onScan: () -> Unit,
    onOcr: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(HeroGreenStart, HeroGreenEnd)))
            .padding(20.dp),
    ) {
        Column {
            Text(
                text = "Cek harga sebelum bayar.",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Referensi harga transparan untuk $retailerName dan Indomaret. " +
                    "Setiap angka menyertakan sumber dan waktu pengecekan.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.86f),
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onScan,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = HeroGreenStart,
                    ),
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan barcode")
                }
                OutlinedButton(
                    onClick = onOcr,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("OCR label")
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Harga referensi · bukan jaminan harga toko",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun OfficialSourceCard(
    retailerId: String,
    onOpenCatalog: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    val source = OfficialSources.forRetailer(retailerId)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Retailers.displayName(retailerId),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = source.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenCatalog) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Buka katalog")
                }
                TextButton(onClick = onOpenAccount) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(source.accountLabel)
                }
            }
        }
    }
}

@Composable
private fun SearchResults(
    state: DashboardUiState,
    onSearchRemote: () -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val searchError = state.search.error
        if (searchError != null) {
            InlineError(message = searchError, onRetry = onSearchRemote)
        }
        val results = state.search.results
        if (results.isEmpty() && !state.search.searching) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (state.search.remoteSearched) {
                            "Produk tidak ditemukan."
                        } else {
                            "Belum ada hasil lokal."
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Cari metadata produk di Open Food Facts. Harga tetap perlu dicek di toko.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onSearchRemote) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cari online")
                    }
                }
            }
        }
        if (state.search.searching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Mencari metadata…", style = MaterialTheme.typography.bodySmall)
            }
        }
        results.forEach { product ->
            ProductRow(
                name = product.name,
                brand = product.brand,
                size = product.size,
                barcode = product.barcode,
                imageUrl = product.imageUrl,
                localImagePath = product.localImagePath,
                onClick = { onOpenProduct(product.barcode) },
            )
        }
    }
}

@Composable
private fun ReportMiniRow(report: PriceReportEntity) {
    val price = report.shelfPrice ?: report.checkoutPrice
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PriceCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.productName ?: "Produk ${report.barcode}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        Retailers.displayName(report.retailerId),
                        report.branchName,
                        timeAgo(report.reportedAt),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Rupiah.format(price),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (report.kind == ReportKind.DIFFERENCE) {
                    val difference = ReportPolicy.difference(
                        report.shelfPrice,
                        report.checkoutPrice,
                    )
                    Text(
                        text = when {
                            difference == null -> "Selisih tidak lengkap"
                            difference > 0 -> "+${Rupiah.format(difference)}"
                            difference < 0 -> "−${Rupiah.format(-difference)}"
                            else -> "Sama"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FreshnessChip(
                        freshness = freshnessFor(report.reportedAt),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

private fun freshnessFor(reportedAt: Long): PriceFreshness {
    val age = System.currentTimeMillis() - reportedAt
    return when {
        age <= 24L * 60L * 60L * 1000L -> PriceFreshness.TERBARU
        age <= 7L * 24L * 60L * 60L * 1000L -> PriceFreshness.PERLU_DIPERIKSA
        else -> PriceFreshness.KEDALUWARSA
    }
}
