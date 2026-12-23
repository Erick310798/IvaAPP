package com.mn23.ivaapp.calc

import java.math.BigDecimal
import java.math.RoundingMode

private val IVA_RATE = BigDecimal("0.13")
private val IVA_FACTOR = BigDecimal("1.13")

/** Factor que suma la renta a un pago (aprox. 1 / 0.90). */
private val RENTA_FACTOR = BigDecimal("1.1111")

fun BigDecimal.toCents(): BigDecimal = setScale(2, RoundingMode.HALF_UP)

data class IvaBreakdown(val base: BigDecimal, val iva: BigDecimal, val total: BigDecimal)

fun ivaFromBase(base: BigDecimal): IvaBreakdown {
    val b = base.toCents()
    val iva = (b * IVA_RATE).toCents()
    return IvaBreakdown(b, iva, b + iva)
}

fun ivaFromTotal(total: BigDecimal): IvaBreakdown {
    val t = total.toCents()
    val base = t.divide(IVA_FACTOR, 2, RoundingMode.HALF_UP)
    return IvaBreakdown(base, t - base, t)
}

fun ivaFromIva(iva: BigDecimal): IvaBreakdown {
    val i = iva.toCents()
    val base = i.divide(IVA_RATE, 2, RoundingMode.HALF_UP)
    return IvaBreakdown(base, i, base + i)
}

/** Totales de una factura a partir de la suma de sus subtotales. */
fun invoiceTotals(subtotals: List<BigDecimal>, pricesIncludeIva: Boolean): IvaBreakdown {
    val sum = subtotals.fold(BigDecimal.ZERO, BigDecimal::add)
    return if (pricesIncludeIva) ivaFromTotal(sum) else ivaFromBase(sum)
}

/** Montos por dia, salvo los que indican lo contrario. */
data class RentalBreakdown(
    val amount: BigDecimal,
    val renta: BigDecimal,
    val iva: BigDecimal,
    val days: Int,
) {
    val subtotal: BigDecimal = amount + renta
    val dailyTotal: BigDecimal = subtotal + iva
    val total: BigDecimal = dailyTotal * days.toBigDecimal()
    val totalRenta: BigDecimal = renta * days.toBigDecimal()

    /** Lo que recibe el dueno en todo el periodo si se le retiene la renta. */
    val totalReceived: BigDecimal = total - totalRenta
}

/** Se redondea a centavos en cada paso para que el desglose visible siempre cuadre. */
fun rental(amount: BigDecimal, days: Int, withRenta: Boolean, withIva: Boolean): RentalBreakdown {
    val a = amount.toCents()
    val gross = if (withRenta) (a * RENTA_FACTOR).toCents() else a
    val iva = if (withIva) (gross * IVA_RATE).toCents() else BigDecimal("0.00")
    return RentalBreakdown(a, gross - a, iva, days)
}
