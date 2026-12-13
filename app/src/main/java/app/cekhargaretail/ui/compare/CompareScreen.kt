@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.compare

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.data.repository.ResolvedCart
import app.cekhargaretail.data.repository.ResolvedCartLine
import app.cekhargaretail.domain.CompareCalculator
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.EmptyState
import app.cekhargaretail.ui.components.FreshnessChip
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.LoadingPanel
import app.cekhargaretail.ui.components.SectionHeader
import app.cekhargaretail.ui.theme.DangerRed
import app.cekhargaretail.ui.theme.FreshGreen
import app.cekhargaretail.ui.theme.FreshGreenContainer
import app.cekhargaretail.ui.theme.WarningAmber
import app.cekhargaretail.ui.theme.WarningAmberContainer

@Composable
fun CompareScreen(
    viewModel: CompareViewModel,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onAddPrice: (String, String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        CekTopBar(title = "Bandingkan toko", onBack = onBack)
        when {
            state.loading -> LoadingPanel(message = "Menghitung harga…")
            state.comparison == null || state.views.all { it.lines.isEmpty() } -> {
                EmptyState(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "Belum ada barang untuk dibandingkan",
                    message = "Isi keranjang terlebih dahulu. Perbandingan memakai barang yang " +
                        "sama dan tidak menyimpulkan toko termurah bila harga belum lengkap.",
                    actionLabel = "Buka keranjang",
                    onAction = onOpenCart,
                )
            }
            else -> CompareContent(
                state = state,
                onAddPrice = onAddPrice,
            )
        }
    }
}

@Composable
private fun CompareContent(
    state: CompareUiState,
    onAddPrice: (String, String) -> Unit,
) {
    val comparison = state.comparison ?: return
    val alfamidi = state.alfamidi
    val indomaret = state.indomaret
    val storeComparison = state.storeComparison
    val items = alfamidi?.lines?.map { it.item }.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CompareVerdict(
                state = state,
                storeComparison = storeComparison,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                alfamidi?.let { view ->
                    StoreSummaryCard(
                        view = view,
                        modifier = Modifier.weight(1f),
                    )
                }
                indomaret?.let { view ->
                    StoreSummaryCard(
                        view = view,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item {
            InfoNotice(
                text = "Perbandingan memakai observasi yang tersimpan di perangkat, bukan harga " +
                    "real-time platform. Harga promo/member mengikuti syarat; cabang dapat berbeda. " +
                    "Tidak ada kesimpulan toko termurah jika salah satu harga belum ada.",
                icon = Icons.Rounded.Info,
            )
        }
        item {
            SectionHeader(
                title = "Rincian per barang",
                subtitle = "${items.size} jenis barang yang sama di kedua toko",
            )
        }
        items(items, key = { it.id }) { item ->
            val aLine = alfamidi?.lines?.firstOrNull { it.item.barcode == item.barcode }
            val iLine = indomaret?.lines?.firstOrNull { it.item.barcode == item.barcode }
            ComparisonItemCard(
                name = item.productName,
                quantity = item.quantity,
                barcode = item.barcode,
                alfamidiLine = aLine,
                indomaretLine = iLine,
                onAddAlfamidi = { onAddPrice(item.barcode, Retailers.ALFAMIDI) },
                onAddIndomaret = { onAddPrice(item.barcode, Retailers.INDOMARET) },
            )
        }
        item {
            Text(
                text = "Perbandingan dihitung dari harga satuan efektif dan kuantitas yang sama. " +
                    "Biaya lain, stok, dan syarat promo di luar data tidak termasuk.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CompareVerdict(
    state: CompareUiState,
    storeComparison: app.cekhargaretail.domain.StoreComparison?,
) {
    val canConclude = storeComparison?.canConclude == true
    val cheaperRetailerId = storeComparison?.cheaperRetailerId
    val allEmpty = state.comparison?.views?.all { it.lines.isEmpty() } != false
    if (allEmpty) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = if (canConclude) FreshGreenContainer else WarningAmberContainer,
        contentColor = if (canConclude) FreshGreen else WarningAmber,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Icon(
                imageVector = if (canConclude) Icons.Rounded.EmojiEvents else Icons.Rounded.WarningAmber,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    !canConclude -> "Belum bisa menyimpulkan"
                    cheaperRetailerId == null -> "Harga sama"
                    else -> "Toko dengan total lebih rendah"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    !canConclude -> {
                        val aMissing = state.alfamidi?.totals?.unknownLineCount ?: 0
                        val iMissing = state.indomaret?.totals?.unknownLineCount ?: 0
                        "Lengkapi harga yang belum tersedia. Alfamidi: $aMissing harga belum ada · " +
                            "Indomaret: $iMissing harga belum ada. Selisih belum bisa disimpulkan."
                    }
                    cheaperRetailerId == null -> "Total referensi kedua toko sama."
                    else -> "${Retailers.displayName(cheaperRetailerId)} lebih murah sekitar " +
                        "${Rupiah.format(storeComparison?.difference ?: 0L)} untuk daftar ini."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!canConclude) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Selisih yang ditampilkan bukan kesimpulan final.",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun StoreSummaryCard(
    view: ResolvedCart,
    modifier: Modifier = Modifier,
) {
    val complete = view.totals.complete
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = Retailers.displayName(view.cart.retailerId),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = if (complete) "Harga lengkap" else "${view.totals.unknownLineCount} belum ada",
                style = MaterialTheme.typography.labelSmall,
                color = if (complete) FreshGreen else DangerRed,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = Rupiah.format(view.totals.effectiveTotal),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${view.totals.unitCount} unit" +
                    if (view.memberPricing) " · member" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (view.branchId != null) {
                Text(
                    text = "Filter cabang aktif",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ComparisonItemCard(
    name: String,
    quantity: Int,
    barcode: String,
    alfamidiLine: ResolvedCartLine?,
    indomaretLine: ResolvedCartLine?,
    onAddAlfamidi: () -> Unit,
    onAddIndomaret: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$quantity unit · $barcode",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.Rounded.CompareArrows,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StorePriceCell(
                    retailerId = Retailers.ALFAMIDI,
                    line = alfamidiLine,
                    onAddPrice = onAddAlfamidi,
                    modifier = Modifier.weight(1f),
                )
                StorePriceCell(
                    retailerId = Retailers.INDOMARET,
                    line = indomaretLine,
                    onAddPrice = onAddIndomaret,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StorePriceCell(
    retailerId: String,
    line: ResolvedCartLine?,
    onAddPrice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val price = line?.total?.effectiveUnitPrice
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = Retailers.displayName(retailerId),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (price == null) {
                Text(
                    text = "Belum ada",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(
                    onClick = onAddPrice,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("Tambah harga", style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Text(
                    text = Rupiah.format(price),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                line?.freshness?.let { freshness ->
                    FreshnessChip(freshness = freshness)
                }
            }
        }
    }
}
