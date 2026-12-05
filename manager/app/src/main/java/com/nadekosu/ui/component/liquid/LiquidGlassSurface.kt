package com.nadekosu.ui.component.liquid

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop

/**
 * Glass finish for a translucent surface: a soft sheen over the top part and a thin specular rim
 * that is bright on the lit corners and fades out elsewhere.
 *
 * Does nothing unless full liquid glass is on, so it is safe to leave in every surface.
 * The surface itself still has to be translucent; this only adds the edge and the highlight.
 */
@Composable
fun Modifier.liquidGlassRim(shape: Shape): Modifier {
    if (!ThemeConfig.isFullLiquidGlass) return this

    val dark = isInDarkTheme(ThemeConfig.forceDarkMode)
    val bright = Color.White.copy(alpha = if (dark) 0.34f else 0.9f)
    val faint = if (dark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.06f)
    val sheen = Color.White.copy(alpha = if (dark) 0.07f else 0.22f)

    return this.drawWithContent {
        drawContent()
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(
            outline = outline,
            brush = Brush.verticalGradient(
                colors = listOf(sheen, Color.Transparent),
                startY = 0f,
                endY = size.height * 0.6f,
            ),
        )
        drawOutline(
            outline = outline,
            brush = Brush.linearGradient(
                colors = listOf(bright, faint, bright.copy(alpha = bright.alpha * 0.6f)),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

/**
 * A card that refracts [backdrop] (the wallpaper) the way the bottom bar refracts the page:
 * a light blur, a saturation boost and a lens bend along the edges, then a thin tint on top.
 *
 * The shape has to be a rounded-corner shape for the lens to apply; any other shape just gets
 * the blur and the tint.
 */
fun Modifier.liquidGlassCard(
    backdrop: Backdrop,
    shape: Shape,
    tint: Color,
    pressProgress: () -> Float = { 0f },
    pressScale: () -> Float = { 0f },
): Modifier = this.drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        // Same idea as the bottom bar's pill: the lens deepens while the card is held down.
        val progress = pressProgress()
        vibrancy()
        blur(6.dp.toPx(), 6.dp.toPx())
        lens(
            refractionHeight = 10.dp.toPx() + 8.dp.toPx() * progress,
            refractionAmount = 14.dp.toPx() + 10.dp.toPx() * progress,
        )
    },
    layerBlock = {
        // Bouncy swell on press, like the bar's indicator. Only the glass swells, the text stays.
        val width = size.width.coerceAtLeast(1f)
        val s = 1f + 8.dp.toPx() / width * pressScale()
        scaleX = s
        scaleY = s
    },
    onDrawSurface = {
        drawRect(tint)
        drawRect(Color.Black.copy(alpha = 0.04f * pressProgress()))
    },
)

/** Bright hairline along the bottom edge of a full-width bar (top bars, rails). */
@Composable
fun Modifier.liquidGlassBottomEdge(): Modifier {
    if (!ThemeConfig.isFullLiquidGlass) return this

    val dark = isInDarkTheme(ThemeConfig.forceDarkMode)
    val color = Color.White.copy(alpha = if (dark) 0.22f else 0.7f)

    return this.drawWithContent {
        drawContent()
        val stroke = 1.dp.toPx()
        val y = size.height - stroke / 2f
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = stroke,
        )
    }
}

/**
 * Blurs whatever is behind a dialog's window. Call it from inside the dialog's content.
 * It needs Android 12+ and a device that allows cross-window blur; anywhere else it does nothing.
 */
@Composable
fun GlassDialogWindowEffect(radius: Dp = 24.dp) {
    if (!ThemeConfig.isFullLiquidGlass) return

    val view = LocalView.current
    val radiusPx = with(LocalDensity.current) { radius.roundToPx() }

    DisposableEffect(view, radiusPx) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val params = window.attributes
            params.blurBehindRadius = radiusPx
            window.attributes = params
        }
        onDispose {}
    }
}

/** Snackbar that turns translucent with a glass rim when full liquid glass is on. */
@Composable
fun GlassSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
) {
    if (!ThemeConfig.isFullLiquidGlass) {
        Snackbar(data, modifier = modifier)
        return
    }

    val shape = RoundedCornerShape(16.dp)
    Snackbar(
        snackbarData = data,
        modifier = modifier.liquidGlassRim(shape),
        shape = shape,
        containerColor = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.72f),
    )
}
