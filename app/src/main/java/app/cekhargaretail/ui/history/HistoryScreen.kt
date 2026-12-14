@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.history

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.data.local.PriceReportEntity
import app.cekhargaretail.data.local.ScanHistoryEntity
import app.cekhargaretail.domain.ReportPolicy
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.SyncStatus
import app.cekhargaretail.domain.model.VerificationStatus
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.ConfirmDialog
import app.cekhargaretail.ui.components.EmptyState
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.OfflineBanner
import app.cekhargaretail.ui.components.VerificationChip
import app.cekhargaretail.ui.formatDateTime
import app.cekhargaretail.ui.timeAgo

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onOpenProduct: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var confirmClearScans by remember { mutableStateOf(false) }
    var reportToDelete by remember { mutableStateOf<PriceReportEntity?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CekTopBar(
                title = "Riwayat",
                actions = {
                    if (selectedTab == 0 && state.scans.isNotEmpty()) {
                        IconButton(onClick = { confirmClearScans = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus riwayat scan")
                        }
                    }
                },
            )
            OfflineBanner(
                visible = !state.online,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Scan (${state.scans.size})") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Laporan (${state.reports.size})") },
                )
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = {
                    Text(
                        if (selectedTab == 0) {
                            "Cari barcode atau nama di riwayat scan"
                        } else {
                            "Cari laporan berdasarkan nama atau barcode"
                        },
                    )
                },
            )
            val reports = state.reports.filter { report ->
                state.query.isBlank() ||
                    report.productName?.contains(state.query, ignoreCase = true) == true ||
                    report.barcode.contains(state.query)
            }
            if (selectedTab == 0) {
                if (state.scans.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.History,
                        title = if (state.query.isBlank()) "Belum ada riwayat scan" else "Tidak ada hasil",
                        message = "Riwayat scan tersimpan lokal dan tetap tersedia offline. " +
                            "Scan produk untuk mulai mencatat.",
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.scans, key = { it.id }) { scan ->
                            ScanHistoryRow(
                                scan = scan,
                                onOpen = { onOpenProduct(scan.barcode) },
                                onDelete = { viewModel.deleteScan(scan.id) },
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        InfoNotice(
                            text = "Semua laporan di bawah tersimpan lokal dengan status LOCAL_ONLY. " +
                                "Belum ada backend publik untuk berbagi atau memverifikasi laporan.",
                        )
                    }
                    if (reports.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Rounded.ReceiptLong,
                                title = if (state.query.isBlank()) {
                                    "Belum ada laporan harga"
                                } else {
                                    "Tidak ada laporan yang cocok"
                                },
                                message = "Tambahkan laporan dari halaman produk setelah melihat label " +
                                    "harga atau platform resmi.",
                            )
                        }
                    }
                    items(reports, key = { it.id }) { report ->
                        ReportHistoryRow(
                            report = report,
                            onOpenProduct = { onOpenProduct(report.barcode) },
                            onConfirm = { viewModel.confirmReport(report.id) },
                            onDelete = { reportToDelete = report },
                        )
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp),
        )
    }

    if (confirmClearScans) {
        ConfirmDialog(
            title = "Hapus riwayat scan?",
            message = "Semua riwayat scan akan dihapus. Produk, harga, dan laporan tidak terhapus.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { confirmClearScans = false },
            onConfirm = {
                confirmClearScans = false
                viewModel.clearScans()
            },
        )
    }
    reportToDelete?.let { report ->
        ConfirmDialog(
            title = "Hapus laporan?",
            message = "Laporan dan observasi harga yang terhubung akan dihapus dari perangkat.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { reportToDelete = null },
            onConfirm = {
                reportToDelete = null
                viewModel.deleteReport(report.id)
            },
        )
    }
}

@Composable
private fun ScanHistoryRow(
    scan: ScanHistoryEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scan.productName ?: "Barcode ${scan.barcode}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        scan.retailerId?.let(Retailers::displayName),
                        scan.barcode,
                        timeAgo(scan.scannedAt),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus dari riwayat",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ReportHistoryRow(
    report: PriceReportEntity,
    onOpenProduct: () -> Unit,
    onConfirm: () -> Unit,
    onDelete: () -> Unit,
) {
    val difference = ReportPolicy.difference(report.shelfPrice, report.checkoutPrice)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.productName ?: "Barcode ${report.barcode}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            Retailers.displayName(report.retailerId),
                            report.branchName,
                            formatDateTime(report.reportedAt),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                VerificationChip(status = report.verificationStatus)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PriceColumn("Label rak", report.shelfPrice)
                if (report.kind == ReportKind.DIFFERENCE) {
                    PriceColumn("Kasir", report.checkoutPrice)
                }
                if (report.promoPrice != null) {
                    PriceColumn("Promo", report.promoPrice)
                }
                if (difference != null) {
                    Column {
                        Text(
                            text = "Selisih",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = when {
                                difference > 0 -> "+${Rupiah.format(difference)}"
                                difference < 0 -> "−${Rupiah.format(-difference)}"
                                else -> "Rp0"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            if (!report.note.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = report.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (report.syncStatus == SyncStatus.LOCAL_ONLY) {
                        "Lokal · belum dibagikan"
                    } else {
                        report.syncStatus.name.lowercase()
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (report.evidencePath != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.Image,
                        contentDescription = "Ada foto bukti",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenProduct) { Text("Produk") }
                if (report.verificationStatus != VerificationStatus.USER_CONFIRMED &&
                    report.verificationStatus != VerificationStatus.OFFICIAL_VERIFIED
                ) {
                    TextButton(onClick = onConfirm) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Konfirmasi")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus laporan",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceColumn(label: String, value: Long?) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = Rupiah.format(value),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
