@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.about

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cekhargaretail.BuildConfig
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.SectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val context = LocalContext.current
    val appVersion = BuildConfig.VERSION_NAME
    val versionCode = BuildConfig.VERSION_CODE
    val changelog by produceState<String?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val text = context.assets.open("changelog.md")
                    .bufferedReader()
                    .use { it.readText() }
                extractReleaseNotes(text, BuildConfig.VERSION_NAME)
            }.getOrNull()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CekTopBar(title = "Tentang", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "CekHarga Retail",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Versi $appVersion ($versionCode)",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Referensi harga dan daftar belanja untuk Alfamidi dan " +
                                "Indomaret. Setiap harga menyertakan sumber dan waktu, dan " +
                                "aplikasi tidak mengklaim harga resmi tanpa bukti.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item {
                InfoNotice(
                    text = "Tidak ada API harga resmi Alfamidi/Indomaret yang tersedia untuk " +
                        "aplikasi ini. Harga berasal dari observasi pengguna di perangkat dan " +
                        "input manual. Metadata produk berasal dari Open Food Facts.",
                    icon = Icons.Rounded.WarningAmber,
                )
            }
            item {
                SectionHeader(title = "Sumber data")
            }
            item {
                AboutRow(
                    icon = Icons.Rounded.Storage,
                    title = "Open Food Facts",
                    body = "Nama, merek, ukuran, kategori, dan foto produk. Open Food Facts " +
                        "tidak menyediakan harga jual. Metadata dapat tidak lengkap atau usang.",
                )
            }
            item {
                AboutRow(
                    icon = Icons.Rounded.Info,
                    title = "Observasi pengguna",
                    body = "Harga yang Anda lihat dan catat, disimpan sebagai data lokal " +
                        "dengan status belum terverifikasi. Laporan tidak menggantikan data resmi.",
                )
            }
            item {
                AboutRow(
                    icon = Icons.Rounded.Update,
                    title = "Kesegaran data",
                    body = "Harga ditandai Terbaru, Perlu diperiksa, atau Kedaluwarsa sesuai " +
                        "ambang di Pengaturan. Label tersebut tidak menjamin harga di kasir.",
                )
            }
            item {
                SectionHeader(
                    title = "Keterbatasan yang jujur",
                )
            }
            item {
                Text(
                    text = "• Aplikasi tidak melakukan scraping atau login otomatis ke platform " +
                        "retailer.\n" +
                        "• Harga promo, member, dan stok dapat berbeda per cabang dan berubah " +
                        "kapan saja.\n" +
                        "• Laporan pengguna hanya tersimpan di perangkat ini (LOCAL_ONLY) dan " +
                        "belum dibagikan ke server.\n" +
                        "• Perbandingan toko tidak menyimpulkan pemenang jika harga belum lengkap.\n" +
                        "• Fitur login membuka halaman resmi di browser; aplikasi tidak meminta " +
                        "kata sandi atau OTP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                SectionHeader(title = "Catatan rilis")
            }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Changelog dari README",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        val notes = changelog
                        if (notes == null) {
                            Text(
                                text = "Memuat catatan rilis…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            SelectionContainer {
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            item {
                TextButton(onClick = onOpenPrivacy) {
                    Text("Baca kebijakan privasi")
                }
            }
        }
    }
}

private fun extractReleaseNotes(text: String, version: String): String {
    val marker = "## Rilis $version"
    val start = text.indexOf(marker)
    if (start < 0) return text.trim()
    val contentStart = start + marker.length
    val nextHeading = text.indexOf("\n## ", contentStart)
    val end = if (nextHeading >= 0) nextHeading else text.length
    return text.substring(contentStart, end).trim()
}

@Composable
private fun AboutRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
