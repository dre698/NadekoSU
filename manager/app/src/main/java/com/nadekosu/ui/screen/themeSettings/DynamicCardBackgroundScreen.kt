package com.nadekosu.ui.screen.themeSettings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nadekosu.R
import com.nadekosu.data.UiStyle
import com.nadekosu.ui.component.DynamicCardBackground
import com.nadekosu.ui.component.settings.AppBackButton
import com.nadekosu.ui.navigation.LocalNavigator
import com.nadekosu.ui.screen.themeSettings.component.rememberDynamicBackgroundPicker
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.util.DynamicScaleMode
import com.nadekosu.ui.util.HomeDynamicBackgroundStorage
import kotlinx.coroutines.launch

/** Dynamic card background page: live preview, scale mode and the file picker. */
@Composable
fun DynamicCardBackgroundScreen() {
    if (ThemeConfig.uiStyle == UiStyle.MIUIX) {
        MiuixDynamicCardBackgroundScreen()
    } else {
        MaterialDynamicCardBackgroundScreen()
    }
}

@Composable
internal fun dynamicScaleModeLabel(mode: DynamicScaleMode): String = stringResource(
    when (mode) {
        DynamicScaleMode.FIT -> R.string.home_dynamic_bg_fit
        DynamicScaleMode.FILL -> R.string.home_dynamic_bg_fill
        DynamicScaleMode.CUSTOM -> R.string.home_dynamic_bg_custom
    }
)

/** Preview of the card with the chosen file; [empty] is shown while nothing is picked. */
@Composable
internal fun DynamicPreviewBox(shape: Shape, borderColor: Color, empty: @Composable () -> Unit) {
    val file = HomeDynamicBackgroundStorage.file
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(shape)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (file != null) {
            DynamicCardBackground(file = file, modifier = Modifier.matchParentSize())
        } else {
            empty()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialDynamicCardBackgroundScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    remember(context) { HomeDynamicBackgroundStorage.ensureLoaded(context) }
    val pick = rememberDynamicBackgroundPicker()
    val file = HomeDynamicBackgroundStorage.file
    val mode = HomeDynamicBackgroundStorage.scaleMode

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_dynamic_bg_title)) },
                navigationIcon = { AppBackButton(onClick = { navigator.pop() }) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DynamicPreviewBox(
                shape = RoundedCornerShape(28.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(36.dp))
                    Text(
                        stringResource(R.string.home_dynamic_bg_empty),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(R.string.home_dynamic_bg_summary),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        stringResource(R.string.home_dynamic_bg_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(R.string.home_dynamic_bg_summary),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        stringResource(R.string.home_dynamic_bg_scale),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DynamicScaleMode.entries.forEach { entry ->
                            val onClick = { HomeDynamicBackgroundStorage.setScaleMode(context, entry) }
                            if (entry == mode) {
                                FilledTonalButton(onClick = onClick) { Text(dynamicScaleModeLabel(entry)) }
                            } else {
                                OutlinedButton(onClick = onClick) { Text(dynamicScaleModeLabel(entry)) }
                            }
                        }
                    }
                    if (mode == DynamicScaleMode.CUSTOM) {
                        Text(stringResource(R.string.home_dynamic_bg_zoom))
                        Slider(
                            value = HomeDynamicBackgroundStorage.zoom,
                            onValueChange = { HomeDynamicBackgroundStorage.setZoom(context, it) },
                            valueRange = 1f..3f,
                        )
                        Text(stringResource(R.string.home_dynamic_bg_offset_x))
                        Slider(
                            value = HomeDynamicBackgroundStorage.offsetX,
                            onValueChange = { HomeDynamicBackgroundStorage.setOffsetX(context, it) },
                            valueRange = -1f..1f,
                        )
                        Text(stringResource(R.string.home_dynamic_bg_offset_y))
                        Slider(
                            value = HomeDynamicBackgroundStorage.offsetY,
                            onValueChange = { HomeDynamicBackgroundStorage.setOffsetY(context, it) },
                            valueRange = -1f..1f,
                        )
                    }
                    Button(onClick = pick, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            stringResource(R.string.home_dynamic_bg_choose),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    if (file != null) {
                        OutlinedButton(
                            onClick = { scope.launch { HomeDynamicBackgroundStorage.clear(context) } },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(
                                stringResource(R.string.home_dynamic_bg_reset),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.home_dynamic_bg_footnote, HomeDynamicBackgroundStorage.MAX_MB),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
