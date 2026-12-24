package com.mn23.ivaapp.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.mn23.ivaapp.calc.IvaBreakdown
import com.mn23.ivaapp.calc.LineItem
import com.mn23.ivaapp.calc.RentalBreakdown
import com.mn23.ivaapp.calc.invoiceTotals
import com.mn23.ivaapp.calc.ivaFromBase
import com.mn23.ivaapp.calc.ivaFromIva
import com.mn23.ivaapp.calc.ivaFromTotal
import com.mn23.ivaapp.calc.rental
import com.mn23.ivaapp.calc.toAmountOrNull
import java.math.BigDecimal

enum class Mode(val label: String) { Basic("Básico"), Advanced("Avanzado"), Rental("Alquiler") }

enum class BasicField { Base, Iva, Total }

class CalculatorViewModel : ViewModel() {
    var mode by mutableStateOf(Mode.Basic)

    // Básico
    var base by mutableStateOf("")
        private set
    var iva by mutableStateOf("")
        private set
    var total by mutableStateOf("")
        private set

    fun editBasic(field: BasicField, text: String) {
        val amount = text.toAmountOrNull()
        val result: IvaBreakdown? = amount?.let {
            when (field) {
                BasicField.Base -> ivaFromBase(it)
                BasicField.Iva -> ivaFromIva(it)
                BasicField.Total -> ivaFromTotal(it)
            }
        }
        // El campo que se está escribiendo conserva su texto; solo se completan los otros dos.
        base = if (field == BasicField.Base) text else result?.base?.toPlainString().orEmpty()
        iva = if (field == BasicField.Iva) text else result?.iva?.toPlainString().orEmpty()
        total = if (field == BasicField.Total) text else result?.total?.toPlainString().orEmpty()
    }

    fun clearBasic() = editBasic(BasicField.Base, "")

    // Avanzado
    private var nextId = 1L
    val items = mutableStateListOf(LineItem(id = 0))
    var pricesIncludeIva by mutableStateOf(true)

    /** Producto abierto para editarlo; los demás se muestran en una línea. */
    var openItemId by mutableStateOf<Long?>(0L)
    val invoice: IvaBreakdown
        get() = invoiceTotals(items.mapNotNull { it.total.toAmountOrNull() }, pricesIncludeIva)

    fun addItem() {
        openItemId = nextId
        items.add(LineItem(id = nextId++))
    }

    fun updateItem(item: LineItem) {
        val index = items.indexOfFirst { it.id == item.id }
        if (index >= 0) items[index] = item
    }

    fun removeItem(id: Long) {
        items.removeAll { it.id == id }
        if (items.isEmpty()) addItem()
    }

    fun clearItems() {
        items.clear()
        addItem()
    }

    // Alquiler
    var rentAmount by mutableStateOf("")
    var rentDays by mutableStateOf("")
    var withRenta by mutableStateOf(true)
    var withIva by mutableStateOf(true)
    val rentalResult: RentalBreakdown
        get() = rental(
            amount = rentAmount.toAmountOrNull() ?: BigDecimal.ZERO,
            days = if (rentDays.isEmpty()) 1 else rentDays.toInt(),
            withRenta = withRenta,
            withIva = withIva,
        )

    fun changeDays(delta: Int) {
        rentDays = (rentalResult.days + delta).coerceIn(1, MAX_DAYS).toString()
    }

    fun clearRental() {
        rentAmount = ""
        rentDays = ""
        withRenta = true
        withIva = true
    }

    fun clearCurrent() = when (mode) {
        Mode.Basic -> clearBasic()
        Mode.Advanced -> clearItems()
        Mode.Rental -> clearRental()
    }

    private companion object {
        const val MAX_DAYS = 9999
    }
}
