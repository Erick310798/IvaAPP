package com.mn23.ivaapp.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

val Background = Color(0xFF08403F)
private val DotColor = Color(0x4D9FE3CF)

/** Fondo de puntos que los vidrios vuelven a dibujar, desenfocado y refractado. */
private val LocalBackdrop = staticCompositionLocalOf<Brush> { error("Falta GlassBackdrop") }

/** Debe ocupar toda la ventana: los vidrios se alinean con los puntos usando su posición en la raíz. */
@Composable
fun GlassBackdrop(content: @Composable BoxScope.() -> Unit) {
    val density = LocalDensity.current
    val dots = remember(density) { dotPattern(density) }
    CompositionLocalProvider(LocalBackdrop provides dots) {
        Box(Modifier.fillMaxSize().background(Background), content = content)
    }
}

/** Dibuja el fondo de puntos en la capa que luego se ve a través de los vidrios flotantes. */
@Composable
fun Modifier.dottedBackground(): Modifier = background(LocalBackdrop.current)

private fun dotPattern(density: Density): Brush = with(density) {
    val step = 26.dp.roundToPx()
    val tile = ImageBitmap(step, step)
    Canvas(tile).apply {
        drawRect(Rect(0f, 0f, step.toFloat(), step.toFloat()), Paint().apply { color = Background })
        drawCircle(Offset(step / 2f, step / 2f), 1.2.dp.toPx(), Paint().apply { color = DotColor })
    }
    ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}

/**
 * Superficie de vidrio líquido: desenfoca el fondo, lo refracta cerca del borde y añade un brillo.
 * La refracción requiere Android 13; en 12 queda solo el desenfoque.
 *
 * [behind] es la capa con lo que hay detrás de un vidrio flotante; sin ella se usa el fondo de puntos.
 */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    blur: Dp = 2.dp,
    tint: Brush = CardTint,
    rim: Brush = RimBrush,
    rimWidth: Dp = 1.dp,
    behind: GraphicsLayer? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier.clip(shape)) {
        GlassLayer(Modifier.matchParentSize(), cornerRadius, blur, behind)
        Box(Modifier.matchParentSize().background(tint).border(rimWidth, rim, shape))
        content()
    }
}

private val CardTint = Brush.linearGradient(
    0f to Color.White.copy(alpha = .16f),
    .45f to Color.White.copy(alpha = .07f),
    1f to Color.White.copy(alpha = .11f),
)

private val RimBrush = Brush.linearGradient(
    0f to Color.White.copy(alpha = .60f),
    .35f to Color.White.copy(alpha = .20f),
    .65f to Color.White.copy(alpha = .14f),
    1f to Color.White.copy(alpha = .38f),
)

@Composable
private fun GlassLayer(modifier: Modifier, cornerRadius: Dp, blur: Dp, behind: GraphicsLayer?) {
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
                translate(-position.x, -position.y) {
                    // Sin desenfoque (Android 11 o anterior), el contenido de atrás estorbaría al texto.
                    if (behind != null && Build.VERSION.SDK_INT >= 31) {
                        drawLayer(behind)
                    } else {
                        drawRect(backdrop, topLeft = position, size = this@drawBehind.size)
                    }
                }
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
