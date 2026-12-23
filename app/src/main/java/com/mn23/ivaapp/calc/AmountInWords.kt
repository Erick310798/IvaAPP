package com.mn23.ivaapp.calc

import java.math.BigDecimal

private val UNITS = listOf(
    "", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez",
    "once", "doce", "trece", "catorce", "quince", "dieciséis", "diecisiete", "dieciocho",
    "diecinueve", "veinte", "veintiuno", "veintidós", "veintitrés", "veinticuatro",
    "veinticinco", "veintiséis", "veintisiete", "veintiocho", "veintinueve",
)
private val TENS = listOf(
    "", "", "", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa",
)
private val HUNDREDS = listOf(
    "", "ciento", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos",
    "setecientos", "ochocientos", "novecientos",
)
private const val MILLION = 1_000_000L

/** Ej.: 226.50 -> "DOSCIENTOS VEINTISÉIS 50/100 DÓLARES". Null si el monto es demasiado grande. */
fun amountInWords(amount: BigDecimal): String? {
    val cents = amount.toCents()
    val whole = cents.toBigInteger()
    if (cents.signum() < 0 || whole.bitLength() > 62) return null
    val n = whole.toLong()
    if (n >= MILLION * MILLION) return null
    val fraction = cents.remainder(BigDecimal.ONE).movePointRight(2).toInt()
    val words = if (n == 0L) "cero" else words(n)
    return "$words ${fraction.toString().padStart(2, '0')}/100 dólares".uppercase()
}

private fun words(n: Long): String = when {
    n >= MILLION -> {
        val millions = n / MILLION
        val head = if (millions == 1L) "un millón" else "${shortened(words(millions))} millones"
        join(head, words(n % MILLION))
    }
    n >= 1000 -> {
        val thousands = n / 1000
        val head = if (thousands == 1L) "mil" else "${shortened(words(thousands))} mil"
        join(head, words(n % 1000))
    }
    n == 100L -> "cien"
    n > 100 -> join(HUNDREDS[(n / 100).toInt()], words(n % 100))
    n < 30 -> UNITS[n.toInt()]
    n % 10 == 0L -> TENS[(n / 10).toInt()]
    else -> "${TENS[(n / 10).toInt()]} y ${UNITS[(n % 10).toInt()]}"
}

/** "uno" se acorta delante de "mil" y "millones": veintiún mil, treinta y un mil. */
private fun shortened(words: String): String = when {
    words.endsWith("veintiuno") -> words.removeSuffix("veintiuno") + "veintiún"
    words.endsWith("uno") -> words.removeSuffix("o")
    else -> words
}

private fun join(a: String, b: String) = if (b.isEmpty()) a else "$a $b"
