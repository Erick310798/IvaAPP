package com.mn23.ivaapp.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mn23.ivaapp.R
import com.mn23.ivaapp.calc.LineItem
import com.mn23.ivaapp.calc.amountInWords
import com.mn23.ivaapp.calc.toAmountOrNull
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalculatorApp(vm: CalculatorViewModel) {
    val focus = LocalFocusManager.current
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        GlassBackdrop(ImageBitmap.imageResource(R.drawable.background)) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp),
            ) {
                Text(
                    "Calculadora de IVA y renta",
                    Modifier.padding(start = 4.dp, top = 12.dp, bottom = 14.dp).semantics { heading() },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                GlassPills(vm.mode, onSelect = { focus.clearFocus(); vm.mode = it })
                AnimatedContent(
                    vm.mode,
                    Modifier.weight(1f).padding(top = 14.dp),
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                    label = "mode",
                ) { mode ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (mode) {
                            Mode.Basic -> BasicScreen(vm)
                            Mode.Advanced -> AdvancedScreen(vm)
                            Mode.Rental -> RentalScreen(vm)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BasicScreen(vm: CalculatorViewModel) {
    GlassCard("Calcular IVA", onClear = vm::clearBasic) {
        Text("Escribe cualquiera de los tres valores.", color = SoftWhite, fontSize = 14.sp)
        NumberField("Monto base", vm.base, { vm.editBasic(BasicField.Base, it) }, prefix = "$")
        NumberField("IVA 13%", vm.iva, { vm.editBasic(BasicField.Iva, it) }, prefix = "$")
        NumberField("Total", vm.total, { vm.editBasic(BasicField.Total, it) }, prefix = "$")
    }
    WordsCard(vm.total.toAmountOrNull())
}

@Composable
private fun AdvancedScreen(vm: CalculatorViewModel) {
    GlassCard("Productos", onClear = vm::clearItems) {
        vm.items.forEach { item ->
            key(item.id) {
                ItemRow(item, vm.showDescriptions, vm::updateItem) { vm.removeItem(item.id) }
                GlassDivider()
            }
        }
        GlassButton("Agregar producto", vm::addItem)
        GlassSwitch("Precios incluyen IVA", vm.pricesIncludeIva, { vm.pricesIncludeIva = it })
        GlassSwitch("Descripción de productos", vm.showDescriptions, { vm.showDescriptions = it })
    }
    val invoice = vm.invoice
    GlassCard("Totales") {
        AmountRow("Monto base", invoice.base.money())
        AmountRow("IVA 13%", invoice.iva.money())
        GlassDivider()
        TotalAmount("Total", invoice.total)
    }
    WordsCard(invoice.total)
}

@Composable
private fun ItemRow(
    item: LineItem,
    showDescription: Boolean,
    onChange: (LineItem) -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showDescription) {
            TextEntryField("Descripción", item.description) { onChange(item.copy(description = it)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            NumberField(
                "Unid.", item.quantity, { onChange(item.withQuantity(it)) },
                Modifier.weight(.6f), placeholder = "1", fontSize = 16, maxIntegers = 6, maxDecimals = 3,
            )
            NumberField(
                "P. unidad", item.unitPrice, { onChange(item.withUnitPrice(it)) },
                Modifier.weight(1f), fontSize = 16,
            )
            NumberField(
                "Subtotal", item.total, { onChange(item.withTotal(it)) },
                Modifier.weight(1.1f), fontSize = 16,
            )
            Box(
                Modifier
                    .size(width = 36.dp, height = 52.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onRemove)
                    .semantics { contentDescription = "Quitar producto" },
                contentAlignment = Alignment.Center,
            ) { Text("×", fontSize = 24.sp, color = Accent) }
        }
    }
}

@Composable
private fun RentalScreen(vm: CalculatorViewModel) {
    GlassCard("Alquiler o pago", onClear = vm::clearRental) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(
                "Monto por día", vm.rentAmount, { vm.rentAmount = it }, Modifier.weight(1.6f), prefix = "$",
            )
            NumberField(
                "Días", vm.rentDays, { vm.rentDays = it }, Modifier.weight(1f),
                placeholder = "1", maxIntegers = 4, maxDecimals = 0,
            )
        }
        Text("Para un pago único, deja los días en 1.", color = SoftWhite, fontSize = 13.sp)
        GlassSwitch("Sumar renta", vm.withRenta, { vm.withRenta = it }, "Monto × 1.1111")
        GlassSwitch("Sumar IVA", vm.withIva, { vm.withIva = it }, "13%")
    }
    val result = vm.rentalResult
    GlassCard("Total a pagar") {
        AmountRow("Monto por día", result.amount.money())
        if (vm.withRenta) AmountRow("+ Renta", result.renta.money())
        if (vm.withIva) AmountRow("+ IVA 13%", result.iva.money())
        AmountRow("Total por día", result.dailyTotal.money(), emphasized = true)
        GlassDivider()
        TotalAmount(if (result.days == 1) "Total por 1 día" else "Total por ${result.days} días", result.total)
        if (vm.withRenta) {
            GlassDivider()
            AmountRow("Renta incluida en el total", result.totalRenta.money())
            AmountRow("Recibe si se le retiene la renta", result.totalReceived.money())
        }
    }
    WordsCard(result.total)
}

@Composable
private fun TotalAmount(label: String, amount: BigDecimal) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = SoftWhite, fontSize = 14.sp)
        Text(amount.money(), color = Accent, fontSize = 34.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WordsCard(total: BigDecimal?) {
    val date = remember { LocalDate.now().format(DATE_FORMAT) }
    val words = total?.takeIf { it.signum() > 0 }?.let(::amountInWords)
    GlassCard("Son") {
        Text(words ?: "…", fontSize = 15.sp, lineHeight = 21.sp)
        Text(date, color = SoftWhite, fontSize = 13.sp)
    }
}

private val DATE_FORMAT = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es"))

private fun BigDecimal.money(): String =
    "$" + DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).format(this)
