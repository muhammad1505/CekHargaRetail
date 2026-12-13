package app.cekhargaretail.domain

object QuantityPolicy {
    const val MAX_QUANTITY = 99

    fun increment(current: Int): Int =
        (current.coerceAtLeast(0) + 1).coerceAtMost(MAX_QUANTITY)

    fun decrement(current: Int): Int =
        (current - 1).coerceAtLeast(1)

    fun sanitize(input: Int): Int =
        input.coerceIn(1, MAX_QUANTITY)
}
