@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.account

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.domain.OfficialSources
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.SectionHeader
import app.cekhargaretail.ui.openExternalUrl

@Composable
fun AccountScreen(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var name by rememberSaveable(state.settings.profileName) {
        mutableStateOf(state.settings.profileName)
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CekTopBar(title = "Akun & login", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Profil lokal",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Tidak perlu akun untuk memakai aplikasi",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it.take(40) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Nama panggilan (opsional)") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null)
                                },
                                supportingText = {
                                    Text("Disimpan hanya di DataStore perangkat ini.")
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.saveName(name) }) {
                                    Text("Simpan nama")
                                }
                                if (name.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            name = ""
                                            viewModel.saveName("")
                                        },
                                    ) {
                                        Text("Kosongkan")
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    InfoNotice(
                        text = "Aplikasi tidak membuat akun cloud dan tidak menerima kata sandi, OTP, " +
                            "atau data pembayaran retailer. Login Alfamidi/Indomaret dilakukan di " +
                            "browser resmi milik masing-masing platform.",
                        icon = Icons.Rounded.Lock,
                    )
                }
                item {
                    SectionHeader(
                        title = "Login platform resmi",
                        subtitle = "Aplikasi membuka situs resmi, bukan meniru formulir login",
                    )
                }
                Retailers.all.forEach { retailer ->
                    item {
                        OfficialAccountCard(
                            retailerId = retailer.id,
                            onOpenAccount = {
                                context.openExternalUrl(OfficialSources.accountUrl(retailer.id))
                            },
                            onOpenCatalog = {
                                context.openExternalUrl(
                                    OfficialSources.priceLookupUrl(retailer.id, null, null),
                                )
                            },
                        )
                    }
                }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Yang perlu diketahui",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "• Aplikasi tidak dapat membaca sesi login browser.\n" +
                                    "• Harga member hanya dihitung jika Anda mengaktifkannya di " +
                                    "Pengaturan dan memang memiliki kartu member.\n" +
                                    "• Promo, stok, dan harga dapat berbeda per cabang serta " +
                                    "berubah kapan saja.\n" +
                                    "• Jangan pernah membagikan kata sandi atau OTP kepada " +
                                    "aplikasi pihak ketiga.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item {
                    SectionHeader(title = "Data dan pengaturan")
                }
                item {
                    AccountActionRow(
                        icon = Icons.Rounded.Settings,
                        title = "Pengaturan aplikasi",
                        subtitle = "Tema, kesegaran harga, member, dan hapus data",
                        onClick = onOpenSettings,
                    )
                }
                item {
                    AccountActionRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Privasi",
                        subtitle = "Kamera, OCR, dan penyimpanan lokal",
                        onClick = onOpenPrivacy,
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
private fun OfficialAccountCard(
    retailerId: String,
    onOpenAccount: () -> Unit,
    onOpenCatalog: () -> Unit,
) {
    val source = OfficialSources.forRetailer(retailerId)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenAccount, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(source.accountLabel)
                }
                OutlinedButton(onClick = onOpenCatalog, modifier = Modifier.fillMaxWidth()) {
                    Text("Buka katalog resmi")
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Kredensial tidak pernah diminta atau disimpan oleh aplikasi ini.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
