package com.nadekosu.ui.component.miuix

import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animate
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import com.nadekosu.ui.component.glassPill
import com.nadekosu.ui.component.PopupTextButton
import com.nadekosu.ui.component.LocalInTopBar
import com.nadekosu.ui.component.topBarPillsActive
import com.nadekosu.ui.component.MiuixPillTitle
import com.nadekosu.ui.component.SyncTopBarWithList
import com.nadekosu.ui.component.TopBarScope
import android.os.Build
import com.nadekosu.ui.theme.blurEffect
import com.nadekosu.ui.theme.blurSource
import com.nadekosu.ui.util.LocalBlurState
import com.nadekosu.ui.component.rememberTopBarAutoHide
import com.nadekosu.ui.component.topBarAutoHide
import androidx.compose.foundation.background
import androidx.compose.material3.SnackbarData
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.MiuixIcons
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nadekosu.R
import com.nadekosu.ui.component.SwipeableSnackbarHost
import com.nadekosu.ui.navigation.LocalNavigator
import com.nadekosu.ui.theme.NadekoMiuixTheme
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.util.LocalSnackbarHost
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost
import top.yukonga.miuix.kmp.utils.overScrollVertical

/** Page background for Miuix pages: see-through over a custom background, plain otherwise. */
@Composable
fun miuixPageColor(): Color =
    if (ThemeConfig.customBackgroundUri != null) Color.Transparent else MiuixTheme.colorScheme.surface

/** Back arrow for the navigation slot of a Miuix top bar. */
@Composable
fun MiuixBackButton(onClick: (() -> Unit)? = null) {
    val navigator = LocalNavigator.current
    val layoutDirection = LocalLayoutDirection.current
    // No extra start padding: the top bar already insets its navigation slot, and the other
    // Miuix pages (theme settings, KernelSU) sit at that same spot.
    IconButton(
        onClick = onClick ?: { navigator.pop() },
    ) {
        Icon(
            modifier = Modifier.graphicsLayer {
                if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
            },
            imageVector = MiuixIcons.Back,
            contentDescription = stringResource(R.string.back),
            tint = MiuixTheme.colorScheme.onBackground,
        )
    }
}

/** Icon button for the actions slot of a Miuix top bar. */
@Composable
fun MiuixBarAction(
    icon: ImageVector,
    contentDescription: String?,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    IconButton(
        modifier = modifier,
        enabled = enabled,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) MiuixTheme.colorScheme.onBackground
            else MiuixTheme.colorScheme.disabledOnSecondaryVariant,
        )
    }
}

/**
 * Standard Miuix page: themed, with a collapsing large title (or a small one), a back button when
 * [showBack] is set, and a scrolling [LazyColumn] body. Use [MiuixPageScaffold] for custom bodies.
 */
@Composable
fun MiuixListPage(
    title: String,
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
    onBack: (() -> Unit)? = null,
    smallTitle: Boolean = false,
    subtitle: String = "",
    bottomPadding: Dp = 0.dp,
    listState: LazyListState = rememberLazyListState(),
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    isRefreshing: Boolean? = null,
    onRefresh: () -> Unit = {},
    overlay: @Composable () -> Unit = {},
    pinnedHeader: (@Composable () -> Unit)? = null,
    /** Keeps the list under the bar's edge, for pages that scroll themselves and never collapse it. */
    clipBelowBar: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    MiuixPageScaffold(
        title = title,
        modifier = modifier,
        showBack = showBack,
        onBack = onBack,
        smallTitle = smallTitle,
        subtitle = subtitle,
        bottomPadding = bottomPadding,
        navigationIcon = navigationIcon,
        actions = actions,
        floatingActionButton = floatingActionButton,
        overlay = overlay,
        topBarBottom = pinnedHeader,
        listState = listState,
        collapseWithList = clipBelowBar,
    ) { innerPadding, scrollBehavior ->
        val topInset = innerPadding.calculateTopPadding()
        val padding = PaddingValues(
            top = if (clipBelowBar) 12.dp else topInset + 12.dp,
            bottom = innerPadding.calculateBottomPadding() + bottomPadding + 12.dp,
        )
        val list = @Composable {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = if (clipBelowBar) topInset else 0.dp)
                    .clipToBounds()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = padding,
                content = content,
            )
        }
        if (isRefreshing != null) {
            PullToRefresh(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                pullToRefreshState = rememberPullToRefreshState(),
                contentPadding = PaddingValues(top = topInset),
                topAppBarScrollBehavior = scrollBehavior,
            ) { list() }
        } else {
            list()
        }
    }
}

/** Themed Miuix page frame with top bar, snackbar and popup host; the body is up to the caller. */
@Composable
fun MiuixPageScaffold(
    title: String,
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
    onBack: (() -> Unit)? = null,
    smallTitle: Boolean = false,
    subtitle: String = "",
    bottomPadding: Dp = 0.dp,
    snackbarBottomPadding: Dp = bottomPadding,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    overlay: @Composable () -> Unit = {},
    topBarBottom: (@Composable () -> Unit)? = null,
    listState: LazyListState? = null,
    /** Also collapse the bar when the list is scrolled from code, which sends no nested scroll. */
    collapseWithList: Boolean = false,
    content: @Composable (PaddingValues, ScrollBehavior) -> Unit,
) {
    NadekoMiuixTheme {
        val scrollBehavior = MiuixScrollBehavior()
        val color = miuixPageColor()
        val navigation: @Composable () -> Unit = navigationIcon ?: {
            if (showBack) MiuixBackButton(onBack)
        }
        val autoHide = rememberTopBarAutoHide()
        // A list that kept its position through a UI style switch must not start with an open bar
        if (listState != null) SyncTopBarWithList(scrollBehavior.state, listState, autoHide)
        if (collapseWithList && listState != null) {
            LaunchedEffect(listState) {
                snapshotFlow { listState.canScrollBackward }.collect { scrolled ->
                    val state = scrollBehavior.state
                    val limit = state.heightOffsetLimit
                    // The limit is -Float.MAX_VALUE until measured, and 0 for a small bar
                    if (scrolled && limit < 0f && limit > -Float.MAX_VALUE) {
                        autoHide.seedScrolled()
                        animate(state.heightOffset, limit) { value, _ -> state.heightOffset = value }
                    }
                }
            }
        }
        val blur = ThemeConfig.isEnableBlur && LocalBlurState.current != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val barColor = if (blur) {
            Color.Transparent
        } else {
            color.copy(alpha = color.alpha * ThemeConfig.topBarAlpha)
        }
        val blurTint = MiuixTheme.colorScheme.surface
        Scaffold(
            modifier = modifier.nestedScroll(autoHide),
            topBar = {
                TopBarScope(autoHide) {
                  // The background sits on the column so the bar and pinned header share it
                  Column(
                      Modifier
                          .topBarAutoHide(autoHide)
                          .background(barColor)
                          .blurEffect(blurTint, pills = true)
                  ) {
                    val pillTint = MiuixTheme.colorScheme.surfaceContainer
                    MiuixPillTitle(title, scrollBehavior, small = smallTitle || ThemeConfig.topBarCompact) { shownTitle, largeTitle ->
                        if (smallTitle || ThemeConfig.topBarCompact) {
                            SmallTopAppBar(
                                title = shownTitle,
                                subtitle = subtitle,
                                color = Color.Transparent,
                                navigationIcon = { Box(Modifier.glassPill(tint = pillTint)) { navigation() } },
                                actions = { Row(Modifier.glassPill(tint = pillTint)) { actions() } },
                                scrollBehavior = scrollBehavior,
                            )
                        } else {
                            TopAppBar(
                                title = shownTitle,
                                largeTitle = largeTitle,
                                subtitle = subtitle,
                                color = Color.Transparent,
                                navigationIcon = { Box(Modifier.glassPill(tint = pillTint)) { navigation() } },
                                actions = { Row(Modifier.glassPill(tint = pillTint)) { actions() } },
                                scrollBehavior = scrollBehavior,
                            )
                        }
                    }
                    topBarBottom?.invoke()
                  }
                }
            },
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            snackbarHost = {
                SwipeableSnackbarHost(
                    modifier = Modifier.padding(bottom = snackbarBottomPadding),
                    hostState = LocalSnackbarHost.current,
                    snackbar = { MiuixSnackbar(it) },
                )
            },
            popupHost = { MiuixPopupHost() },
            containerColor = color,
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            ),
        ) { innerPadding ->
            // The page colour goes into the recording too, or the Material base tints the blur
            Box(Modifier.fillMaxSize().blurSource().background(color)) { content(innerPadding, scrollBehavior) }
            overlay()
        }
    }
}

/** Miuix-styled snackbar, used in place of the Material one on Miuix pages. */
@Composable
fun MiuixSnackbar(data: SnackbarData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = data.visuals.message,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
        )
        data.visuals.actionLabel?.let { label ->
            Text(
                text = label,
                color = MiuixTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { data.performAction() }
                    .padding(8.dp),
            )
        }
    }
}

/** Rounded search box shown at the top of Miuix list pages. */
@Composable
fun MiuixSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    if (LocalInTopBar.current && topBarPillsActive()) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = MiuixTheme.colorScheme.onBackground, fontSize = 16.sp),
            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp),
            decorationBox = { field ->
                Row(
                    modifier = Modifier
                        .glassPill(always = true, tint = MiuixTheme.colorScheme.surfaceContainerHigh)
                        .height(44.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 10.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                    )
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(label, color = MiuixTheme.colorScheme.onSurfaceContainerHigh)
                        }
                        field()
                    }
                }
            },
        )
        return
    }
    InputField(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = {},
        expanded = false,
        onExpandedChange = {},
        label = label,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.padding(start = 12.dp, end = 8.dp),
                tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
            )
        },
    )
}

/** Single-line Miuix text field bound to a [TextFieldState]. */
@Composable
fun MiuixTextInput(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextField(
        state = state,
        label = label,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    )
}

/** Small rounded label, e.g. ROOT / CUSTOM on app rows. */
@Composable
fun MiuixStatusTag(
    label: String,
    backgroundColor: Color = MiuixTheme.colorScheme.secondaryContainer,
    contentColor: Color = MiuixTheme.colorScheme.onSecondaryContainer,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Centered spinner for pages that are still loading. */
@Composable
fun MiuixLoadingBox(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
    }
}

/** Centered icon and message for empty lists. */
@Composable
fun MiuixEmptyState(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = text,
            textAlign = TextAlign.Center,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

/** Round floating action button with a single icon. */
@Composable
fun MiuixIconFab(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
) {
    top.yukonga.miuix.kmp.basic.FloatingActionButton(
        modifier = Modifier.padding(end = 4.dp, bottom = 8.dp),
        onClick = onClick,
        containerColor = MiuixTheme.colorScheme.primary,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MiuixTheme.colorScheme.onPrimary,
        )
    }
}

/** Cancel / confirm button row placed at the bottom of a Miuix dialog. */
@Composable
fun MiuixDialogButtons(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    confirmText: String = stringResource(android.R.string.ok),
    dismissText: String = stringResource(android.R.string.cancel),
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PopupTextButton(
            text = dismissText,
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
        )
        PopupTextButton(
            text = confirmText,
            onClick = onConfirm,
            enabled = confirmEnabled,
            modifier = Modifier.weight(1f),
            primary = true,
        )
    }
}
