package app.cekhargaretail.ui

import app.cekhargaretail.domain.model.PriceFreshness
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.VerificationStatus
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateTimeFormat = SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID"))
private val dateFormat = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))

fun formatDateTime(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "Belum ada data"
    return dateTimeFormat.format(Date(epochMs))
}

fun formatDate(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "Belum ada data"
    return dateFormat.format(Date(epochMs))
}

fun timeAgo(epochMs: Long?, now: Long = System.currentTimeMillis()): String {
    if (epochMs == null || epochMs <= 0L) return "belum ada"
    val diff = (now - epochMs).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes menit lalu"
        minutes < 24 * 60 -> "${minutes / 60} jam lalu"
        minutes < 30 * 24 * 60 -> "${minutes / (24 * 60)} hari lalu"
        else -> formatDate(epochMs)
    }
}

fun freshnessLabel(freshness: PriceFreshness): String = when (freshness) {
    PriceFreshness.TERBARU -> "Terbaru"
    PriceFreshness.PERLU_DIPERIKSA -> "Perlu diperiksa"
    PriceFreshness.KEDALUWARSA -> "Kedaluwarsa"
    PriceFreshness.BELUM_TERSEDIA -> "Belum tersedia"
}

fun freshnessExplanation(
    freshness: PriceFreshness,
    freshnessHours: Int,
    warningDays: Int,
): String = when (freshness) {
    PriceFreshness.TERBARU -> "Diperbarui dalam $freshnessHours jam terakhir"
    PriceFreshness.PERLU_DIPERIKSA -> "Lebih dari $freshnessHours jam, dalam $warningDays hari"
    PriceFreshness.KEDALUWARSA -> "Lebih dari $warningDays hari, jangan dianggap harga terkini"
    PriceFreshness.BELUM_TERSEDIA -> "Belum ada data harga untuk toko ini"
}

fun priceSourceLabel(source: PriceSource): String = when (source) {
    PriceSource.OFFICIAL -> "Sumber resmi"
    PriceSource.PUBLIC_CATALOG -> "Katalog publik"
    PriceSource.USER_REPORT -> "Laporan pengguna"
    PriceSource.MANUAL -> "Input manual"
}

fun verificationLabel(status: VerificationStatus): String = when (status) {
    VerificationStatus.UNVERIFIED -> "Belum diverifikasi"
    VerificationStatus.USER_CONFIRMED -> "Dikonfirmasi pengirim"
    VerificationStatus.COMMUNITY_CONFIRMED -> "Dikonfirmasi komunitas"
    VerificationStatus.OFFICIAL_VERIFIED -> "Terverifikasi resmi"
}

fun productImageModel(imageUrl: String?, localPath: String?): Any? =
    localPath?.takeIf { it.isNotBlank() }?.let(::File)
        ?: imageUrl?.takeIf { it.isNotBlank() }

fun signedDifferenceText(difference: Long): String = when {
    difference > 0L -> "Kasir lebih mahal"
    difference < 0L -> "Kasir lebih murah"
    else -> "Tidak ada selisih"
}
