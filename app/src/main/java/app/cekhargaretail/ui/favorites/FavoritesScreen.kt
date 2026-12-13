@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.EmptyState
import app.cekhargaretail.ui.components.OfflineBanner
import app.cekhargaretail.ui.components.ProductRow

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    onOpenProduct: (String) -> Unit,
    onOpenDashboard: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CekTopBar(title = "Favorit")
            OfflineBanner(
                visible = !state.online,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (state.products.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = "Belum ada produk favorit",
                    message = "Simpan produk dari halaman detail agar mudah dicek kembali.",
                    actionLabel = "Cari produk",
                    onAction = onOpenDashboard,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.products, key = { it.barcode }) { product ->
                        ProductRow(
                            name = product.name,
                            brand = product.brand,
                            size = product.size,
                            barcode = product.barcode,
                            imageUrl = product.imageUrl,
                            localImagePath = product.localImagePath,
                            onClick = { onOpenProduct(product.barcode) },
                            trailing = {
                                IconButton(onClick = { viewModel.remove(product.barcode) }) {
                                    Icon(
                                        Icons.Rounded.Favorite,
                                        contentDescription = "Hapus dari favorit",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            },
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
}
