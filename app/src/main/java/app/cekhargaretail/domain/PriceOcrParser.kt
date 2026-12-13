package app.cekhargaretail.domain

data class OcrParseResult(
    val candidates: List<Long>,
    val rawText: String,
    val hasExplicitRupiah: Boolean,
) {
    val needsReview: Boolean
        get() = candidates.size != 1 || !hasExplicitRupiah
}

object PriceOcrParser {
    private val rupiahPattern = Regex("""(?i)\brp\.?\s*([0-9][0-9.,\s]{1,14})""")
    private val groupedPattern = Regex("""(?<!\d)(\d{1,3}(?:\.\d{3})+)(?!\d)""")
    private val plainPattern = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    fun parse(text: String): OcrParseResult {
        val values = linkedSetOf<Long>()
        var explicit = false

        rupiahPattern.findAll(text).forEach { match ->
            parseDigits(match.groupValues[1])?.let { value ->
                if (value in 100L..10_000_000L) {
                    values += value
                    explicit = true
                }
            }
        }
        groupedPattern.findAll(text).forEach { match ->
            parseDigits(match.groupValues[1])?.let { value ->
                if (value in 100L..10_000_000L) values += value
            }
        }
        if (values.isEmpty()) {
            plainPattern.findAll(text).forEach { match ->
                parseDigits(match.groupValues[1])?.let { value ->
                    if (value in 100L..10_000_000L) values += value
                }
            }
        }

        return OcrParseResult(
            candidates = values.sorted(),
            rawText = text,
            hasExplicitRupiah = explicit,
        )
    }

    private fun parseDigits(raw: String): Long? {
        val trimmed = raw.trim().replace(" ", "")
        if (trimmed.isEmpty()) return null
        var whole = trimmed
        if (Regex(",\\d{1,2}$").containsMatchIn(whole)) {
            whole = whole.substringBeforeLast(",")
        }
        whole = whole.replace(".", "").replace(",", "")
        if (whole.isEmpty() || whole.length > 9) return null
        return whole.toLongOrNull()
    }
}
