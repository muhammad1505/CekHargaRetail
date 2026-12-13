package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.Retailers
import java.net.URLEncoder

/**
 * Public pages owned by the retailers. The app opens these pages in the
 * browser instead of scraping them or asking for retailer credentials.
 */
data class OfficialSource(
    val retailerId: String,
    val label: String,
    val catalogUrl: String,
    val accountUrl: String,
    val accountLabel: String,
)

object OfficialSources {
    private val alfamidi = OfficialSource(
        retailerId = Retailers.ALFAMIDI,
        label = "Katalog promo Alfamidi",
        catalogUrl = "https://alfamidi.alfamidiku.com/program-promo/detail",
        accountUrl = "https://alfamidi.alfamidiku.com/kartu-member",
        accountLabel = "Kartu Member Alfamidi",
    )

    private val indomaret = OfficialSource(
        retailerId = Retailers.INDOMARET,
        label = "Katalog Klik Indomaret",
        catalogUrl = "https://www.klikindomaret.com/",
        accountUrl = "https://www.klikindomaret.com/login",
        accountLabel = "Masuk Klik Indomaret",
    )

    val all: List<OfficialSource> = listOf(alfamidi, indomaret)

    fun forRetailer(retailerId: String): OfficialSource =
        all.firstOrNull { it.retailerId == retailerId } ?: alfamidi

    /**
     * Klik Indomaret exposes a public search page. Alfamidi's catalog is
     * organised per city/promo, so the app opens the catalog and lets the user
     * search there without guessing an internal endpoint.
     */
    fun priceLookupUrl(
        retailerId: String,
        productName: String?,
        barcode: String?,
    ): String {
        val source = forRetailer(retailerId)
        if (retailerId != Retailers.INDOMARET) return source.catalogUrl
        val query = productName?.trim()?.takeIf { it.isNotEmpty() }
            ?: barcode?.trim().orEmpty()
        if (query.isEmpty()) return source.catalogUrl
        return "https://www.klikindomaret.com/search?keyword=" +
            URLEncoder.encode(query, Charsets.UTF_8.name())
    }

    fun accountUrl(retailerId: String): String = forRetailer(retailerId).accountUrl
}
