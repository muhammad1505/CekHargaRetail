package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.Retailers

data class StoreComparison(
    val canConclude: Boolean,
    val cheaperRetailerId: String?,
    val difference: Long,
    val alfamidiTotal: Long,
    val indomaretTotal: Long,
    val alfamidiComplete: Boolean,
    val indomaretComplete: Boolean,
)

object CompareCalculator {
    fun compare(alfamidi: CartTotals, indomaret: CartTotals): StoreComparison {
        val complete = alfamidi.complete &&
            indomaret.complete &&
            alfamidi.itemTypeCount == indomaret.itemTypeCount
        val difference = (alfamidi.effectiveTotal - indomaret.effectiveTotal)
        return StoreComparison(
            canConclude = complete,
            cheaperRetailerId = if (!complete || difference == 0L) {
                null
            } else if (difference < 0L) {
                Retailers.ALFAMIDI
            } else {
                Retailers.INDOMARET
            },
            difference = kotlin.math.abs(difference),
            alfamidiTotal = alfamidi.effectiveTotal,
            indomaretTotal = indomaret.effectiveTotal,
            alfamidiComplete = alfamidi.complete,
            indomaretComplete = indomaret.complete,
        )
    }
}
