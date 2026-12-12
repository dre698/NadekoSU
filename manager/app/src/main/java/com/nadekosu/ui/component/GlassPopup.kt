package com.nadekosu.ui.component

import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.core.view.WindowCompat
import com.nadekosu.ui.component.miuix.miuixCardColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.nadekosu.ui.component.liquid.lens
import com.nadekosu.ui.component.liquid.vibrancy
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.util.LocalBlurState
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Popups fall back to the stock Miuix components whenever this is false. */
@Composable
fun popupGlassActive(): Boolean =
    ThemeConfig.popupLiquidGlass && LocalBlurState.current != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** True inside [GlassPopup] content, so inner cards and buttons can turn translucent too. */
val LocalInGlassPopup = compositionLocalOf { false }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * A popup in its own full screen window, so its coordinates line up with the page behind it,
 * with the same refraction as the floating bottom bar. [modifier] places and sizes the glass.
 *
 * The window stays alive until the exit animation has finished, so [show] going false plays the
 * same fade and slide in reverse instead of cutting the popup away.
 */
@Composable
fun GlassPopup(
    show: Boolean,
    onDismissRequest: () -> Unit,
    alignment: Alignment,
    modifier: Modifier = Modifier,
    corner: Dp = 32.dp,
    contentPadding: Dp = 20.dp,
    scrimAlpha: Float = 0.4f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalBlurState.current
    val activity = LocalContext.current.findActivity()
    val progress = remember { Animatable(0f) }
    var inComposition by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) {
            inComposition = true
            progress.animateTo(
                1f,
                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            )
        } else if (inComposition) {
            progress.animateTo(0f, tween(durationMillis = 180, easing = FastOutLinearInEasing))
            inComposition = false
        }
    }
    if (!inComposition || backdrop == null) return
    val fromBottom = alignment == Alignment.BottomCenter ||
        alignment == Alignment.BottomStart || alignment == Alignment.BottomEnd

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.apply {
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                setDimAmount(0f)
                // The dialog theme still ships its own window background (often a translucent
                // grey/white fill). Left in place it paints across the whole window - including
                // the status/navigation bar insets, since decorFitsSystemWindows is false here -
                // which is what made both bars look solid and washed the page colour out behind
                // them. Clearing it lets only our own scrim + glass draw anything.
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                // The dialog theme paints both bars itself unless told otherwise; the scrim
                // below dims them together with the page, like the stock dialogs.
                @Suppress("DEPRECATION")
                statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    isStatusBarContrastEnforced = false
                    isNavigationBarContrastEnforced = false
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    @Suppress("DEPRECATION")
                    navigationBarDividerColor = android.graphics.Color.TRANSPARENT
                    val params = attributes
                    params.layoutInDisplayCutoutMode =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        } else {
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                    attributes = params
                }
                // Keep the status and navigation icons readable the way the page has them
                val host = activity?.window
                if (host != null) {
                    val from = WindowCompat.getInsetsController(host, host.decorView)
                    val to = WindowCompat.getInsetsController(this, view)
                    to.isAppearanceLightStatusBars = from.isAppearanceLightStatusBars
                    to.isAppearanceLightNavigationBars = from.isAppearanceLightNavigationBars
                }
            }
        }
        val highlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = -45f)
        val surface = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f)
        val shape = RoundedCornerShape(corner)
        val slide = with(androidx.compose.ui.platform.LocalDensity.current) { 36.dp.toPx() }
        Box(
            Modifier
                .fillMaxSize()
                .drawScrim(scrimAlpha) { progress.value.coerceIn(0f, 1f) }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = show,
                    onClick = onDismissRequest,
                )
        ) {
            Column(
                modifier = Modifier
                    .align(alignment)
                    .then(modifier)
                    // The whole glass moves as one unit, so it is the outermost modifier
                    .graphicsLayer {
                        val p = progress.value
                        val fraction = p.coerceIn(0f, 1f)
                        alpha = fraction
                        val scale = (if (fromBottom) 0.94f else 0.82f) + (if (fromBottom) 0.06f else 0.18f) * p
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = if (fromBottom) TransformOrigin(0.5f, 1f) else TransformOrigin(1f, 0f)
                        if (fromBottom) translationY = (1f - p) * slide
                    }
                    .dropShadow(shape, Shadow(radius = 10.dp, color = Color.Black, alpha = 0.2f))
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = {
                            padding = maxOf(padding, 40.dp.toPx())
                            vibrancy()
                            blur(4.dp.toPx(), 4.dp.toPx())
                            lens(refractionHeight = 24.dp.toPx(), refractionAmount = 24.dp.toPx())
                        },
                        highlight = { highlight.value.copy(alpha = 0.75f) },
                        onDrawSurface = { drawRect(surface) },
                    )
                    // Taps on the glass must not reach the scrim
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(contentPadding),
            ) {
                CompositionLocalProvider(LocalInGlassPopup provides true) { content() }
            }
        }
    }
}

private fun Modifier.drawScrim(maxAlpha: Float, fraction: () -> Float): Modifier =
    drawBehind { drawRect(Color.Black.copy(alpha = maxAlpha * fraction())) }

/** A glass sheet resting above the bottom edge, with a centered [title]. */
@Composable
fun GlassSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassPopup(
        show = show,
        onDismissRequest = onDismissRequest,
        alignment = Alignment.BottomCenter,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(8.dp)
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        contentPadding = 16.dp,
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        )
        Column(
            Modifier
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            content = content,
        )
    }
}

/** Card inside a popup: see-through while it sits on glass, the page card colour otherwise. */
@Composable
fun PopupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = if (LocalInGlassPopup.current) {
        CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.07f),
            contentColor = MiuixTheme.colorScheme.onSurface,
        )
    } else {
        miuixCardColors()
    }
    Card(modifier = modifier, colors = colors, content = content)
}

/** Text button that turns translucent on glass; the plain Miuix one elsewhere. */
@Composable
fun PopupTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    val scheme = MiuixTheme.colorScheme
    val colors = when {
        LocalInGlassPopup.current && primary -> ButtonDefaults.textButtonColors(
            color = scheme.primary.copy(alpha = 0.75f),
            textColor = scheme.onPrimary,
        )
        LocalInGlassPopup.current -> ButtonDefaults.textButtonColors(
            color = scheme.onSurface.copy(alpha = 0.12f),
            textColor = scheme.onSurface,
        )
        primary -> ButtonDefaults.textButtonColorsPrimary()
        else -> ButtonDefaults.textButtonColors()
    }
    TextButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled, colors = colors)
}
