@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RemoveShoppingCart
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.data.local.CartItemEntity
import app.cekhargaretail.data.repository.ResolvedCart
import app.cekhargaretail.data.repository.ResolvedCartLine
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.AppliedPrice
import app.cekhargaretail.domain.model.PriceFreshness
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.components.AppPill
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.EmptyState
import app.cekhargaretail.ui.components.FreshnessChip
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.OfflineBanner
import app.cekhargaretail.ui.components.ProductThumbnail
import app.cekhargaretail.ui.components.QuantityStepper
import app.cekhargaretail.ui.components.RetailerSelector
import app.cekhargaretail.ui.components.SourceChip
import app.cekhargaretail.ui.formatDateTime
import app.cekhargaretail.ui.theme.WarningAmber
import app.cekhargaretail.ui.theme.WarningAmberContainer

@Composable
fun CartScreen(
    viewModel: CartViewModel,
    onOpenScanner: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenSavedCarts: () -> Unit,
    onAddPrice: (String, String) -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resolved = state.resolved
    val snackbarHostState = remember { SnackbarHostState() }
    var manualPriceItem by remember { mutableStateOf<CartItemEntity?>(null) }
    var quantityItem by remember { mutableStateOf<CartItemEntity?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (message.contains("disimpan")) "Lihat daftar" else null,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) onOpenSavedCarts()
        viewModel.consumeMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CekTopBar(
                title = "Keranjang",
                actions = {
                    IconButton(onClick = onOpenSavedCarts) {
                        Icon(Icons.Rounded.BookmarkBorder, contentDescription = "Daftar tersimpan")
                    }
                },
            )
            OfflineBanner(
                visible = !state.online,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (resolved == null || resolved.lines.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "Keranjang masih kosong",
                    message = "Scan produk atau cari dari beranda. Keranjang berjalan offline " +
                        "dan tidak memerlukan akun.",
                    actionLabel = "Scan produk",
                    onAction = onOpenScanner,
                    modifier = Modifier.weight(1f),
                )
                if (state.savedCarts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onOpenSavedCarts,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.BookmarkBorder, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Buka ${state.savedCarts.size} daftar tersimpan")
                    }
                }
            } else {
                CartContent(
                    state = state,
                    resolved = resolved,
                    onSelectRetailer = viewModel::selectRetailer,
                    onIncrement = viewModel::increment,
                    onDecrement = viewModel::decrement,
                    onEditQuantity = { quantityItem = it },
                    onRemove = viewModel::remove,
                    onManualPrice = { manualPriceItem = it },
                    onAddPrice = onAddPrice,
                    onOpenProduct = onOpenProduct,
                    onCompare = onOpenCompare,
                    onSave = { showSaveDialog = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp),
        )
    }

    manualPriceItem?.let { item ->
        ManualPriceDialog(
            item = item,
            retailerId = resolved?.cart?.retailerId ?: Retailers.ALFAMIDI,
            onDismiss = { manualPriceItem = null },
            onConfirm = { value ->
                manualPriceItem = null
                viewModel.setManualPrice(item.id, value)
            },
        )
    }
    quantityItem?.let { item ->
        QuantityDialog(
            item = item,
            onDismiss = { quantityItem = null },
            onConfirm = { value ->
                quantityItem = null
                viewModel.setQuantity(item.id, value)
            },
        )
    }
    if (showSaveDialog) {
        SaveCartDialog(
            saving = state.saving,
            onDismiss = { showSaveDialog = false },
            onConfirm = { title ->
                viewModel.saveCart(title) { showSaveDialog = false }
            },
        )
    }
}

@Composable
private fun CartContent(
    state: CartUiState,
    resolved: ResolvedCart,
    onSelectRetailer: (String) -> Unit,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onEditQuantity: (CartItemEntity) -> Unit,
    onRemove: (String) -> Unit,
    onManualPrice: (CartItemEntity) -> Unit,
    onAddPrice: (String, String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onCompare: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                RetailerSelector(
                    selectedRetailerId = resolved.cart.retailerId,
                    onSelect = onSelectRetailer,
                )
            }
            item {
                Text(
                    text = listOfNotNull(
                        "Harga dihitung untuk ${Retailers.displayName(resolved.cart.retailerId)}",
                        resolved.branchId?.let { "cabang terpilih" },
                        if (resolved.memberPricing) "member aktif" else null,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(resolved.lines, key = { it.item.id }) { line ->
                CartLineCard(
                    line = line,
                    retailerId = resolved.cart.retailerId,
                    onIncrement = { onIncrement(line.item.id) },
                    onDecrement = { onDecrement(line.item.id) },
                    onEditQuantity = { onEditQuantity(line.item) },
                    onRemove = { onRemove(line.item.id) },
                    onManualPrice = { onManualPrice(line.item) },
                    onAddPrice = { onAddPrice(line.item.barcode, resolved.cart.retailerId) },
                    onOpenProduct = { onOpenProduct(line.item.barcode) },
                )
            }
            item {
                TotalsCard(resolved = resolved)
            }
            item {
                InfoNotice(
                    text = "Keranjang adalah daftar belanja, bukan transaksi. Harga promo/member " +
                        "mengikuti syarat yang tertera. Total tidak diklaim sebagai harga final toko.",
                )
            }
        }
        BottomCartBar(
            resolved = resolved,
            onCompare = onCompare,
            onSave = onSave,
        )
    }
}

@Composable
private fun CartLineCard(
    line: ResolvedCartLine,
    retailerId: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEditQuantity: () -> Unit,
    onRemove: () -> Unit,
    onManualPrice: () -> Unit,
    onAddPrice: () -> Unit,
    onOpenProduct: () -> Unit,
) {
    val item = line.item
    val total = line.total
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProductThumbnail(
                    imageUrl = item.imageUrl,
                    localImagePath = item.localImagePath,
                    modifier = Modifier.size(58.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.productName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(onClick = onOpenProduct),
                    )
                    Text(
                        text = listOfNotNull(
                            item.size?.takeIf { it.isNotBlank() },
                            "Barcode ${item.barcode}",
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus barang",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuantityStepper(
                    quantity = item.quantity,
                    onDecrease = onDecrement,
                    onIncrease = onIncrement,
                    onEdit = onEditQuantity,
                )
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Rupiah.format(total.effectiveUnitPrice) + " / pcs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = total.subtotal?.let(Rupiah::format) ?: "Belum ada harga",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppliedPricePill(total.appliedPrice)
                line.price?.let { price ->
                    SourceChip(source = price.source)
                    app.cekhargaretail.ui.components.VerificationChip(status = price.verification)
                }
                if (line.usedSnapshot) {
                    AppPill(
                        text = "Harga tersimpan",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (line.price != null && total.appliedPrice != AppliedPrice.UNKNOWN) {
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FreshnessChip(freshness = line.freshness)
                    Text(
                        text = "Diperiksa ${formatDateTime(line.price.observedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (total.unknownPrice) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Harga belum tersedia. Isi manual atau tambahkan observasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onManualPrice) { Text("Isi manual") }
                    TextButton(onClick = onAddPrice) { Text("Tambah observasi") }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(onClick = onManualPrice) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (item.manualUnitPrice != null) "Ubah manual" else "Harga manual",
                        )
                    }
                    if (line.price?.promoPrice != null) {
                        Text(
                            text = "Promo min. ${line.price.promoMinQty}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = Retailers.displayName(retailerId),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppliedPricePill(applied: AppliedPrice) {
    val text = when (applied) {
        AppliedPrice.PROMO -> "Promo"
        AppliedPrice.MEMBER -> "Member"
        AppliedPrice.MANUAL -> "Manual"
        AppliedPrice.NORMAL -> "Normal"
        AppliedPrice.UNKNOWN -> "Tanpa harga"
    }
    AppPill(
        text = text,
        containerColor = when (applied) {
            AppliedPrice.PROMO -> MaterialTheme.colorScheme.primaryContainer
            AppliedPrice.MEMBER -> MaterialTheme.colorScheme.secondaryContainer
            AppliedPrice.MANUAL -> MaterialTheme.colorScheme.tertiaryContainer
            AppliedPrice.NORMAL -> MaterialTheme.colorScheme.surfaceVariant
            AppliedPrice.UNKNOWN -> MaterialTheme.colorScheme.errorContainer
        },
        contentColor = when (applied) {
            AppliedPrice.PROMO -> MaterialTheme.colorScheme.onPrimaryContainer
            AppliedPrice.MEMBER -> MaterialTheme.colorScheme.onSecondaryContainer
            AppliedPrice.MANUAL -> MaterialTheme.colorScheme.onTertiaryContainer
            AppliedPrice.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
            AppliedPrice.UNKNOWN -> MaterialTheme.colorScheme.onErrorContainer
        },
    )
}

@Composable
private fun TotalsCard(resolved: ResolvedCart) {
    val totals = resolved.totals
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Ringkasan",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            TotalRow("Harga normal", totals.normalTotal)
            if (totals.promoDiscount > 0) {
                TotalRow("Hemat promo", -totals.promoDiscount, MaterialTheme.colorScheme.primary)
            }
            if (totals.memberDiscount > 0) {
                TotalRow("Hemat member", -totals.memberDiscount, MaterialTheme.colorScheme.primary)
            }
            if (totals.manualSavings > 0) {
                TotalRow("Selisih harga manual", -totals.manualSavings, MaterialTheme.colorScheme.tertiary)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = if (totals.complete) "Total referensi" else "Total harga diketahui",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = Rupiah.format(totals.effectiveTotal),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (!totals.complete) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningAmberContainer,
                    contentColor = WarningAmber,
                ) {
                    Text(
                        text = "${totals.unknownLineCount} barang belum memiliki harga. " +
                            "Total belum final dan tidak boleh dianggap total belanja.",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            Text(
                text = "${totals.itemTypeCount} jenis · ${totals.unitCount} unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TotalRow(label: String, value: Long, color: androidx.compose.ui.graphics.Color? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = (if (value < 0) "−" else "") + Rupiah.format(kotlin.math.abs(value)),
            style = MaterialTheme.typography.bodySmall,
            color = color ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun BottomCartBar(
    resolved: ResolvedCart,
    onCompare: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (resolved.totals.complete) {
                            "Total referensi"
                        } else {
                            "Total belum lengkap"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Rupiah.format(resolved.totals.effectiveTotal),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCompare) {
                        Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bandingkan")
                    }
                    Button(onClick = onSave) {
                        Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan")
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualPriceDialog(
    item: CartItemEntity,
    retailerId: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(item.id) {
        mutableStateOf(item.manualUnitPrice?.toString().orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Harga manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "Harga manual berlaku untuk ${Retailers.displayName(retailerId)} dan " +
                        "mengalahkan harga referensi di keranjang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { input -> value = input.filter(Char::isDigit).take(9) },
                    label = { Text("Harga per unit") },
                    prefix = { Text("Rp") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text(
                    text = "Kosongkan untuk menghapus harga manual.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

@Composable
private fun QuantityDialog(
    item: CartItemEntity,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var value by remember(item.id) { mutableStateOf(item.quantity.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah jumlah") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.productName, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = value,
                    onValueChange = { input -> value = input.filter(Char::isDigit).take(2) },
                    label = { Text("Jumlah (1–99)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    value.toIntOrNull()?.let {
                        onConfirm(it)
                    }
                },
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun SaveCartDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Simpan daftar belanja") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Keranjang aktif akan disimpan dan diganti dengan keranjang baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Nama daftar") },
                    placeholder = { Text("Belanja mingguan") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title) },
                enabled = !saving,
            ) { Text(if (saving) "Menyimpan…" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
