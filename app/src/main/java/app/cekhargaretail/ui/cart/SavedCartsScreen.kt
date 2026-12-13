@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.data.local.CartEntity
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.ConfirmDialog
import app.cekhargaretail.ui.components.EmptyState
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.OfflineBanner
import app.cekhargaretail.ui.formatDateTime

@Composable
fun SavedCartsScreen(
    viewModel: SavedCartsViewModel,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<CartEntity?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CekTopBar(title = "Daftar tersimpan", onBack = onBack)
            OfflineBanner(
                visible = !state.online,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (state.carts.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.BookmarkBorder,
                    title = "Belum ada daftar tersimpan",
                    message = "Simpan keranjang aktif dari halaman keranjang untuk dipakai lagi nanti. " +
                        "Daftar tersimpan tetap dapat dibuka offline.",
                    actionLabel = "Buka keranjang",
                    onAction = onOpenCart,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        InfoNotice(
                            text = "Memuat daftar akan mengganti keranjang aktif. Harga dihitung " +
                                "ulang dari observasi yang tersedia; harga tersimpan tetap menjadi cadangan.",
                        )
                    }
                    items(state.carts, key = { it.id }) { cart ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cart.title ?: "Daftar belanja",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = Retailers.displayName(cart.retailerId) +
                                            " · diubah ${formatDateTime(cart.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { pendingDelete = cart }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus daftar",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 8.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { viewModel.restore(cart.id, onOpenCart) }) {
                                    Icon(
                                        Icons.Rounded.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Muat ke keranjang")
                                }
                            }
                        }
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

    pendingDelete?.let { cart ->
        ConfirmDialog(
            title = "Hapus daftar?",
            message = "Daftar \"${cart.title ?: "Daftar belanja"}\" akan dihapus permanen. " +
                "Barang di keranjang aktif tidak terpengaruh.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                viewModel.delete(cart.id)
            },
        )
    }
}
