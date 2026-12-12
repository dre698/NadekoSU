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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/**
 * A popup in its own full screen window, so its coordinates line up with the page behind it,
 * with the same refraction as the floating bottom bar. [modifier] places and sizes the glass.
 */
@Composable
fun GlassPopup(
    show: Boolean,
    onDismissRequest: () -> Unit,
    alignment: Alignment,
    modifier: Modifier = Modifier,
    corner: Dp = 32.dp,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!show) return
    val backdrop = LocalBlurState.current ?: return
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.apply {
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                setDimAmount(0f)
                // Without this the dialog window paints an opaque strip over the navigation area
                @Suppress("DEPRECATION")
                navigationBarColor = android.graphics.Color.TRANSPARENT
                isNavigationBarContrastEnforced = false
            }
        }
        val highlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = -45f)
        val surface = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f)
        val shape = RoundedCornerShape(corner)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.15f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                )
        ) {
            Column(
                modifier = Modifier
                    .align(alignment)
                    .then(modifier)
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
                content = content,
            )
        }
    }
}
