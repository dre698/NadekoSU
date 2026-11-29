package com.nadekosu.ui.screen.themeSettings.component

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.nadekosu.R
import com.nadekosu.ui.screen.themeSettings.createBackgroundCropOutputUri
import com.nadekosu.ui.screen.themeSettings.crop.BackgroundCropActivity
import com.nadekosu.ui.util.HomeBannerStorage
import com.nadekosu.ui.viewmodel.HomeViewModel
import com.yalantis.ucrop.UCrop

/** Returns a function that opens the image picker, then the crop screen, then saves the home banner. */
@Composable
internal fun rememberHomeBannerPicker(homeViewModel: HomeViewModel): () -> Unit {
    val context = LocalContext.current
    val cropLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.let { UCrop.getOutput(it) }?.let { cropped ->
                homeViewModel.handleHomeBannerPicked(context, cropped) { ok ->
                    if (!ok) {
                        Toast.makeText(context, R.string.home_banner_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else if (result.resultCode == UCrop.RESULT_ERROR) {
            Toast.makeText(context, R.string.home_banner_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { source ->
            val aspect = HomeBannerStorage.aspect
            val maxWidth = HomeBannerStorage.CROP_MAX_WIDTH
            val intent = Intent(context, BackgroundCropActivity::class.java).apply {
                putExtra(UCrop.EXTRA_INPUT_URI, source)
                putExtra(UCrop.EXTRA_OUTPUT_URI, createBackgroundCropOutputUri(context, "home_banner_crop"))
                putExtra(UCrop.EXTRA_ASPECT_RATIO_X, aspect)
                putExtra(UCrop.EXTRA_ASPECT_RATIO_Y, 1f)
                putExtra(UCrop.EXTRA_MAX_SIZE_X, maxWidth)
                putExtra(UCrop.EXTRA_MAX_SIZE_Y, (maxWidth / aspect).toInt())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            cropLauncher.launch(intent)
        }
    }
    return remember(picker) { { picker.launch("image/*") } }
}
