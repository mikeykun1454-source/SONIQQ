package com.soniq.music.core.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient layered backdrop with subtle refraction-inspired radial blooms
 * optimized to avoid heavy GPU overdraw across all Android 8+ devices.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    primaryGlow: Color = LocalSoniqGlass.current.ambientGlowPrimary,
    secondaryGlow: Color = LocalSoniqGlass.current.ambientGlowSecondary,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalSoniqGlass.current
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.backgroundTop,
                        palette.backgroundBottom,
                        palette.backgroundTop
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.18f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.72f),
                        radius = size.width * 0.80f
                    ),
                    radius = size.width * 0.80f,
                    center = Offset(size.width * 0.88f, size.height * 0.72f)
                )
            }
    ) {
        content()
    }
}

/**
 * Translucent Liquid Glass card modifier with vertical specular reflection
 * gradient and subtle rim border.
 */
@Composable
fun Modifier.liquidGlassCard(
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false
): Modifier {
    val palette = LocalSoniqGlass.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (elevated) palette.glassSurfaceElevated else palette.glassSurface
    return this
        .shadow(
            elevation = if (palette.isDark) 0.dp else if (elevated) 14.dp else 8.dp,
            shape = shape,
            ambientColor = Color(0xFF4D3B8C).copy(alpha = 0.10f),
            spotColor = Color(0xFF4D3B8C).copy(alpha = 0.12f)
        )
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    baseFill.copy(alpha = (baseFill.alpha + 0.04f).coerceAtMost(0.95f)),
                    baseFill
                ),
                start = Offset.Zero,
                end = Offset(0f, 380f)
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(palette.glassBorderTop, palette.glassBorderBottom)
            ),
            shape = shape
        )
}

/**
 * Optional GPU RenderEffect blur applied only to decorative background artwork layers
 * on Android 12+ (API 31) where hardware blur is fast and reliable.
 */
fun Modifier.safeBackdropBlur(radius: Dp = 48.dp): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }
}
