package com.mn23.ivaapp.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mn23.ivaapp.calc.sanitizeNumber

val Accent = Color(0xFFFFC37A)
val SoftWhite = Color.White.copy(alpha = .82f)
private val FieldShape = RoundedCornerShape(16.dp)

/** Selector de modo. Los dos bordes del indicador usan resortes distintos y por eso se estira. */
@Composable
fun GlassPills(selected: Mode, onSelect: (Mode) -> Unit, modifier: Modifier = Modifier) {
    Glass(modifier.fillMaxWidth().height(60.dp), cornerRadius = 30.dp) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(5.dp)) {
            val pill = maxWidth / Mode.entries.size
            val left by edge(pill * selected.ordinal, Spring.StiffnessMediumLow)
            val right by edge(pill * (selected.ordinal + 1), Spring.StiffnessLow)
            val start = minOf(left, right)
            val width = maxOf(left, right) - start
            Glass(
                Modifier.offset(x = start).width(width).fillMaxHeight(),
                cornerRadius = 25.dp,
                blur = 3.dp,
                tint = Color.White.copy(alpha = .24f),
            )
            Row(Modifier.fillMaxSize().selectableGroup()) {
                Mode.entries.forEach { mode ->
                    Box(
                        Modifier
                            .width(pill)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .selectable(mode == selected, role = Role.Tab) { onSelect(mode) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            mode.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (mode == selected) Color.White else SoftWhite,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun edge(target: Dp, stiffness: Float) =
    animateDpAsState(target, spring(dampingRatio = .8f, stiffness = stiffness), label = "pill")

@Composable
fun GlassCard(
    title: String,
    onClear: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Glass(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    Modifier.weight(1f).semantics { heading() },
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (onClear != null) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClear)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Limpiar", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                }
            }
            content()
        }
    }
}

@Composable
fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    placeholder: String = "0.00",
    fontSize: Int = 22,
    maxIntegers: Int = 9,
    maxDecimals: Int = 2,
) = GlassField(
    label = label,
    value = value,
    onValueChange = { text -> sanitizeNumber(text, maxIntegers, maxDecimals)?.let(onValueChange) },
    modifier = modifier,
    prefix = prefix,
    placeholder = placeholder,
    fontSize = fontSize,
    keyboard = KeyboardOptions(
        keyboardType = if (maxDecimals == 0) KeyboardType.Number else KeyboardType.Decimal,
        imeAction = ImeAction.Next,
    ),
)

@Composable
fun TextEntryField(label: String, value: String, onValueChange: (String) -> Unit) = GlassField(
    label = label,
    value = value,
    onValueChange = onValueChange,
    placeholder = "Producto",
    fontSize = 16,
    keyboard = KeyboardOptions(
        capitalization = KeyboardCapitalization.Sentences,
        imeAction = ImeAction.Next,
    ),
)

@Composable
private fun GlassField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    fontSize: Int,
    keyboard: KeyboardOptions,
    modifier: Modifier = Modifier,
    prefix: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val border by animateColorAsState(
        if (focused) Accent else Color.White.copy(alpha = .22f), label = "border",
    )
    val style = TextStyle(color = Color.White, fontSize = fontSize.sp, fontWeight = FontWeight.Medium)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = SoftWhite, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = style,
            singleLine = true,
            keyboardOptions = keyboard,
            interactionSource = interaction,
            cursorBrush = SolidColor(Accent),
            decorationBox = { input ->
                Row(
                    Modifier
                        .heightIn(min = 52.dp)
                        .background(Color.Black.copy(alpha = .22f), FieldShape)
                        .border(1.dp, border, FieldShape)
                        .padding(horizontal = if (fontSize <= 16) 8.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (prefix != null) {
                        Text(prefix, Modifier.padding(end = 8.dp), color = SoftWhite, fontSize = fontSize.sp)
                    }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(placeholder, color = Color.White.copy(alpha = .5f), fontSize = fontSize.sp, maxLines = 1)
                        }
                        input()
                    }
                }
            },
        )
    }
}

@Composable
fun GlassSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit, detail: String? = null) {
    val progress by animateFloatAsState(if (checked) 1f else 0f, spring(.7f, 500f), label = "thumb")
    val track by animateColorAsState(
        if (checked) Accent.copy(alpha = .85f) else Color.Black.copy(alpha = .28f), label = "track",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(FieldShape)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (detail != null) Text(detail, color = SoftWhite, fontSize = 13.sp)
        }
        Box(
            Modifier
                .size(52.dp, 30.dp)
                .background(track, CircleShape)
                .border(1.dp, Color.White.copy(alpha = .3f), CircleShape)
                .padding(3.dp),
        ) {
            Box(Modifier.offset(x = 22.dp * progress).size(24.dp).background(Color.White, CircleShape))
        }
    }
}

@Composable
fun GlassButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = .16f))
            .border(1.dp, Color.White.copy(alpha = .32f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun AmountRow(label: String, amount: String, emphasized: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            Modifier.weight(1f),
            color = if (emphasized) Color.White else SoftWhite,
            fontSize = 15.sp,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
        )
        Text(
            amount,
            Modifier.padding(start = 12.dp),
            fontSize = 16.sp,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
fun GlassDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .2f)))
}
