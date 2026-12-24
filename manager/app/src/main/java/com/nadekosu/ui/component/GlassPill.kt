package com.nadekosu.ui.component

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nadekosu.ui.component.liquid.lens
import com.nadekosu.ui.component.liquid.vibrancy
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.util.LocalBlurState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * True only inside a top bar. A pill drawn inside the recorded page content would sample itself,
 * so nothing outside a bar may use the glass.
 */
val LocalInTopBar = compositionLocalOf { false }

@Composable
fun topBarPillsActive(): Boolean =
    ThemeConfig.isEnableBlur && ThemeConfig.topBarLiquidGlass &&
        LocalBlurState.current != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** One glass pill for one part of a top bar, refracting like the floating bottom bar. */
@Composable
fun Modifier.glassPill(
    always: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
): Modifier {
    if (!LocalInTopBar.current || !topBarPillsActive()) return this
    val backdrop = LocalBlurState.current ?: return this
    val scroll = LocalTopBarScroll.current
    val amount by animateFloatAsState(
        targetValue = if (always || scroll == null || scroll.scrolled) 1f else 0f,
        label = "glassPill",
    )
    val highlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = -45f)
    // Empty slots (no back button, no actions) must not draw a zero-sized layer
    var visible by remember { mutableStateOf(false) }
    val measured = this.onSizeChanged { visible = it.width > 0 && it.height > 0 }
    if (!visible || amount <= 0.01f) return measured

    val surface = tint.copy(alpha = 0.5f * ThemeConfig.topBarAlpha * amount)
    return measured.drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            padding = maxOf(padding, 40.dp.toPx())
            vibrancy()
            blur(4.dp.toPx() * amount, 4.dp.toPx() * amount)
            val refraction = minOf(24.dp.toPx(), size.minDimension / 2f) * amount
            lens(refractionHeight = refraction, refractionAmount = refraction)
        },
        highlight = { highlight.value.copy(alpha = 0.75f * amount) },
        onDrawSurface = { drawRect(surface) },
    )
}

/**
 * The Miuix bars only take a title string, so once content is underneath the built-in title is
 * blanked and redrawn in its own pill at the collapsed position.
 */
@Composable
fun MiuixPillTitle(title: String, small: Boolean = false, bar: @Composable (String) -> Unit) {
    val show = topBarPillsActive() && LocalTopBarScroll.current?.scrolled == true
    Box {
        bar(if (show) "" else title)
        if (show) {
            // Same insets and title centre as the Miuix bar, so the title does not move with the pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                    .height(
                        if (small) TopAppBarDefaults.SmallTopAppBarCenterHeight
                        else TopAppBarDefaults.CollapsedHeight
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .widthIn(max = 200.dp)
                        .glassPill(tint = MiuixTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        fontSize = MiuixTheme.textStyles.title3.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
