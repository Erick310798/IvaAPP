package com.mn23.ivaapp.calc

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class SummaryTest {
    private val date = "23 de diciembre de 2026"

    @Test
    fun basicoIncluyeElDesglose() = assertEquals(
        """
        Cálculo de IVA
        Monto base: $50.00
        IVA 13%: $6.50
        Total: $56.50
        CINCUENTA Y SEIS 50/100 DÓLARES
        23 de diciembre de 2026
        """.trimIndent(),
        basicSummary(ivaFromBase(BigDecimal("50")), date),
    )

    @Test
    fun avanzadoListaSoloLosProductosConMonto() {
        val items = listOf(
            LineItem(0, description = " Mesa plegable ").withQuantity("2").withUnitPrice("12.50"),
            LineItem(1).withTotal("18"),
            LineItem(2, description = "Sin precio"),
        )
        assertEquals(
            """
            Productos (precios con IVA)
            2 × Mesa plegable: $25.00
            1 × Producto: $18.00

            Monto base: $38.05
            IVA 13%: $4.95
            Total: $43.00
            CUARENTA Y TRES 00/100 DÓLARES
            23 de diciembre de 2026
            """.trimIndent(),
            invoiceSummary(items, invoiceTotals(listOf(BigDecimal("25"), BigDecimal("18")), true), true, date),
        )
    }

    @Test
    fun alquilerMuestraRentaEIvaSoloSiEstanActivos() {
        assertEquals(
            """
            Alquiler por 4 días
            Monto por día: $45.00
            Renta: $5.00
            IVA 13%: $6.50
            Total por día: $56.50
            Total: $226.00
            DOSCIENTOS VEINTISÉIS 00/100 DÓLARES
            23 de diciembre de 2026
            """.trimIndent(),
            rentalSummary(rental(BigDecimal("45"), 4, true, true), true, true, date),
        )
        assertEquals(
            """
            Alquiler por 1 día
            Monto por día: $45.00
            Total por día: $45.00
            Total: $45.00
            CUARENTA Y CINCO 00/100 DÓLARES
            23 de diciembre de 2026
            """.trimIndent(),
            rentalSummary(rental(BigDecimal("45"), 1, false, false), false, false, date),
        )
    }
}
