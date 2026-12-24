package com.mn23.ivaapp.calc

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

fun BigDecimal.money(): String =
    "$" + DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).format(this)

fun daysLabel(days: Int): String = if (days == 1) "1 día" else "$days días"

/** Textos que se copian o se comparten. */
fun basicSummary(result: IvaBreakdown, date: String): String = summary(
    "Cálculo de IVA",
    listOf("Monto base: ${result.base.money()}", "IVA 13%: ${result.iva.money()}"),
    result.total,
    date,
)

fun invoiceSummary(
    items: List<LineItem>,
    result: IvaBreakdown,
    pricesIncludeIva: Boolean,
    date: String,
): String = summary(
    if (pricesIncludeIva) "Productos (precios con IVA)" else "Productos (precios sin IVA)",
    items.mapNotNull { item ->
        item.total.toAmountOrNull()?.let {
            "${item.quantity} × ${item.description.trim().ifEmpty { "Producto" }}: ${it.money()}"
        }
    } + listOf("", "Monto base: ${result.base.money()}", "IVA 13%: ${result.iva.money()}"),
    result.total,
    date,
)

fun rentalSummary(result: RentalBreakdown, withRenta: Boolean, withIva: Boolean, date: String): String = summary(
    "Alquiler por ${daysLabel(result.days)}",
    listOfNotNull(
        "Monto por día: ${result.amount.money()}",
        if (withRenta) "Renta: ${result.renta.money()}" else null,
        if (withIva) "IVA 13%: ${result.iva.money()}" else null,
        "Total por día: ${result.dailyTotal.money()}",
    ),
    result.total,
    date,
)

private fun summary(title: String, lines: List<String>, total: BigDecimal, date: String): String =
    (listOf(title) + lines + listOfNotNull("Total: ${total.money()}", amountInWords(total), date))
        .joinToString("\n")
