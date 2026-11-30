package com.nadekosu.ui.screen.themeSettings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nadekosu.R
import com.nadekosu.ui.navigation.LocalNavigator
import com.nadekosu.ui.screen.themeSettings.component.rememberDynamicBackgroundPicker
import com.nadekosu.ui.theme.NadekoMiuixTheme
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.util.DynamicScaleMode
import com.nadekosu.ui.util.HomeDynamicBackgroundStorage
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost

@Composable
internal fun MiuixDynamicCardBackgroundScreen() {
    NadekoMiuixTheme { MiuixDynamicCardBackgroundContent() }
}

@Composable
private fun MiuixDynamicCardBackgroundContent() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    remember(context) { HomeDynamicBackgroundStorage.ensureLoaded(context) }
    val pick = rememberDynamicBackgroundPicker()
    val file = HomeDynamicBackgroundStorage.file
    val mode = HomeDynamicBackgroundStorage.scaleMode
    val scrollBehavior = MiuixScrollBehavior()
    val hasBackground = ThemeConfig.customBackgroundUri != null
    val surface = MiuixTheme.colorScheme.surface

    Scaffold(
        topBar = {
            TopAppBar(
                color = if (hasBackground) Color.Transparent else surface,
                title = stringResource(R.string.home_dynamic_bg_title),
                navigationIcon = {
                    IconButton(onClick = { navigator.pop() }) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        popupHost = { MiuixPopupHost() },
        containerColor = if (hasBackground) Color.Transparent else surface,
        contentWindowInsets = WindowInsets.systemBars
            .add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DynamicPreviewBox(
                shape = RoundedCornerShape(16.dp),
                borderColor = MiuixTheme.colorScheme.dividerLine,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Text(
                        text = stringResource(R.string.home_dynamic_bg_empty),
                        fontSize = 15.sp,
                    )
                    Text(
                        text = stringResource(R.string.home_dynamic_bg_summary),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_dynamic_bg_title),
                        fontSize = 17.sp,
                    )
                    Text(
                        text = stringResource(R.string.home_dynamic_bg_summary),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Text(
                        text = stringResource(R.string.home_dynamic_bg_scale),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    TabRowWithContour(
                        tabs = DynamicScaleMode.entries.map { dynamicScaleModeLabel(it) },
                        selectedTabIndex = DynamicScaleMode.entries.indexOf(mode),
                        onTabSelected = { index ->
                            HomeDynamicBackgroundStorage.setScaleMode(
                                context,
                                DynamicScaleMode.entries[index]
                            )
                        },
                        colors = TabRowDefaults.tabRowColors(
                            backgroundColor = MiuixTheme.colorScheme.surfaceContainerHighest,
                            selectedBackgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                        ),
                    )
                    if (mode == DynamicScaleMode.CUSTOM) {
                        Text(
                            text = stringResource(R.string.home_dynamic_bg_zoom),
                            fontSize = 13.sp,
                        )
                        Slider(
                            value = HomeDynamicBackgroundStorage.zoom,
                            onValueChange = { HomeDynamicBackgroundStorage.setZoom(context, it) },
                            valueRange = 1f..3f,
                        )
                        Text(
                            text = stringResource(R.string.home_dynamic_bg_offset_x),
                            fontSize = 13.sp,
                        )
                        Slider(
                            value = HomeDynamicBackgroundStorage.offsetX,
                            onValueChange = { HomeDynamicBackgroundStorage.setOffsetX(context, it) },
                            valueRange = -1f..1f,
                        )
                        Text(
                            text = stringResource(R.string.home_dynamic_bg_offset_y),
                            fontSize = 13.sp,
                        )
                        Slider(
                            value = HomeDynamicBackgroundStorage.offsetY,
                            onValueChange = { HomeDynamicBackgroundStorage.setOffsetY(context, it) },
                            valueRange = -1f..1f,
                        )
                    }
                    TextButton(
                        text = stringResource(R.string.home_dynamic_bg_choose),
                        onClick = pick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    if (file != null) {
                        TextButton(
                            text = stringResource(R.string.home_dynamic_bg_reset),
                            onClick = { scope.launch { HomeDynamicBackgroundStorage.clear(context) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_dynamic_bg_footnote, HomeDynamicBackgroundStorage.MAX_MB),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}
