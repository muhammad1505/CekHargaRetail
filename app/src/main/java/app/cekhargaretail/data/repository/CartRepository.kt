@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package app.cekhargaretail.data.repository

import androidx.room.withTransaction
import app.cekhargaretail.data.local.AppDatabase
import app.cekhargaretail.data.local.CartDao
import app.cekhargaretail.data.local.CartEntity
import app.cekhargaretail.data.local.CartItemEntity
import app.cekhargaretail.data.local.PriceDao
import app.cekhargaretail.data.toCandidate
import app.cekhargaretail.domain.CartCalculator
import app.cekhargaretail.domain.CartLineInput
import app.cekhargaretail.domain.CartLineTotal
import app.cekhargaretail.domain.CartTotals
import app.cekhargaretail.domain.OfflinePricePolicy
import app.cekhargaretail.domain.PriceFreshnessCalculator
import app.cekhargaretail.domain.PriceResolver
import app.cekhargaretail.domain.QuantityPolicy
import app.cekhargaretail.domain.model.AppSettings
import app.cekhargaretail.domain.model.CartStatus
import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.PriceFreshness
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.Product
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.VerificationStatus
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class CartContents(
    val cart: CartEntity,
    val items: List<CartItemEntity>,
)

data class ResolvedCartLine(
    val item: CartItemEntity,
    val total: CartLineTotal,
    val price: PriceCandidate?,
    val usedSnapshot: Boolean,
    val freshness: PriceFreshness,
)

data class ResolvedCart(
    val cart: CartEntity,
    val lines: List<ResolvedCartLine>,
    val totals: CartTotals,
    val branchId: String?,
    val memberPricing: Boolean,
    val now: Long,
)

data class AddToCartResult(
    val item: CartItemEntity,
    val incremented: Boolean,
)

data class CartComparison(
    val cart: CartEntity,
    val views: List<ResolvedCart>,
)

class CartRepository(
    private val db: AppDatabase,
    private val cartDao: CartDao,
    private val priceDao: PriceDao,
    private val settingsRepository: SettingsRepository,
) {
    private val ensureMutex = Mutex()

    fun observeActiveContents(): Flow<CartContents?> =
        cartDao.observeActive().flatMapLatest { cart ->
            if (cart == null) {
                flowOf(null)
            } else {
                cartDao.observeItems(cart.id).map { CartContents(cart, it) }
            }
        }

    fun observeCartContents(cartId: String): Flow<CartContents?> =
        combine(
            cartDao.observeCart(cartId),
            cartDao.observeItems(cartId),
        ) { cart, items ->
            cart?.let { CartContents(it, items) }
        }

    fun observeSavedCarts(): Flow<List<CartEntity>> = cartDao.observeSaved()

    fun observeResolvedActiveCart(): Flow<ResolvedCart?> =
        cartDao.observeActive().flatMapLatest { cart ->
            if (cart == null) {
                flowOf(null)
            } else {
                cartDao.observeItems(cart.id)
                    .combine(settingsRepository.settings) { items, settings -> items to settings }
                    .flatMapLatest { (items, settings) ->
                        val barcodes = items.map { it.barcode }.distinct()
                        val observations = if (barcodes.isEmpty()) {
                            flowOf(emptyList())
                        } else {
                            priceDao.observeForBarcodes(barcodes)
                                .map { list -> list.map { it.toCandidate() } }
                        }
                        observations.map { prices ->
                            resolveCart(cart, items, prices, settings)
                        }
                    }
            }
        }

    fun observeComparison(): Flow<CartComparison?> =
        cartDao.observeActive().flatMapLatest { cart ->
            if (cart == null) {
                flowOf(null)
            } else {
                cartDao.observeItems(cart.id)
                    .combine(settingsRepository.settings) { items, settings -> items to settings }
                    .flatMapLatest { (items, settings) ->
                        val barcodes = items.map { it.barcode }.distinct()
                        val observations = if (barcodes.isEmpty()) {
                            flowOf(emptyList())
                        } else {
                            priceDao.observeForBarcodes(barcodes)
                                .map { list -> list.map { it.toCandidate() } }
                        }
                        observations.map { prices ->
                            CartComparison(
                                cart = cart,
                                views = Retailers.all.map { retailer ->
                                    resolveCart(
                                        cart = cart,
                                        items = items,
                                        observations = prices,
                                        settings = settings,
                                        retailerId = retailer.id,
                                    )
                                },
                            )
                        }
                    }
            }
        }

    suspend fun ensureActiveCart(): CartEntity = withContext(Dispatchers.IO) {
        ensureActiveCartInternal()
    }

    private suspend fun ensureActiveCartInternal(): CartEntity = ensureMutex.withLock {
        cartDao.getActive() ?: run {
            val now = System.currentTimeMillis()
            val settings = settingsRepository.current()
            val cart = CartEntity(
                id = UUID.randomUUID().toString(),
                createdAt = now,
                retailerId = settings.preferredRetailerId,
                status = CartStatus.ACTIVE,
                title = null,
                updatedAt = now,
            )
            cartDao.insertCart(cart)
            cart
        }
    }

    suspend fun addProduct(
        product: Product,
        retailerId: String,
        price: PriceCandidate?,
    ): AddToCartResult = withContext(Dispatchers.IO) {
        require(Retailers.isValid(retailerId)) { "Toko tidak valid" }
        val cart = ensureActiveCart()
        val now = System.currentTimeMillis()
        if (cart.retailerId != retailerId) {
            cartDao.updateCart(cart.copy(retailerId = retailerId, updatedAt = now))
        }
        val existing = cartDao.getItem(cart.id, product.barcode)
        if (existing != null) {
            val updated = existing.copy(
                quantity = QuantityPolicy.increment(existing.quantity),
                unitPrice = price?.normalPrice ?: existing.unitPrice,
                promoPrice = price?.promoPrice ?: existing.promoPrice,
                memberPrice = price?.memberPrice ?: existing.memberPrice,
                promoMinQty = price?.promoMinQty ?: existing.promoMinQty,
                promoNote = price?.promoNote ?: existing.promoNote,
                priceRetailerId = retailerId,
                priceSource = price?.source ?: existing.priceSource,
                priceVerification = price?.verification ?: existing.priceVerification,
                priceObservedAt = price?.observedAt ?: existing.priceObservedAt,
                validUntil = price?.validUntil ?: existing.validUntil,
                updatedAt = now,
            )
            cartDao.updateItem(updated)
            AddToCartResult(updated, incremented = true)
        } else {
            val item = CartItemEntity(
                id = UUID.randomUUID().toString(),
                cartId = cart.id,
                barcode = product.barcode,
                productName = product.name,
                imageUrl = product.imageUrl,
                localImagePath = product.localImagePath,
                size = product.size,
                quantity = 1,
                unitPrice = price?.normalPrice,
                promoPrice = price?.promoPrice,
                memberPrice = price?.memberPrice,
                promoMinQty = price?.promoMinQty ?: 1,
                promoNote = price?.promoNote,
                priceRetailerId = retailerId,
                priceSource = price?.source,
                priceVerification = price?.verification,
                priceObservedAt = price?.observedAt,
                validUntil = price?.validUntil,
                manualUnitPrice = null,
                manualPriceRetailerId = null,
                addedAt = now,
                updatedAt = now,
            )
            cartDao.insertItem(item)
            AddToCartResult(item, incremented = false)
        }
    }

    suspend fun incrementItem(itemId: String) = withContext(Dispatchers.IO) {
        val item = cartDao.getItemById(itemId) ?: return@withContext
        setItemQuantityInternal(item, QuantityPolicy.increment(item.quantity))
    }

    suspend fun decrementItem(itemId: String) = withContext(Dispatchers.IO) {
        val item = cartDao.getItemById(itemId) ?: return@withContext
        setItemQuantityInternal(item, QuantityPolicy.decrement(item.quantity))
    }

    suspend fun setQuantity(itemId: String, quantity: Int) = withContext(Dispatchers.IO) {
        val item = cartDao.getItemById(itemId) ?: return@withContext
        setItemQuantityInternal(item, QuantityPolicy.sanitize(quantity))
    }

    suspend fun setManualPrice(itemId: String, price: Long?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val item = cartDao.getItemById(itemId)
                    ?: throw IllegalArgumentException("Barang tidak ditemukan")
                if (price != null && price <= 0L) {
                    throw IllegalArgumentException("Harga manual harus lebih dari nol")
                }
                val cart = cartDao.getCart(item.cartId)
                cartDao.updateItem(
                    item.copy(
                        manualUnitPrice = price,
                        manualPriceRetailerId = if (price == null) null else cart?.retailerId,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                touchCart(item.cartId)
            }
        }

    suspend fun removeItem(itemId: String) = withContext(Dispatchers.IO) {
        val item = cartDao.getItemById(itemId) ?: return@withContext
        cartDao.deleteItem(item.id)
        touchCart(item.cartId)
    }

    suspend fun setActiveRetailer(retailerId: String) = withContext(Dispatchers.IO) {
        require(Retailers.isValid(retailerId)) { "Toko tidak valid" }
        val cart = ensureActiveCart()
        cartDao.updateCart(
            cart.copy(retailerId = retailerId, updatedAt = System.currentTimeMillis()),
        )
    }

    suspend fun clearActiveCart() = withContext(Dispatchers.IO) {
        val cart = ensureActiveCart()
        cartDao.deleteItems(cart.id)
        cartDao.updateCart(cart.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveActiveCart(title: String): Result<CartEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim().ifEmpty { "Daftar belanja" }
            db.withTransaction {
                val cart = ensureActiveCartInternal()
                if (cartDao.countItems(cart.id) == 0) {
                    throw IllegalStateException("Keranjang masih kosong")
                }
                val now = System.currentTimeMillis()
                val saved = cart.copy(
                    status = CartStatus.SAVED,
                    title = cleanTitle,
                    updatedAt = now,
                )
                cartDao.updateCart(saved)
                cartDao.insertCart(
                    CartEntity(
                        id = UUID.randomUUID().toString(),
                        createdAt = now,
                        retailerId = cart.retailerId,
                        status = CartStatus.ACTIVE,
                        title = null,
                        updatedAt = now,
                    ),
                )
                saved
            }
        }
    }

    suspend fun restoreCart(savedCartId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            db.withTransaction {
                val source = cartDao.getCart(savedCartId)
                    ?: throw IllegalArgumentException("Daftar belanja tidak ditemukan")
                if (source.status != CartStatus.SAVED) {
                    throw IllegalArgumentException("Daftar belanja tidak dapat dimuat")
                }
                val items = cartDao.getItems(savedCartId)
                if (items.isEmpty()) throw IllegalStateException("Daftar belanja kosong")
                val active = ensureActiveCartInternal()
                val now = System.currentTimeMillis()
                cartDao.deleteItems(active.id)
                cartDao.insertItems(
                    items.mapIndexed { index, item ->
                        item.copy(
                            id = UUID.randomUUID().toString(),
                            cartId = active.id,
                            addedAt = now + index,
                            updatedAt = now,
                        )
                    },
                )
                cartDao.updateCart(
                    active.copy(
                        retailerId = source.retailerId,
                        title = null,
                        updatedAt = now,
                    ),
                )
            }
        }
    }

    suspend fun deleteSavedCart(cartId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            db.withTransaction {
                val cart = cartDao.getCart(cartId)
                    ?: return@withTransaction
                if (cart.status != CartStatus.SAVED) {
                    throw IllegalArgumentException("Hanya daftar tersimpan yang dapat dihapus")
                }
                cartDao.deleteItems(cart.id)
                cartDao.deleteCart(cart.id)
            }
        }
    }

    fun calculateSnapshotTotals(
        items: List<CartItemEntity>,
        memberPricing: Boolean,
    ): CartTotals = CartCalculator.calculate(
        items.map { item ->
            CartLineInput(
                barcode = item.barcode,
                name = item.productName,
                quantity = item.quantity,
                normalPrice = item.unitPrice,
                promoPrice = item.promoPrice,
                memberPrice = item.memberPrice,
                promoMinQty = item.promoMinQty,
                manualUnitPrice = item.manualUnitPrice,
                memberPricing = memberPricing,
            )
        },
    )

    private suspend fun setItemQuantityInternal(item: CartItemEntity, quantity: Int) {
        cartDao.updateItem(
            item.copy(
                quantity = quantity,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        touchCart(item.cartId)
    }

    private suspend fun touchCart(cartId: String) {
        cartDao.getCart(cartId)?.let {
            cartDao.updateCart(it.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    private fun resolveCart(
        cart: CartEntity,
        items: List<CartItemEntity>,
        observations: List<PriceCandidate>,
        settings: AppSettings,
        retailerId: String = cart.retailerId,
    ): ResolvedCart {
        val now = System.currentTimeMillis()
        val branchId = settings.branchIdFor(retailerId)
        val memberPricing = settings.isMember(retailerId)
        val byBarcode = observations.groupBy { it.barcode }
        val prepared = items.map { item ->
            val live = PriceResolver.select(
                byBarcode[item.barcode].orEmpty(),
                retailerId,
                branchId,
                now,
            )
            val cached = snapshotCandidate(item, retailerId)
            val chosen = OfflinePricePolicy.choose(live, cached)
            val usedSnapshot = live == null && cached != null
            val stillValid = chosen?.validUntil == null || (chosen?.validUntil ?: 0L) > now
            val manualApplies = item.manualUnitPrice != null &&
                (item.manualPriceRetailerId == null || item.manualPriceRetailerId == retailerId)
            PreparedLine(
                item = item,
                chosen = chosen,
                usedSnapshot = usedSnapshot,
                freshness = PriceFreshnessCalculator.evaluate(
                    observedAt = chosen?.observedAt,
                    now = now,
                    freshnessHours = settings.freshnessHours,
                    warningDays = settings.warningDays,
                ),
                input = CartLineInput(
                    barcode = item.barcode,
                    name = item.productName,
                    quantity = item.quantity,
                    normalPrice = chosen?.normalPrice,
                    promoPrice = if (stillValid) chosen?.promoPrice else null,
                    memberPrice = if (stillValid) chosen?.memberPrice else null,
                    promoMinQty = chosen?.promoMinQty ?: item.promoMinQty,
                    manualUnitPrice = if (manualApplies) item.manualUnitPrice else null,
                    memberPricing = memberPricing,
                ),
            )
        }
        val totals = CartCalculator.calculate(prepared.map { it.input })
        val resultByBarcode = totals.lines.associateBy { it.barcode }
        val lines = prepared.mapNotNull { preparedLine ->
            val lineTotal = resultByBarcode[preparedLine.item.barcode]
                ?: return@mapNotNull null
            ResolvedCartLine(
                item = preparedLine.item,
                total = lineTotal,
                price = preparedLine.chosen,
                usedSnapshot = preparedLine.usedSnapshot,
                freshness = preparedLine.freshness,
            )
        }
        return ResolvedCart(
            cart = cart,
            lines = lines,
            totals = totals,
            branchId = branchId,
            memberPricing = memberPricing,
            now = now,
        )
    }

    private fun snapshotCandidate(
        item: CartItemEntity,
        retailerId: String,
    ): PriceCandidate? {
        if (item.priceRetailerId != retailerId) return null
        if (item.unitPrice == null && item.promoPrice == null && item.memberPrice == null) {
            return null
        }
        return PriceCandidate(
            id = "snapshot_${item.id}",
            barcode = item.barcode,
            retailerId = retailerId,
            branchId = null,
            normalPrice = item.unitPrice,
            promoPrice = item.promoPrice,
            memberPrice = item.memberPrice,
            promoMinQty = item.promoMinQty,
            promoNote = item.promoNote,
            source = item.priceSource ?: PriceSource.MANUAL,
            verification = item.priceVerification ?: VerificationStatus.UNVERIFIED,
            observedAt = item.priceObservedAt ?: 0L,
            validUntil = item.validUntil,
            note = "Harga tersimpan di keranjang",
            linkedReportId = null,
        )
    }

    private data class PreparedLine(
        val item: CartItemEntity,
        val chosen: PriceCandidate?,
        val usedSnapshot: Boolean,
        val freshness: PriceFreshness,
        val input: CartLineInput,
    )
}
