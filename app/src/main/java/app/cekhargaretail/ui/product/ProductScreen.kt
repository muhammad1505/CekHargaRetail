@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.product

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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.domain.CartCalculator
import app.cekhargaretail.domain.CartLineInput
import app.cekhargaretail.domain.OfficialSources
import app.cekhargaretail.domain.PriceFreshnessCalculator
import app.cekhargaretail.domain.Rupiah
import app.cekhargaretail.domain.model.AppliedPrice
import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.PriceFreshness
import app.cekhargaretail.domain.model.Product
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.EmptyState
import app.cekhargaretail.ui.components.FreshnessChip
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.InlineError
import app.cekhargaretail.ui.components.LoadingPanel
import app.cekhargaretail.ui.components.OfflineBanner
import app.cekhargaretail.ui.components.PriceValue
import app.cekhargaretail.ui.components.ProductThumbnail
import app.cekhargaretail.ui.components.RetailerSelector
import app.cekhargaretail.ui.components.SectionHeader
import app.cekhargaretail.ui.components.SourceChip
import app.cekhargaretail.ui.components.VerificationChip
import app.cekhargaretail.ui.formatDate
import app.cekhargaretail.ui.formatDateTime
import app.cekhargaretail.ui.freshnessExplanation
import app.cekhargaretail.ui.openExternalUrl
import app.cekhargaretail.ui.timeAgo

@Composable
fun ProductScreen(
    viewModel: ProductViewModel,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onAddProduct: (String) -> Unit,
    onAddPrice: (String, String, ReportKind) -> Unit,
    onOpenOcr: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = "Lihat keranjang",
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) onOpenCart()
        viewModel.consumeMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CekTopBar(
                title = state.product?.name ?: "Produk",
                onBack = onBack,
                actions = {
                    if (state.product != null) {
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                imageVector = if (state.isFavorite) {
                                    Icons.Rounded.Favorite
                                } else {
                                    Icons.Rounded.FavoriteBorder
                                },
                                contentDescription = if (state.isFavorite) {
                                    "Hapus dari favorit"
                                } else {
                                    "Simpan ke favorit"
                                },
                                tint = if (state.isFavorite) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                    IconButton(onClick = onOpenCart) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = "Keranjang")
                    }
                },
            )
            when {
                state.loading && state.product == null -> {
                    LoadingPanel(message = "Mencari produk…")
                }
                state.product == null -> {
                    NoProductContent(
                        state = state,
                        onAddProduct = { onAddProduct(state.barcode) },
                        onRetry = viewModel::retryLookup,
                    )
                }
                else -> {
                    ProductContent(
                        state = state,
                        onSelectRetailer = viewModel::selectRetailer,
                        onAddToCart = viewModel::addToCart,
                        onAddPrice = { kind -> onAddPrice(state.barcode, state.selectedRetailerId, kind) },
                        onOpenOcr = { onOpenOcr(state.barcode) },
                        onOpenOfficial = {
                            context.openExternalUrl(
                                OfficialSources.priceLookupUrl(
                                    state.selectedRetailerId,
                                    state.product?.name ?: state.barcode,
                                    state.barcode,
                                ),
                            )
                        },
                    )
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
}

@Composable
private fun NoProductContent(
    state: ProductUiState,
    onAddProduct: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OfflineBanner(visible = !state.online)
        if (state.lookupError != null) {
            InlineError(
                message = state.lookupError,
                onRetry = onRetry,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        EmptyState(
            icon = Icons.Rounded.ReceiptLong,
            title = "Produk belum ada di arsip",
            message = "Barcode ${state.barcode} belum ditemukan. Tambahkan produk secara manual " +
                "atau periksa koneksi internet untuk mencari metadata Open Food Facts.",
            actionLabel = "Tambah produk",
            onAction = onAddProduct,
        )
        InfoNotice(
            text = "Metadata produk bukan bukti harga. Harga tetap harus dicek pada label toko " +
                "atau platform resmi.",
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun ProductContent(
    state: ProductUiState,
    onSelectRetailer: (String) -> Unit,
    onAddToCart: () -> Unit,
    onAddPrice: (ReportKind) -> Unit,
    onOpenOcr: () -> Unit,
    onOpenOfficial: () -> Unit,
) {
    val product = state.product ?: return
    val selected = state.selectedPrice
    val effective = remember(selected, state.settings.memberAlfamidi, state.settings.memberIndomaret) {
        selected?.let { price ->
            CartCalculator.calculate(
                listOf(
                    CartLineInput(
                        barcode = product.barcode,
                        name = product.name,
                        quantity = 1,
                        normalPrice = price.normalPrice,
                        promoPrice = price.promoPrice,
                        memberPrice = price.memberPrice,
                        promoMinQty = price.promoMinQty,
                        memberPricing = state.settings.isMember(price.retailerId),
                    ),
                ),
            ).lines.firstOrNull()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { OfflineBanner(visible = !state.online) }
        item {
            ProductHeader(product = product)
        }
        item {
            InfoNotice(
                text = "Harga di bawah adalah referensi, bukan harga resmi. Setiap sumber " +
                    "menyertakan waktu dan status verifikasi. Cek platform resmi sebelum membayar.",
                icon = Icons.Rounded.Storefront,
            )
        }
        item {
            SectionHeader(
                title = "Harga di toko",
                subtitle = state.branchName ?: "Semua cabang",
            )
        }
        item {
            RetailerSelector(
                selectedRetailerId = state.selectedRetailerId,
                onSelect = onSelectRetailer,
            )
        }
        item {
            if (selected == null) {
                NoPriceCard(
                    retailerName = Retailers.displayName(state.selectedRetailerId),
                    branchName = state.branchName,
                    onAddPrice = { onAddPrice(ReportKind.PRICE) },
                    onOpenOfficial = onOpenOfficial,
                )
            } else {
                SelectedPriceCard(
                    price = selected,
                    freshness = state.selectedFreshness,
                    settings = state.settings,
                    appliedPrice = effective?.appliedPrice ?: AppliedPrice.NORMAL,
                    effectivePrice = effective?.effectiveUnitPrice ?: selected.normalPrice,
                    promoEligible = effective?.promoEligible ?: false,
                    branchName = state.branchName,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAddToCart,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah ke keranjang")
                }
                OutlinedButton(
                    onClick = onOpenOfficial,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka platform")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onAddPrice(ReportKind.PRICE) }) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah harga")
                }
                TextButton(onClick = { onAddPrice(ReportKind.DIFFERENCE) }) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Laporkan selisih")
                }
                TextButton(onClick = onOpenOcr) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("OCR label")
                }
            }
        }
        if (state.lookupError != null) {
            item { InlineError(message = state.lookupError, onRetry = {}) }
        }
        item {
            PriceHistorySection(
                prices = state.prices,
                settings = state.settings,
            )
        }
        item {
            OfficialPriceLinks(
                product = product,
                selectedRetailerId = state.selectedRetailerId,
            )
        }
        item {
            Text(
                text = "Barcode: ${product.barcode}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProductHeader(product: Product) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            ProductThumbnail(
                imageUrl = product.imageUrl,
                localImagePath = product.localImagePath,
                modifier = Modifier.size(104.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        product.brand?.takeIf { it.isNotBlank() },
                        product.variant?.takeIf { it.isNotBlank() },
                        product.size?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifEmpty { "Tanpa merek" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                product.category?.takeIf { it.isNotBlank() }?.let { category ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
                SelectionContainer {
                    Text(
                        text = product.barcode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoPriceCard(
    retailerName: String,
    branchName: String?,
    onAddPrice: () -> Unit,
    onOpenOfficial: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Belum ada harga di $retailerName",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = listOfNotNull(
                    branchName?.let { "Cabang $it" },
                    "Harga belum tersedia bukan berarti gratis.",
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAddPrice) { Text("Tambah harga") }
                OutlinedButton(onClick = onOpenOfficial) { Text("Cek platform") }
            }
        }
    }
}

@Composable
private fun SelectedPriceCard(
    price: PriceCandidate,
    freshness: PriceFreshness,
    settings: app.cekhargaretail.domain.model.AppSettings,
    appliedPrice: AppliedPrice,
    effectivePrice: Long?,
    promoEligible: Boolean,
    branchName: String?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (appliedPrice) {
                            AppliedPrice.PROMO -> "Harga promo"
                            AppliedPrice.MEMBER -> "Harga member"
                            AppliedPrice.MANUAL -> "Harga manual"
                            AppliedPrice.UNKNOWN -> "Harga belum tersedia"
                            AppliedPrice.NORMAL -> "Harga normal"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PriceValue(value = effectivePrice)
                }
                FreshnessChip(freshness = freshness)
            }
            if (price.normalPrice != null && effectivePrice != null && effectivePrice < price.normalPrice) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Harga normal ${Rupiah.format(price.normalPrice)} · hemat " +
                        Rupiah.format(price.normalPrice - effectivePrice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SourceChip(source = price.source)
                VerificationChip(status = price.verification)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Diamati ${formatDateTime(price.observedAt)} (${timeAgo(price.observedAt)})" +
                    (branchName?.let { " · $it" } ?: " · semua cabang"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = freshnessExplanation(
                    freshness = freshness,
                    freshnessHours = settings.freshnessHours,
                    warningDays = settings.warningDays,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (price.promoPrice != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Promo ${Rupiah.format(price.promoPrice)} · min. ${price.promoMinQty} pcs" +
                        if (promoEligible) " · memenuhi syarat" else " · belum memenuhi syarat",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (promoEligible) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (price.memberPrice != null) {
                Text(
                    text = "Harga member ${Rupiah.format(price.memberPrice)}" +
                        if (settings.isMember(price.retailerId)) " · member aktif" else " · member nonaktif",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!price.note.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = price.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (price.validUntil != null) {
                Text(
                    text = "Berlaku sampai ${formatDate(price.validUntil)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (price.source != app.cekhargaretail.domain.model.PriceSource.OFFICIAL) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bukan data resmi toko. Verifikasi ulang di platform atau label.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun PriceHistorySection(
    prices: List<PriceCandidate>,
    settings: app.cekhargaretail.domain.model.AppSettings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Semua observasi",
            subtitle = "Urut dari sumber dan waktu terpilih, bukan rata-rata",
        )
        if (prices.isEmpty()) {
            InfoNotice(text = "Belum ada observasi harga untuk produk ini.")
        } else {
            prices.sortedWith(
                compareByDescending<PriceCandidate> { it.observedAt },
            ).forEach { price ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = Retailers.displayName(price.retailerId),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            FreshnessChip(
                                freshness = PriceFreshnessCalculator.evaluate(
                                    observedAt = price.observedAt,
                                    now = System.currentTimeMillis(),
                                    freshnessHours = settings.freshnessHours,
                                    warningDays = settings.warningDays,
                                ),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = Rupiah.format(price.normalPrice),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            price.promoPrice?.let {
                                Text(
                                    text = "promo ${Rupiah.format(it)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SourceChip(source = price.source)
                            VerificationChip(status = price.verification)
                        }
                        Text(
                            text = listOfNotNull(
                                timeAgo(price.observedAt),
                                price.branchId?.let { "cabang" },
                                price.promoNote,
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficialPriceLinks(
    product: Product,
    selectedRetailerId: String,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionHeader(
            title = "Cek pembaruan di platform",
            subtitle = "Aplikasi membuka situs resmi, tidak menyalin data secara diam-diam",
        )
        InfoNotice(
            text = "Harga platform dapat berubah kapan saja dan bisa berbeda per cabang. " +
                "Setelah melihat harga terbaru, tambahkan observasi agar waktu dan sumbernya tercatat.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Retailers.all.forEach { retailer ->
                OutlinedButton(
                    onClick = {
                        context.openExternalUrl(
                            OfficialSources.priceLookupUrl(
                                retailer.id,
                                product.name,
                                product.barcode,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (retailer.id == selectedRetailerId) {
                            "${retailer.displayName} (dipilih)"
                        } else {
                            retailer.displayName
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
