package com.example.glassscreentime.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val PureDarkColors = darkColorScheme(
    background = Color(0xFF000000), // Solid Black
    surface = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    primary = Color(0xFF0A84FF)
)

private val PureLightColors = lightColorScheme(
    background = Color(0xFFFFFFFF), // Solid White
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    onSurface = Color(0xFF000000),
    primary = Color(0xFF007AFF)
)

@Composable
fun GlassScreenTimeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PureDarkColors else PureLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

/**
 * Optimized iOS 26 Liquid Glass Modifier
 * Uses translucent gradients + crisp specular border highlights.
 */
@Composable
fun Modifier.ios26Glass(
    cornerRadius: Dp = 24.dp,
    darkTheme: Boolean = isSystemInDarkTheme(),
    blurEnabled: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)

    val bgBrush = if (darkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.06f),
                Color.Black.copy(alpha = 0.03f)
            )
        )
    }

    val borderBrush = if (darkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.18f),
                Color.Black.copy(alpha = 0.05f)
            )
        )
    }

    val blurModifier = if (blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = android.graphics.RenderEffect.createBlurEffect(
                28f, 28f, android.graphics.Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    } else Modifier

    return this
        .clip(shape)
        .then(blurModifier)
        .background(brush = bgBrush, shape = shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}
