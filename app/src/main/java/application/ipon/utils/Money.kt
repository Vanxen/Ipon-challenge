package application.ipon.utils

fun money(c: Long): String = "₱%,.2f".format(c / 100.0)

/** Pesos to centavos; null if not a positive amount with at most 2 decimals. */
fun toCents(s: String): Long? = s.trim().replace(",", "")
    .takeIf { Regex("\\d{1,10}(\\.\\d{1,2})?").matches(it) }
    ?.toBigDecimal()?.movePointRight(2)?.toLong()?.takeIf { it > 0 }

fun streak(days: Set<Long>, today: Long): Int {
    var d = if (today in days) today else today - 1
    var n = 0
    while (d in days) { n++; d-- }
    return n
}

fun plain(c: Long): String = java.math.BigDecimal.valueOf(c, 2).toPlainString()

fun balanceOk(balance: Long, old: Long, new: Long) = balance - old + new >= 0
