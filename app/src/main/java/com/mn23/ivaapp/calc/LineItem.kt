package com.mn23.ivaapp.calc

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Producto de la factura. Guarda el texto tal como se escribe y completa el campo que falta:
 * [totalIsSource] indica si el usuario escribio el subtotal (true) o el precio unitario (false).
 */
data class LineItem(
    val id: Long,
    val description: String = "",
    val quantity: String = "",
    val unitPrice: String = "",
    val total: String = "",
    val totalIsSource: Boolean = false,
) {
    fun withQuantity(value: String) = copy(quantity = value).recalculated()

    fun withUnitPrice(value: String) =
        copy(unitPrice = value, quantity = quantity.ifEmpty { "1" }, totalIsSource = false).recalculated()

    fun withTotal(value: String) =
        copy(total = value, quantity = quantity.ifEmpty { "1" }, totalIsSource = true).recalculated()

    private fun recalculated(): LineItem {
        val qty = quantity.toAmountOrNull()
        return if (totalIsSource) {
            val t = total.toAmountOrNull()
            val unit = if (t == null || qty == null || qty.signum() == 0) null
            else t.divide(qty, 2, RoundingMode.HALF_UP)
            copy(unitPrice = unit?.toPlainString().orEmpty())
        } else {
            val unit = unitPrice.toAmountOrNull()
            val t = if (unit == null || qty == null) null else (unit * qty).toCents()
            copy(total = t?.toPlainString().orEmpty())
        }
    }
}

fun String.toAmountOrNull(): BigDecimal? = toBigDecimalOrNull()

/** Normaliza lo escrito en un campo numerico, o devuelve null si no es valido. */
fun sanitizeNumber(input: String, maxIntegers: Int = 9, maxDecimals: Int = 2): String? {
    val text = input.trim().replace(',', '.')
    if (text.any { it !in '0'..'9' && it != '.' } || text.count { it == '.' } > 1) return null
    if (maxDecimals == 0 && '.' in text) return null
    val integers = text.substringBefore('.')
    val decimals = text.substringAfter('.', "")
    if (integers.length > maxIntegers || decimals.length > maxDecimals) return null
    return text
}
