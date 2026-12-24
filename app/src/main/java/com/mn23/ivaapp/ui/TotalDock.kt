package com.mn23.ivaapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mn23.ivaapp.R

/** Lo que muestra la tarjeta fija. [share] es null mientras no haya un monto que compartir. */
class DockContent(val label: String, val amount: String, val words: String?, val share: String?)

private val DockTint = Brush.linearGradient(
    0f to Color(0x66FFF0DC),
    .30f to Color(0x24FFE0B8),
    .60f to Color(0x1FFFC37A),
    1f to Color(0x6BFFC37A),
)
private val DockRim = Brush.linearGradient(
    0f to Color(0xF2FFF4E2),
    .5f to Color(0x99FFE2B8),
    1f to Color(0xBFFFC37A),
)

/** Total siempre visible. En modo [compact] ocupa una línea para dejar sitio al teclado. */
@Composable
fun TotalDock(
    content: DockContent,
    behind: GraphicsLayer,
    compact: Boolean,
    showActions: Boolean,
    modifier: Modifier = Modifier,
) {
    val radius = if (compact) 24.dp else 30.dp
    Glass(
        modifier
            .fillMaxWidth()
            .dropShadow(RoundedCornerShape(radius), Shadow(radius = 18.dp, color = Color(0x4DFFC37A))),
        cornerRadius = radius,
        blur = 9.dp,
        tint = DockTint,
        rim = DockRim,
        rimWidth = 1.5.dp,
        behind = behind,
    ) {
        if (compact) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(content.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                if (showActions) DockActions(content.share)
                Amount(content.amount, 26, Modifier.weight(1f), Alignment.CenterEnd)
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 7.dp)) {
                Text(content.label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Amount(content.amount, 50, Modifier.fillMaxWidth().height(60.dp), Alignment.CenterStart)
                Text(
                    content.words ?: "Escribe un monto para ver el total",
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showActions) DockActions(content.share, Modifier.padding(top = 4.dp))
            }
        }
    }
}

/** El monto se encoge si no cabe en una línea. */
@Composable
private fun Amount(text: String, maxSize: Int, modifier: Modifier, alignment: Alignment) {
    Box(modifier, contentAlignment = alignment) {
        BasicText(
            text,
            style = Rounded.copy(color = Color(0xFFFFD092)),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = maxSize.sp, stepSize = 1.sp),
        )
    }
}

@Composable
private fun DockActions(share: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DockButton("Copiar", R.drawable.ic_copy, share != null) { share?.let(context::copyText) }
        DockButton("Compartir", R.drawable.ic_share, share != null) { share?.let(context::shareText) }
    }
}

/** Se ve pequeño, pero la zona táctil mide 48 dp de alto. */
@Composable
private fun DockButton(label: String, @DrawableRes icon: Int, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else .5f),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .heightIn(min = 32.dp)
                .background(Color.White.copy(alpha = .13f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = .36f), CircleShape)
                .padding(horizontal = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), null, Modifier.size(14.dp), Color.White)
            Text(label, style = Rounded, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

private fun Context.copyText(text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Total", text))
    // Desde Android 13 el sistema ya avisa que se copió.
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, "Copiado", Toast.LENGTH_SHORT).show()
}

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
