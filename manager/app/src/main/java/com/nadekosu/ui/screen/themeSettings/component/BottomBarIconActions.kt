package com.nadekosu.ui.screen.themeSettings.component

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.nadekosu.R
import com.nadekosu.ui.component.iconSlot
import com.nadekosu.ui.screen.BottomBarDestination
import com.nadekosu.ui.util.BottomBarIconSlot
import com.nadekosu.ui.util.BottomBarIconStorage
import kotlinx.coroutines.launch

internal class BottomBarIconRow(
    val slot: BottomBarIconSlot,
    @param:StringRes val label: Int,
    val fallback: ImageVector,
)

internal val bottomBarIconRows: List<BottomBarIconRow> =
    BottomBarDestination.entries.map { BottomBarIconRow(it.iconSlot, it.label, it.iconSelected) }

internal class BottomBarIconActions(
    val pick: (BottomBarIconSlot) -> Unit,
    val clear: (BottomBarIconSlot) -> Unit,
)

@Composable
internal fun rememberBottomBarIconActions(): BottomBarIconActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<BottomBarIconSlot?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val slot = pending
        pending = null
        if (uri != null && slot != null) {
            scope.launch {
                if (!BottomBarIconStorage.import(context, slot, uri)) {
                    Toast.makeText(context, R.string.home_banner_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    return remember(context, scope, picker) {
        BottomBarIconActions(
            pick = { slot ->
                pending = slot
                picker.launch("image/*")
            },
            clear = { slot -> scope.launch { BottomBarIconStorage.clear(context, slot) } },
        )
    }
}
