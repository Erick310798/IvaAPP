package com.mn23.ivaapp.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class TaxCalculatorTest {
    private fun d(s: String) = BigDecimal(s)
    private fun iva(b: String, i: String, t: String) = IvaBreakdown(d(b), d(i), d(t))

    @Test fun `iva desde cualquiera de los tres valores`() {
        assertEquals(iva("100.00", "13.00", "113.00"), ivaFromBase(d("100")))
        assertEquals(iva("100.00", "13.00", "113.00"), ivaFromTotal(d("113")))
        assertEquals(iva("100.00", "13.00", "113.00"), ivaFromIva(d("13")))
        assertEquals(iva("88.50", "11.50", "100.00"), ivaFromTotal(d("100")))
    }

    @Test fun `factura con y sin iva incluido`() {
        val items = listOf(d("100.00"), d("13.00"))
        assertEquals(iva("100.00", "13.00", "113.00"), invoiceTotals(items, true))
        assertEquals(iva("113.00", "14.69", "127.69"), invoiceTotals(items, false))
    }

    @Test fun `alquiler del ejemplo, 45 diarios por 4 dias`() {
        val r = rental(d("45"), 4, withRenta = true, withIva = true)
        assertEquals(d("50.00"), r.subtotal)
        assertEquals(d("6.50"), r.iva)
        assertEquals(d("56.50"), r.dailyTotal)
        assertEquals(d("226.00"), r.total)
        assertEquals(d("20.00"), r.totalRenta)
        assertEquals(d("206.00"), r.totalReceived)
    }

    @Test fun `alquiler con impuestos seleccionables`() {
        assertEquals(d("295.05"), rental(d("235"), 1, true, true).total)
        assertEquals(d("261.11"), rental(d("235"), 1, true, false).total)
        assertEquals(d("265.55"), rental(d("235"), 1, false, true).total)
        assertEquals(d("235.00"), rental(d("235"), 1, false, false).total)
    }

    @Test fun `producto completa el campo que falta`() {
        assertEquals("7.50", LineItem(1).withQuantity("3").withUnitPrice("2.5").total)
        assertEquals("2.50", LineItem(1).withQuantity("3").withTotal("7.5").unitPrice)
        val onlyTotal = LineItem(1).withTotal("20")
        assertEquals("1", onlyTotal.quantity)
        assertEquals("20.00", onlyTotal.unitPrice)
        assertEquals("5.00", onlyTotal.withQuantity("4").unitPrice)
        assertEquals("", onlyTotal.withQuantity("0").unitPrice)
        assertEquals("", LineItem(1).withUnitPrice("5").withUnitPrice("").total)
    }

    @Test fun `entrada numerica`() {
        assertEquals("1.5", sanitizeNumber("1,5"))
        assertEquals("", sanitizeNumber(""))
        assertNull(sanitizeNumber("1.2.3"))
        assertNull(sanitizeNumber("1.234"))
        assertNull(sanitizeNumber("-1"))
        assertNull(sanitizeNumber("1.", maxDecimals = 0))
    }

    @Test fun `monto en letras`() {
        fun check(n: String, w: String) = assertEquals("$w/100 DÓLARES", amountInWords(d(n)))
        check("0", "CERO 00")
        check("1", "UNO 00")
        check("100.05", "CIEN 05")
        check("226", "DOSCIENTOS VEINTISÉIS 00")
        check("295.05", "DOSCIENTOS NOVENTA Y CINCO 05")
        check("1001", "MIL UNO 00")
        check("21021", "VEINTIÚN MIL VEINTIUNO 00")
        check("131000", "CIENTO TREINTA Y UN MIL 00")
        check("1000000", "UN MILLÓN 00")
        check("21500100.99", "VEINTIÚN MILLONES QUINIENTOS MIL CIEN 99")
        assertNull(amountInWords(d("1000000000000")))
    }
}
