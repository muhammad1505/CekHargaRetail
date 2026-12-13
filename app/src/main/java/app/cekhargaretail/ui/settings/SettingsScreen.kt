@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.settings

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
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.ThemeMode
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.ConfirmDialog
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.SectionHeader
import app.cekhargaretail.ui.formatDateTime
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenBranches: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings = state.settings
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmClearAll by remember { mutableStateOf(false) }
    var confirmClearScans by remember { mutableStateOf(false) }
    var freshnessHours by remember(settings.freshnessHours) {
        mutableFloatStateOf(settings.freshnessHours.toFloat())
    }
    var warningDays by remember(settings.warningDays) {
        mutableFloatStateOf(settings.warningDays.toFloat())
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CekTopBar(title = "Pengaturan", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionHeader(title = "Tampilan")
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeChip(
                            label = "Sistem",
                            icon = Icons.Rounded.SettingsBrightness,
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { viewModel.setTheme(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeChip(
                            label = "Terang",
                            icon = Icons.Rounded.LightMode,
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { viewModel.setTheme(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeChip(
                            label = "Gelap",
                            icon = Icons.Rounded.DarkMode,
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { viewModel.setTheme(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    SectionHeader(
                        title = "Kesegaran harga",
                        subtitle = "Menentukan label Terbaru, Perlu diperiksa, Kedaluwarsa",
                    )
                }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Harga dianggap terbaru selama ${freshnessHours.roundToInt()} jam",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Slider(
                                value = freshnessHours,
                                onValueChange = { freshnessHours = it },
                                valueRange = 1f..72f,
                                steps = 70,
                                onValueChangeFinished = {
                                    viewModel.setFreshness(
                                        freshnessHours.roundToInt(),
                                        warningDays.roundToInt(),
                                    )
                                },
                            )
                            Text(
                                text = "Setelah itu perlu diperiksa; lewat ${warningDays.roundToInt()} " +
                                    "hari ditandai kedaluwarsa.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = warningDays,
                                onValueChange = { warningDays = it },
                                valueRange = 1f..30f,
                                steps = 28,
                                onValueChangeFinished = {
                                    viewModel.setFreshness(
                                        freshnessHours.roundToInt(),
                                        warningDays.roundToInt(),
                                    )
                                },
                            )
                        }
                    }
                }
                item {
                    SectionHeader(title = "Scanner")
                }
                item {
                    SettingSwitchRow(
                        title = "Suara saat scan",
                        subtitle = "Bunyi pendek saat barcode terbaca",
                        checked = settings.soundEnabled,
                        onCheckedChange = viewModel::setSound,
                    )
                }
                item {
                    SettingSwitchRow(
                        title = "Getaran",
                        subtitle = "Haptik saat barcode terbaca",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = viewModel::setHaptics,
                    )
                }
                item {
                    SettingSwitchRow(
                        title = "Mode scan berkelanjutan",
                        subtitle = "Tetap di kamera setelah satu barcode terbaca",
                        checked = settings.continuousScan,
                        onCheckedChange = viewModel::setContinuous,
                    )
                }
                item {
                    SectionHeader(
                        title = "Harga member",
                        subtitle = "Hanya dipakai jika Anda benar-benar anggota",
                    )
                }
                Retailers.all.forEach { retailer ->
                    item {
                        SettingSwitchRow(
                            title = "Member ${retailer.displayName}",
                            subtitle = "Harga member ikut dihitung di keranjang",
                            checked = settings.isMember(retailer.id),
                            onCheckedChange = { viewModel.setMember(retailer.id, it) },
                        )
                    }
                }
                item {
                    SectionHeader(title = "Akun dan data")
                }
                item {
                    SettingActionRow(
                        icon = Icons.Rounded.AccountCircle,
                        title = "Akun & login platform",
                        subtitle = "Tidak menyimpan kata sandi retailer",
                        onClick = onOpenAccount,
                    )
                }
                item {
                    SettingActionRow(
                        icon = Icons.Rounded.LocationOn,
                        title = "Cabang toko",
                        subtitle = "Filter harga per cabang yang Anda pilih",
                        onClick = onOpenBranches,
                    )
                }
                item {
                    SettingActionRow(
                        icon = Icons.Rounded.Info,
                        title = "Tentang aplikasi",
                        subtitle = "Versi, sumber data, changelog",
                        onClick = onOpenAbout,
                    )
                }
                item {
                    SettingActionRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Privasi",
                        subtitle = "Data lokal, kamera, dan Open Food Facts",
                        onClick = onOpenPrivacy,
                    )
                }
                item {
                    InfoNotice(
                        text = "Pembaruan metadata produk terakhir: " +
                            formatDateTime(settings.lastProductSyncAt) +
                            ". Harga tidak diambil otomatis dari platform retailer.",
                    )
                }
                item {
                    OutlinedButton(
                        onClick = { confirmClearScans = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus riwayat scan saja")
                    }
                }
                item {
                    Button(
                        onClick = { confirmClearAll = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        enabled = !state.clearing,
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.clearing) "Menghapus…" else "Hapus semua data lokal")
                    }
                }
                item {
                    Text(
                        text = "Menghapus data lokal akan menghapus produk tersimpan, observasi " +
                            "harga, laporan, riwayat, keranjang, favorit, cabang, dan foto. " +
                            "Tindakan ini tidak dapat dibatalkan.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (confirmClearScans) {
        ConfirmDialog(
            title = "Hapus riwayat scan?",
            message = "Hanya riwayat scan yang dihapus. Produk, harga, dan laporan tetap ada.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { confirmClearScans = false },
            onConfirm = {
                confirmClearScans = false
                viewModel.clearScanHistory()
            },
        )
    }
    if (confirmClearAll) {
        ConfirmDialog(
            title = "Hapus semua data lokal?",
            message = "Seluruh produk, harga, laporan, riwayat, keranjang, favorit, cabang, dan " +
                "foto akan dihapus dari perangkat. Tindakan ini tidak dapat dibatalkan.",
            confirmLabel = "Hapus semua",
            destructive = true,
            onDismiss = { confirmClearAll = false },
            onConfirm = {
                confirmClearAll = false
                viewModel.clearAllLocalData()
            },
        )
    }
}

@Composable
private fun ThemeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
        modifier = modifier,
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun SettingActionRow(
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
