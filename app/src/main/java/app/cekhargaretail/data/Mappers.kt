package app.cekhargaretail.data

import app.cekhargaretail.data.local.PriceObservationEntity
import app.cekhargaretail.data.local.ProductEntity
import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.Product

fun ProductEntity.toDomain(): Product = Product(
    barcode = barcode,
    name = name,
    brand = brand,
    category = category,
    variant = variant,
    size = size,
    imageUrl = imageUrl,
    localImagePath = localImagePath,
    verificationStatus = verificationStatus,
    source = source,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun PriceObservationEntity.toCandidate(): PriceCandidate = PriceCandidate(
    id = id,
    barcode = barcode,
    retailerId = retailerId,
    branchId = branchId,
    normalPrice = normalPrice,
    promoPrice = promoPrice,
    memberPrice = memberPrice,
    promoMinQty = promoMinQty,
    promoNote = promoNote,
    source = source,
    verification = verificationStatus,
    observedAt = observedAt,
    validUntil = validUntil,
    note = note,
    linkedReportId = linkedReportId,
)
