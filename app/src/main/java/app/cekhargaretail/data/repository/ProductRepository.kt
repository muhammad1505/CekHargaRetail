package app.cekhargaretail.data.repository

import android.net.Uri
import app.cekhargaretail.data.PhotoStore
import app.cekhargaretail.data.local.ProductDao
import app.cekhargaretail.data.local.ProductEntity
import app.cekhargaretail.data.remote.OffProduct
import app.cekhargaretail.data.remote.OpenFoodFactsApi
import app.cekhargaretail.data.toDomain
import app.cekhargaretail.domain.BarcodeValidation
import app.cekhargaretail.domain.BarcodeValidator
import app.cekhargaretail.domain.model.Product
import app.cekhargaretail.domain.model.ProductLookup
import app.cekhargaretail.domain.model.ProductSource
import app.cekhargaretail.domain.model.VerificationStatus
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class ProductRepository(
    private val productDao: ProductDao,
    private val api: OpenFoodFactsApi,
    private val photoStore: PhotoStore,
) {
    fun observeProduct(barcode: String): Flow<Product?> =
        productDao.observeByBarcode(barcode).map { it?.toDomain() }

    fun observeCount(): Flow<Int> = productDao.observeCount()

    fun observeRecentProducts(limit: Int = 6): Flow<List<Product>> =
        productDao.observeRecent(limit).map { list -> list.map(ProductEntity::toDomain) }

    fun searchLocal(query: String): Flow<List<Product>> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return flowOf(emptyList())
        return productDao.search(normalized).map { list -> list.map(ProductEntity::toDomain) }
    }

    suspend fun getProduct(barcode: String): Product? = withContext(Dispatchers.IO) {
        productDao.getByBarcode(BarcodeValidator.normalize(barcode))?.toDomain()
    }

    /**
     * Checks the local archive first, then Open Food Facts for metadata. The
     * result never implies that OFF contains a selling price.
     */
    suspend fun lookup(rawBarcode: String): ProductLookup = withContext(Dispatchers.IO) {
        val barcode = BarcodeValidator.normalize(rawBarcode)
        if (barcode.isEmpty()) return@withContext ProductLookup.NotFound(barcode)
        productDao.getByBarcode(barcode)?.let {
            return@withContext ProductLookup.Found(it.toDomain())
        }
        if (!isRemoteCompatible(barcode)) {
            return@withContext ProductLookup.NotFound(barcode)
        }
        try {
            val response = api.getProduct(barcode)
            val dto = response.product
            if (response.status != 1 || dto == null) {
                return@withContext ProductLookup.NotFound(barcode)
            }
            val entity = dto.toEntity(
                barcode = barcode,
                now = System.currentTimeMillis(),
                existing = null,
            )
            if (entity == null) {
                return@withContext ProductLookup.NotFound(barcode)
            }
            productDao.insertIfAbsent(entity)
            val saved = productDao.getByBarcode(barcode) ?: entity
            ProductLookup.Found(saved.toDomain())
        } catch (exception: HttpException) {
            if (exception.code() == 404) {
                ProductLookup.NotFound(barcode)
            } else {
                ProductLookup.Error(barcode, friendlyMessage(exception))
            }
        } catch (exception: Exception) {
            ProductLookup.Error(barcode, friendlyMessage(exception))
        }
    }

    suspend fun searchRemote(query: String): Result<List<Product>> = withContext(Dispatchers.IO) {
        val normalized = query.trim()
        if (normalized.length < 2) {
            return@withContext Result.failure(
                IllegalArgumentException("Kata pencarian minimal 2 huruf"),
            )
        }
        runCatching {
            val response = api.searchProducts(normalized)
            val now = System.currentTimeMillis()
            val entities = response.products.mapNotNull { dto ->
                val code = dto.code ?: return@mapNotNull null
                if (!isRemoteCompatible(code)) return@mapNotNull null
                dto.toEntity(code, now, null)
            }.distinctBy { it.barcode }.take(20)
            entities.forEach { productDao.insertIfAbsent(it) }
            if (entities.isEmpty()) {
                emptyList()
            } else {
                val canonical = productDao.getByBarcodes(entities.map { it.barcode })
                val byBarcode = canonical.associateBy { it.barcode }
                entities.mapNotNull { byBarcode[it.barcode] }.map(ProductEntity::toDomain)
            }
        }.recoverCatching { exception ->
            throw IOException(friendlyMessage(exception))
        }
    }

    suspend fun addManualProduct(
        barcode: String,
        name: String,
        brand: String?,
        category: String?,
        variant: String?,
        size: String?,
        imageUri: Uri?,
    ): Result<Product> = withContext(Dispatchers.IO) {
        runCatching {
            val validation = BarcodeValidator.validate(barcode)
            if (validation is BarcodeValidation.Invalid) {
                throw IllegalArgumentException(validation.message)
            }
            val normalizedBarcode = (validation as BarcodeValidation.Valid).barcode
            val cleanName = name.trim()
            require(cleanName.isNotEmpty()) { "Nama produk wajib diisi" }
            val existing = productDao.getByBarcode(normalizedBarcode)
            val localImagePath = imageUri
                ?.let { photoStore.copyToPhotos(it, "product_$normalizedBarcode") }
                ?: existing?.localImagePath
            val now = System.currentTimeMillis()
            val entity = ProductEntity(
                barcode = normalizedBarcode,
                name = cleanName,
                brand = brand?.trim()?.takeIf { it.isNotEmpty() },
                category = category?.trim()?.takeIf { it.isNotEmpty() },
                variant = variant?.trim()?.takeIf { it.isNotEmpty() },
                size = size?.trim()?.takeIf { it.isNotEmpty() },
                imageUrl = existing?.imageUrl,
                localImagePath = localImagePath,
                verificationStatus = VerificationStatus.UNVERIFIED,
                source = ProductSource.USER,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
            productDao.upsert(entity)
            entity.toDomain()
        }
    }

    suspend fun refreshStaleProducts(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cutoff = System.currentTimeMillis() - STALE_AFTER_MS
            val stale = productDao.staleOpenFoodFacts(cutoff, 20)
            if (stale.isEmpty()) return@runCatching 0
            var updated = 0
            var failures = 0
            stale.forEach { existing ->
                try {
                    val response = api.getProduct(existing.barcode)
                    val dto = response.product
                    if (response.status == 1 && dto != null) {
                        val remote = dto.toEntity(
                            barcode = existing.barcode,
                            now = System.currentTimeMillis(),
                            existing = existing,
                        )
                        if (remote != null) {
                            productDao.upsert(remote)
                            updated += 1
                        }
                    }
                } catch (_: Exception) {
                    failures += 1
                }
            }
            if (updated == 0 && failures > 0) {
                throw IOException("Tidak dapat memperbarui metadata. Periksa koneksi internet.")
            }
            updated
        }
    }

    private fun OffProduct.toEntity(
        barcode: String,
        now: Long,
        existing: ProductEntity?,
    ): ProductEntity? {
        val cleanName = productNameId?.trim()?.takeIf { it.isNotEmpty() }
            ?: productName?.trim()?.takeIf { it.isNotEmpty() }
            ?: genericName?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        val cleanBrand = brands?.trim()?.takeIf { it.isNotEmpty() }
        val cleanCategory = categories
            ?.split(',')
            ?.firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        return ProductEntity(
            barcode = barcode,
            name = cleanName,
            brand = cleanBrand ?: existing?.brand,
            category = cleanCategory ?: existing?.category,
            variant = existing?.variant,
            size = quantity?.trim()?.takeIf { it.isNotEmpty() } ?: existing?.size,
            imageUrl = (imageFrontUrl ?: imageUrl)?.takeIf { it.isNotBlank() }
                ?: existing?.imageUrl,
            localImagePath = existing?.localImagePath,
            verificationStatus = VerificationStatus.COMMUNITY_CONFIRMED,
            source = ProductSource.OPEN_FOOD_FACTS,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
    }

    private fun isRemoteCompatible(barcode: String): Boolean =
        barcode.length in 8..14 && barcode.all(Char::isDigit)

    private fun friendlyMessage(exception: Throwable): String = when (exception) {
        is UnknownHostException,
        is ConnectException,
        is SocketTimeoutException,
        is IOException,
        -> "Tidak dapat terhubung ke Open Food Facts. Periksa koneksi internet."
        is HttpException -> "Open Food Facts menolak permintaan (${exception.code()})."
        else -> exception.message?.takeIf { it.isNotBlank() }
            ?: "Gagal mengambil data produk dari Open Food Facts."
    }

    private companion object {
        const val STALE_AFTER_MS = 30L * 24L * 60L * 60L * 1000L
    }
}
