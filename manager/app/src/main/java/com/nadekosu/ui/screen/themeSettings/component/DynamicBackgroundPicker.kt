package com.nadekosu.ui.screen.themeSettings.component

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.nadekosu.R
import com.nadekosu.ui.util.HomeDynamicBackgroundStorage
import kotlinx.coroutines.launch

/** Returns a function that opens the file picker for an MP4 / animated WebP / GIF and saves it. */
@Composable
internal fun rememberDynamicBackgroundPicker(): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                if (!HomeDynamicBackgroundStorage.import(context, uri)) {
                    Toast.makeText(context, R.string.home_banner_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    return remember(picker) {
        { picker.launch(arrayOf("video/mp4", "image/webp", "image/gif")) }
    }
}
