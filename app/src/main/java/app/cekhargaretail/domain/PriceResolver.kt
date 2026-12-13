package app.cekhargaretail.domain

import app.cekhargaretail.domain.model.PriceCandidate
import app.cekhargaretail.domain.model.PriceSource
import app.cekhargaretail.domain.model.VerificationStatus

/**
 * Picks the most trustworthy price for a product at a retailer. Official data
 * always wins over user reports; user reports never silently overwrite it.
 * Data tied to the selected branch is preferred only within the same source.
 */
object PriceResolver {
    fun select(
        candidates: List<PriceCandidate>,
        retailerId: String,
        branchId: String?,
        now: Long,
    ): PriceCandidate? = candidates.asSequence()
        .filter { it.retailerId == retailerId && it.hasAnyPrice }
        .filter { candidate ->
            branchId == null || candidate.branchId == null || candidate.branchId == branchId
        }
        .filter { candidate ->
            candidate.validUntil == null || candidate.validUntil > now
        }
        .sortedWith(
            compareByDescending<PriceCandidate> { sourceRank(it) }
                .thenByDescending { candidate ->
                    if (branchId != null && candidate.branchId == branchId) 1 else 0
                }
                .thenByDescending { it.observedAt },
        )
        .firstOrNull()

    private fun sourceRank(candidate: PriceCandidate): Int = when (candidate.source) {
        PriceSource.OFFICIAL -> 500
        PriceSource.PUBLIC_CATALOG -> 400
        PriceSource.USER_REPORT -> when (candidate.verification) {
            VerificationStatus.OFFICIAL_VERIFIED -> 460
            VerificationStatus.COMMUNITY_CONFIRMED -> 350
            VerificationStatus.USER_CONFIRMED -> 340
            VerificationStatus.UNVERIFIED -> 300
        }
        PriceSource.MANUAL -> 100
    }
}
