package com.mn23.ivaapp.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mn23.ivaapp.R
import com.mn23.ivaapp.calc.IvaBreakdown
import com.mn23.ivaapp.calc.LineItem
import com.mn23.ivaapp.calc.amountInWords
import com.mn23.ivaapp.calc.basicSummary
import com.mn23.ivaapp.calc.daysLabel
import com.mn23.ivaapp.calc.invoiceSummary
import com.mn23.ivaapp.calc.money
import com.mn23.ivaapp.calc.rentalSummary
import com.mn23.ivaapp.calc.toAmountOrNull
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DockMargin = 10.dp

@Composable
fun CalculatorApp(vm: CalculatorViewModel) {
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val behindDock = rememberGraphicsLayer()
    var dockHeight by remember { mutableIntStateOf(0) }
    val ime by rememberUpdatedState(WindowInsets.ime)
    val typing by remember(density) { derivedStateOf { ime.getBottom(density) > 0 } }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        GlassBackdrop {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val short = maxHeight < 480.dp
                val dockSpace = with(density) { dockHeight.toDp() } + DockMargin + 14.dp
                // Lo que se dibuja aquí es lo que se ve a través del vidrio del total.
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            behindDock.record { this@drawWithContent.drawContent() }
                            drawLayer(behindDock)
                        }
                        .dottedBackground(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                            )
                            .padding(horizontal = 16.dp),
                    ) {
                        // En horizontal, con el teclado abierto, solo caben los campos y el total.
                        if (!(short && typing)) {
                            Header(onClear = vm::clearCurrent)
                            GlassPills(vm.mode, onSelect = { focus.clearFocus(); vm.mode = it })
                        }
                        val bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + dockSpace
                        AnimatedContent(
                            vm.mode,
                            // Al escribir, la lista termina encima del total para no tapar el campo activo.
                            Modifier.weight(1f).padding(top = 14.dp, bottom = if (typing) bottom else 0.dp),
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                            label = "mode",
                        ) { mode ->
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = if (typing) 0.dp else bottom),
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
                TotalDock(
                    dockContent(vm),
                    behindDock,
                    compact = typing || short,
                    showActions = !typing,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 600.dp)
                        .safeDrawingPadding()
                        .padding(start = 12.dp, end = 12.dp, bottom = DockMargin)
                        .onSizeChanged { dockHeight = it.height },
                )
            }
        }
    }
}

@Composable
private fun Header(onClear: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shape = RoundedCornerShape(13.dp)
        Box(
            Modifier.size(42.dp).clip(shape).border(1.dp, Color.White.copy(alpha = .28f), shape),
            contentAlignment = Alignment.Center,
        ) {
            // El icono mide 108, pero el sistema solo muestra los 72 del centro.
            Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.requiredSize(63.dp))
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(63.dp))
        }
        Text(
            "IVA y Renta",
            Modifier.weight(1f).semantics { heading() },
            style = Rounded,
            fontSize = 25.sp,
            maxLines = 1,
        )
        TextAction("Limpiar", onClear)
    }
}

@Composable
private fun TextAction(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun BasicScreen(vm: CalculatorViewModel) {
    GlassCard {
        NumberField("Monto base", vm.base, { vm.editBasic(BasicField.Base, it) }, prefix = "$")
        NumberField("IVA 13%", vm.iva, { vm.editBasic(BasicField.Iva, it) }, prefix = "$")
        NumberField("Total", vm.total, { vm.editBasic(BasicField.Total, it) }, prefix = "$")
    }
}

@Composable
private fun AdvancedScreen(vm: CalculatorViewModel) {
    val focus = LocalFocusManager.current
    GlassCard {
        vm.items.forEachIndexed { index, item ->
            key(item.id) {
                if (item.id == vm.openItemId) {
                    ItemEditor(
                        item,
                        onChange = vm::updateItem,
                        onRemove = { focus.clearFocus(); vm.removeItem(item.id) },
                        onDone = { focus.clearFocus(); vm.openItemId = null },
                    )
                    if (vm.items.size > 1) GlassDivider()
                } else {
                    ItemSummary(
                        quantity = item.quantity.ifEmpty { "0" },
                        name = item.description.trim().ifEmpty { "Producto ${index + 1}" },
                        unitPrice = item.unitPrice.orZero().money(),
                        total = item.total.orZero().money(),
                        onClick = { focus.clearFocus(); vm.openItemId = item.id },
                    )
                }
            }
        }
        GlassButton("Agregar producto", R.drawable.ic_add, { focus.clearFocus(); vm.addItem() })
        GlassSwitch("Precios incluyen IVA", vm.pricesIncludeIva, { vm.pricesIncludeIva = it })
        GlassDivider()
        val invoice = vm.invoice
        AmountRow("Monto base", invoice.base.money())
        AmountRow("IVA 13%", invoice.iva.money())
    }
}

@Composable
private fun ItemEditor(item: LineItem, onChange: (LineItem) -> Unit, onRemove: () -> Unit, onDone: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextEntryField("Descripción (opcional)", item.description) { onChange(item.copy(description = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(
                "Unid.", item.quantity, { onChange(item.withQuantity(it)) },
                Modifier.weight(.7f), placeholder = "1", fontSize = 16, maxIntegers = 6, maxDecimals = 3,
            )
            NumberField(
                "P. unidad", item.unitPrice, { onChange(item.withUnitPrice(it)) },
                Modifier.weight(1f), fontSize = 16,
            )
            NumberField(
                "Subtotal", item.total, { onChange(item.withTotal(it)) },
                Modifier.weight(1.1f), fontSize = 16,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextAction("Quitar", onRemove)
            TextAction("Listo", onDone)
        }
    }
}

@Composable
private fun RentalScreen(vm: CalculatorViewModel) {
    GlassCard {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField("Monto por día", vm.rentAmount, { vm.rentAmount = it }, Modifier.weight(1.15f), prefix = "$")
            StepperField("Días", vm.rentDays, { vm.rentDays = it }, vm::changeDays, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToggleChip("Renta", vm.withRenta, { vm.withRenta = it }, Modifier.weight(1f))
            ToggleChip("IVA 13%", vm.withIva, { vm.withIva = it }, Modifier.weight(1f))
        }
    }
    val result = vm.rentalResult
    GlassCard {
        AmountRow("Monto por día", result.amount.money())
        if (vm.withRenta) AmountRow("+ Renta", result.renta.money())
        if (vm.withIva) AmountRow("+ IVA 13%", result.iva.money())
        GlassDivider()
        AmountRow("Total por día", result.dailyTotal.money(), emphasized = true)
        if (vm.withRenta) {
            GlassDivider()
            AmountRow("Renta incluida en el total", result.totalRenta.money())
            AmountRow("Recibe si se le retiene la renta", result.totalReceived.money())
        }
    }
}

private fun dockContent(vm: CalculatorViewModel): DockContent {
    val date = LocalDate.now().format(DATE_FORMAT)
    return when (vm.mode) {
        Mode.Basic -> {
            val result = IvaBreakdown(vm.base.orZero(), vm.iva.orZero(), vm.total.orZero())
            dock("Total con IVA", result.total) { basicSummary(result, date) }
        }
        Mode.Advanced -> {
            val result = vm.invoice
            val count = vm.items.count { it.total.orZero().signum() > 0 }
            dock(if (count == 1) "Total de 1 producto" else "Total de $count productos", result.total) {
                invoiceSummary(vm.items, result, vm.pricesIncludeIva, date)
            }
        }
        Mode.Rental -> {
            val result = vm.rentalResult
            dock("Total por ${daysLabel(result.days)}", result.total) {
                rentalSummary(result, vm.withRenta, vm.withIva, date)
            }
        }
    }
}

private inline fun dock(label: String, total: BigDecimal, summary: () -> String): DockContent {
    val ready = total.signum() > 0
    return DockContent(
        label = label,
        amount = total.money(),
        words = if (ready) amountInWords(total) else null,
        share = if (ready) summary() else null,
    )
}

private fun String.orZero(): BigDecimal = toAmountOrNull() ?: BigDecimal.ZERO

private val DATE_FORMAT = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es"))
