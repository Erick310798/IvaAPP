package com.mn23.ivaapp.ui

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

/** Imagen de fondo que los vidrios vuelven a dibujar, desenfocada y refractada. */
private class Backdrop(val image: ImageBitmap, val rootSize: IntSize)

private val LocalBackdrop = staticCompositionLocalOf<Backdrop> { error("Falta GlassBackdrop") }

/** Debe ocupar toda la ventana: los vidrios se alinean con la imagen usando su posición en la raíz. */
@Composable
fun GlassBackdrop(image: ImageBitmap, content: @Composable BoxScope.() -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    // Sin RenderEffect (Android 11 o anterior), una copia diminuta ampliada hace de desenfoque.
    val glassImage = remember(image) {
        if (Build.VERSION.SDK_INT >= 31) image
        else Bitmap.createScaledBitmap(image.asAndroidBitmap(), 36, 62, true).asImageBitmap()
    }
    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        CompositionLocalProvider(LocalBackdrop provides Backdrop(glassImage, size)) { content() }
    }
}

/**
 * Superficie de vidrio líquido: desenfoca el fondo, lo refracta cerca del borde y añade un brillo.
 * La refracción requiere Android 13; en 12 queda solo el desenfoque.
 */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    blur: Dp = 10.dp,
    tint: Color = Color(0x59101820),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier.clip(shape)) {
        GlassLayer(Modifier.matchParentSize(), cornerRadius, blur)
        Box(Modifier.matchParentSize().drawBehind { drawRect(tint) }.border(1.dp, RimBrush, shape))
        content()
    }
}

private val RimBrush = Brush.linearGradient(
    0f to Color.White.copy(alpha = .60f),
    .35f to Color.White.copy(alpha = .12f),
    .65f to Color.White.copy(alpha = .08f),
    1f to Color.White.copy(alpha = .38f),
)

@Composable
private fun GlassLayer(modifier: Modifier, cornerRadius: Dp, blur: Dp) {
    val backdrop = LocalBackdrop.current
    val density = LocalDensity.current
    var position by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val effect = remember(size, density, cornerRadius, blur) {
        when {
            size.width == 0 || size.height == 0 -> null
            Build.VERSION.SDK_INT >= 33 -> refraction(size, density, cornerRadius, blur)
            Build.VERSION.SDK_INT >= 31 -> blurEffect(density, blur)
            else -> null
        }?.asComposeRenderEffect()
    }
    Spacer(
        modifier
            .onSizeChanged { size = it }
            .onGloballyPositioned { position = it.positionInRoot() }
            .graphicsLayer {
                renderEffect = effect
                clip = true
            }
            .drawBehind {
                val root = backdrop.rootSize
                if (root == IntSize.Zero) return@drawBehind
                val image = backdrop.image
                // Mismo encuadre que ContentScale.Crop en la imagen de la raíz.
                val scale = max(root.width / image.width.toFloat(), root.height / image.height.toFloat())
                val w = image.width * scale
                val h = image.height * scale
                drawImage(
                    image = image,
                    dstOffset = IntOffset(
                        ((root.width - w) / 2 - position.x).roundToInt(),
                        ((root.height - h) / 2 - position.y).roundToInt(),
                    ),
                    dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                    filterQuality = FilterQuality.Medium,
                )
            },
    )
}

@RequiresApi(31)
private fun blurEffect(density: Density, blur: Dp): RenderEffect = with(density) {
    RenderEffect.createBlurEffect(blur.toPx(), blur.toPx(), Shader.TileMode.CLAMP)
}

@RequiresApi(33)
private fun refraction(size: IntSize, density: Density, corner: Dp, blur: Dp): RenderEffect = with(density) {
    val halfMin = minOf(size.width, size.height) / 2f
    val shader = RuntimeShader(REFRACTION_SHADER).apply {
        setFloatUniform("size", size.width.toFloat(), size.height.toFloat())
        setFloatUniform("radius", minOf(corner.toPx(), halfMin))
        setFloatUniform("edge", minOf(22.dp.toPx(), halfMin))
        setFloatUniform("strength", 34.dp.toPx())
        setFloatUniform("rim", 2.5.dp.toPx())
    }
    RenderEffect.createChainEffect(
        RenderEffect.createRuntimeShaderEffect(shader, "content"),
        blurEffect(density, blur),
    )
}

private const val REFRACTION_SHADER = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float edge;
uniform float strength;
uniform float rim;

half4 main(float2 coord) {
    float2 p = coord - size * 0.5;
    float2 q = abs(p) - size * 0.5 + radius;
    float2 outer = max(q, 0.0);
    float dist = length(outer) + min(max(q.x, q.y), 0.0) - radius;

    float2 n = q.x > 0.0 && q.y > 0.0 ? normalize(outer)
        : (q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
    n *= float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);

    // Perfil de lente: plano en el centro y muy curvo junto al borde.
    float t = clamp(1.0 + dist / edge, 0.0, 1.0);
    float bend = 1.0 - sqrt(max(1.0 - t * t, 0.0));
    float2 shift = -n * bend * strength;
    float2 lo = float2(0.5);
    float2 hi = size - 0.5;

    half3 c;
    c.r = content.eval(clamp(coord + shift * 1.12, lo, hi)).r;
    c.g = content.eval(clamp(coord + shift, lo, hi)).g;
    c.b = content.eval(clamp(coord + shift * 0.88, lo, hi)).b;

    half luma = dot(c, half3(0.2126, 0.7152, 0.0722));
    c = mix(half3(luma), c, 1.25);

    float light = abs(dot(n, normalize(float2(-0.6, -0.8))));
    float glow = pow(light, 3.0) * smoothstep(-rim * 3.0, 0.0, dist);
    c += half(glow * 0.30 + bend * 0.06);
    return half4(clamp(c, 0.0, 1.0), 1.0);
}
"""
