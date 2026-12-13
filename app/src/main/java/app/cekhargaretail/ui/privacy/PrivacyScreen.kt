@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.cekhargaretail.ui.privacy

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.cekhargaretail.ui.components.CekTopBar
import app.cekhargaretail.ui.components.InfoNotice
import app.cekhargaretail.ui.components.SectionHeader

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        CekTopBar(title = "Privasi", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                InfoNotice(
                    text = "CekHarga Retail bekerja offline-first. Produk, harga, laporan, " +
                        "keranjang, favorit, riwayat, dan cabang disimpan di perangkat ini. " +
                        "Tidak ada akun cloud dan tidak ada unggahan otomatis.",
                    icon = Icons.Rounded.Lock,
                )
            }
            item { SectionHeader(title = "Kamera dan foto") }
            item {
                PrivacyRow(
                    icon = Icons.Rounded.CameraAlt,
                    title = "Kamera",
                    body = "Kamera dipakai untuk membaca barcode dan memfoto label harga. " +
                        "Pemrosesan barcode dan OCR dilakukan di perangkat dengan ML Kit. " +
                        "Foto OCR disimpan di cache privat aplikasi dan tidak diunggah otomatis.",
                )
            }
            item {
                PrivacyRow(
                    icon = Icons.Rounded.Storage,
                    title = "Foto bukti",
                    body = "Jika Anda melampirkan foto bukti pada laporan, file disalin ke " +
                        "penyimpanan privat aplikasi. Foto tidak dibagikan ke server mana pun.",
                )
            }
            item { SectionHeader(title = "Koneksi internet") }
            item {
                PrivacyRow(
                    icon = Icons.Rounded.CloudOff,
                    title = "Open Food Facts",
                    body = "Saat Anda mencari produk atau memperbarui metadata, aplikasi " +
                        "mengirim kata kunci/barcode ke Open Food Facts. Harga tidak diminta " +
                        "dari layanan ini karena Open Food Facts bukan katalog harga ritel. " +
                        "Tidak ada data keranjang atau laporan yang dikirim.",
                )
            }
            item {
                PrivacyRow(
                    icon = Icons.Rounded.OpenInNew,
                    title = "Situs resmi retailer",
                    body = "Tombol katalog, akun, dan login membuka situs Alfamidi/Klik " +
                        "Indomaret di browser. Aktivitas di situs tersebut tunduk pada " +
                        "kebijakan privasi platform masing-masing. Aplikasi tidak membaca sesi, " +
                        "cookie, atau kredensial browser.",
                )
            }
            item { SectionHeader(title = "Kredensial dan login") }
            item {
                Text(
                    text = "Aplikasi tidak memiliki formulir login retailer, tidak minta kata " +
                        "sandi/OTP, dan tidak menyimpan token login. Menu Akun hanya membuka " +
                        "halaman resmi di browser dan menyimpan nama panggilan lokal di " +
                        "DataStore jika Anda mengisinya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { SectionHeader(title = "Izin perangkat") }
            item {
                Text(
                    text = "• Kamera: untuk scan dan OCR, hanya saat layar kamera dibuka.\n" +
                        "• Internet dan status jaringan: untuk pencarian Open Food Facts dan " +
                        "mode offline.\n" +
                        "• Getaran: umpan balik scan bila diaktifkan.\n" +
                        "Aplikasi tidak meminta lokasi GPS. Cabang disimpan sebagai data " +
                        "teks/koordinat yang Anda masukkan sendiri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { SectionHeader(title = "Menghapus data") }
            item {
                PrivacyRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Kendali penuh di perangkat",
                    body = "Pengaturan menyediakan hapus riwayat scan dan hapus semua data " +
                        "lokal, termasuk foto bukti. Backup Android dinonaktifkan agar data " +
                        "tidak tersalin otomatis ke cloud. Menghapus data tidak dapat dibatalkan.",
                )
            }
            item {
                Text(
                    text = "Terakhir diperbarui: versi 1.0.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PrivacyRow(
    icon: ImageVector,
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
