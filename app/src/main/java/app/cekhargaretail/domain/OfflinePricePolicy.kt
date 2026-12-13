package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.PriceCandidate

/**
 * Live observations always win. A cached snapshot is only used when there is
 * no usable observation, for example while the device is offline.
 */
object OfflinePricePolicy {
    fun choose(live: PriceCandidate?, cached: PriceCandidate?): PriceCandidate? =
        live ?: cached
}
