package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.AppliedPrice

data class CartLineInput(
    val barcode: String,
    val name: String,
    val quantity: Int,
    val normalPrice: Long?,
    val promoPrice: Long? = null,
    val memberPrice: Long? = null,
    val promoMinQty: Int = 1,
    val manualUnitPrice: Long? = null,
    val memberPricing: Boolean = false,
)

data class CartLineTotal(
    val barcode: String,
    val name: String,
    val quantity: Int,
    val normalUnitPrice: Long?,
    val effectiveUnitPrice: Long?,
    val subtotal: Long?,
    val savings: Long,
    val appliedPrice: AppliedPrice,
    val promoMinQty: Int,
    val promoEligible: Boolean,
    val unknownPrice: Boolean,
)

data class CartTotals(
    val lines: List<CartLineTotal> = emptyList(),
    val itemTypeCount: Int = 0,
    val unitCount: Int = 0,
    val normalTotal: Long = 0L,
    val effectiveTotal: Long = 0L,
    val totalSavings: Long = 0L,
    val promoDiscount: Long = 0L,
    val memberDiscount: Long = 0L,
    val manualSavings: Long = 0L,
    val unknownLineCount: Int = 0,
) {
    val complete: Boolean get() = unknownLineCount == 0
}

object CartCalculator {
    fun calculate(inputs: List<CartLineInput>): CartTotals {
        val validLines = inputs.filter { it.quantity > 0 }
        var itemCount = 0
        var unitCount = 0
        var normalTotal = 0L
        var effectiveTotal = 0L
        var promoDiscount = 0L
        var memberDiscount = 0L
        var manualSavings = 0L
        var unknownLines = 0

        val lines = validLines.map { input ->
            itemCount += 1
            unitCount += input.quantity
            val quantity = input.quantity.toLong()
            val manual = input.manualUnitPrice?.takeIf { it > 0L }
            val normal = input.normalPrice?.takeIf { it > 0L }

            if (manual == null && normal == null) {
                unknownLines += 1
                return@map CartLineTotal(
                    barcode = input.barcode,
                    name = input.name,
                    quantity = input.quantity,
                    normalUnitPrice = null,
                    effectiveUnitPrice = null,
                    subtotal = null,
                    savings = 0L,
                    appliedPrice = AppliedPrice.UNKNOWN,
                    promoMinQty = input.promoMinQty.coerceAtLeast(1),
                    promoEligible = false,
                    unknownPrice = true,
                )
            }

            val baseline = normal ?: manual ?: 0L
            val promoMinQty = input.promoMinQty.coerceAtLeast(1)
            val promoEligible = normal != null &&
                input.promoPrice != null &&
                input.promoPrice in 1L until normal &&
                input.quantity >= promoMinQty
            val memberEligible = normal != null &&
                input.memberPricing &&
                input.memberPrice != null &&
                input.memberPrice in 1L until normal

            var applied = AppliedPrice.NORMAL
            var effective = manual ?: normal ?: 0L
            if (manual != null) {
                applied = AppliedPrice.MANUAL
            } else if (promoEligible && memberEligible) {
                if (input.promoPrice!! <= input.memberPrice!!) {
                    effective = input.promoPrice
                    applied = AppliedPrice.PROMO
                } else {
                    effective = input.memberPrice!!
                    applied = AppliedPrice.MEMBER
                }
            } else if (promoEligible) {
                effective = input.promoPrice!!
                applied = AppliedPrice.PROMO
            } else if (memberEligible) {
                effective = input.memberPrice!!
                applied = AppliedPrice.MEMBER
            }

            val lineSavings = ((baseline - effective).coerceAtLeast(0L)) * quantity
            when (applied) {
                AppliedPrice.PROMO -> promoDiscount += lineSavings
                AppliedPrice.MEMBER -> memberDiscount += lineSavings
                AppliedPrice.MANUAL -> manualSavings += lineSavings
                else -> Unit
            }
            normalTotal += baseline * quantity
            effectiveTotal += effective * quantity

            CartLineTotal(
                barcode = input.barcode,
                name = input.name,
                quantity = input.quantity,
                normalUnitPrice = if (normal != null) baseline else null,
                effectiveUnitPrice = effective,
                subtotal = effective * quantity,
                savings = lineSavings,
                appliedPrice = applied,
                promoMinQty = promoMinQty,
                promoEligible = promoEligible,
                unknownPrice = false,
            )
        }

        return CartTotals(
            lines = lines,
            itemTypeCount = itemCount,
            unitCount = unitCount,
            normalTotal = normalTotal,
            effectiveTotal = effectiveTotal,
            totalSavings = (normalTotal - effectiveTotal).coerceAtLeast(0L),
            promoDiscount = promoDiscount,
            memberDiscount = memberDiscount,
            manualSavings = manualSavings,
            unknownLineCount = unknownLines,
        )
    }
}
