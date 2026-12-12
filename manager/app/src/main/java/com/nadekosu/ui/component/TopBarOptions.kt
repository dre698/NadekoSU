package com.nadekosu.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.nadekosu.R
import com.nadekosu.ui.theme.ThemeConfig
import kotlin.math.roundToInt

/** Tracks scroll direction so the top bar can slide away while scrolling down. */
class TopBarAutoHide : NestedScrollConnection {
    var hidden by mutableStateOf(false)
        private set

    /** True once the list has moved under the bar, i.e. after any large title has collapsed. */
    var scrolled by mutableStateOf(false)
        private set
    private var offset = 0f

    private fun restore(saved: Float) {
        offset = saved
        scrolled = saved > 1f
    }

    companion object {
        /** Keeps the glass in step with a list whose position is restored on back navigation. */
        val Saver = androidx.compose.runtime.saveable.Saver<TopBarAutoHide, Float>(
            save = { it.offset },
            restore = { saved -> TopBarAutoHide().apply { restore(saved) } },
        )
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // Leftover downward scroll means the list is back at its top
        offset = if (available.y > 0f) 0f else (offset - consumed.y).coerceAtLeast(0f)
        scrolled = offset > 1f
        if (consumed.y < -1f) {
            hidden = true
        } else if (consumed.y > 1f || available.y > 1f) {
            hidden = false
        }
        return Offset.Zero
    }
}

/** Lets the bar's glass know whether anything is underneath it. Null on pages that do not track it. */
val LocalTopBarScroll = compositionLocalOf<TopBarAutoHide?> { null }

@Composable
fun TopBarScope(state: TopBarAutoHide, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalTopBarScroll provides state,
        LocalInTopBar provides true,
        content = content,
    )
}

@Composable
fun rememberTopBarAutoHide(): TopBarAutoHide =
    rememberSaveable(saver = TopBarAutoHide.Saver) { TopBarAutoHide() }

/** Shrinks the bar down to the status bar height while hidden. */
@Composable
fun Modifier.topBarAutoHide(state: TopBarAutoHide): Modifier {
    val fraction by animateFloatAsState(
        targetValue = if (ThemeConfig.topBarAutoHide && state.hidden) 1f else 0f,
        label = "topBarAutoHide",
    )
    val statusBarHeight = WindowInsets.statusBars.getTop(LocalDensity.current)
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val floor = minOf(statusBarHeight, placeable.height)
        val height = placeable.height - ((placeable.height - floor) * fraction).roundToInt()
        layout(placeable.width, height) {
            placeable.placeRelativeWithLayer(0, height - placeable.height) { alpha = 1f - fraction }
        }
    }
}

@Composable
fun homeTitle(): String = ThemeConfig.homeTitle.ifBlank { stringResource(R.string.app_name) }

/** A compact bar never collapses, so it needs the pinned behavior. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberMainScrollBehavior(state: TopAppBarState): TopAppBarScrollBehavior =
    if (ThemeConfig.topBarCompact) {
        TopAppBarDefaults.pinnedScrollBehavior(state)
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdaptiveTopAppBar(
    title: @Composable () -> Unit,
    colors: TopAppBarColors,
    windowInsets: WindowInsets,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    compact: Boolean = ThemeConfig.topBarCompact,
) {
    CompositionLocalProvider(LocalInTopBar provides true) {
    val pills = topBarPillsActive()
    val scrolled = LocalTopBarScroll.current?.scrolled != false
    val titleSlot: @Composable () -> Unit = if (pills) {
        {
            Box(
                Modifier
                    .glassPill()
                    .padding(horizontal = if (scrolled) 14.dp else 0.dp, vertical = if (scrolled) 4.dp else 0.dp)
            ) { title() }
        }
    } else {
        title
    }
    val navigationSlot: @Composable () -> Unit = if (pills) {
        { Box(Modifier.glassPill()) { navigationIcon() } }
    } else {
        navigationIcon
    }
    val actionSlot: @Composable RowScope.() -> Unit = if (pills) {
        { Row(Modifier.padding(end = 8.dp).glassPill()) { actions() } }
    } else {
        actions
    }
    if (compact) {
        TopAppBar(
            title = titleSlot,
            modifier = modifier,
            navigationIcon = navigationSlot,
            actions = actionSlot,
            windowInsets = windowInsets,
            colors = colors,
            // No scroll behavior: it would reuse the large bar's collapse offset and clip the title
            scrollBehavior = null,
        )
    } else {
        LargeFlexibleTopAppBar(
            title = titleSlot,
            modifier = modifier,
            navigationIcon = navigationSlot,
            actions = actionSlot,
            windowInsets = windowInsets,
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    }
    }
}
