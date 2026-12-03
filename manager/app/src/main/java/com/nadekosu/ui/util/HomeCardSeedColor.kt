package com.nadekosu.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nadekosu.data.HomeLayoutStyle
import com.nadekosu.data.appPreferences
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.theme.extractSeedColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Seed color taken from the home card image: the dynamic background if one is set,
 * otherwise the banner. Only used while Dashboard UI is active and the option is on.
 */
object HomeCardSeedColor {
    var color by mutableIntStateOf(0)
        private set
    var bannerName: String? by mutableStateOf(null)
    var isDashboard by mutableStateOf(false)
    var loaded by mutableStateOf(false)
        private set

    /** True when there is a banner or dynamic background to take the color from. */
    fun hasSource(): Boolean = bannerName != null || HomeDynamicBackgroundStorage.file != null

    /** True while the theme follows the home card, so the manual color options are hidden. */
    fun isFollowing(): Boolean = ThemeConfig.isUseHomeCardSeedColor && isDashboard && hasSource()

    /** 0 when the theme should not follow the home card. Reads snapshot state, safe in composition. */
    fun activeSeed(): Int =
        if (ThemeConfig.isUseHomeCardSeedColor && isDashboard && color != 0) color else 0

    fun load(context: Context) {
        val prefs = context.appPreferences
        isDashboard = HomeLayoutStyle.fromValue(prefs.getString(HomeLayoutStyle.PREF_KEY)) ==
            HomeLayoutStyle.DASHBOARD
        bannerName = prefs.getString(HomeLayoutStyle.BANNER_PREF_KEY)
        ThemeConfig.isUseHomeCardSeedColor = prefs.getBoolean("use_home_card_seed_color", false)
        HomeDynamicBackgroundStorage.ensureLoaded(context)
        loaded = true
    }

    suspend fun refresh(context: Context) {
        val source = HomeDynamicBackgroundStorage.file
            ?: HomeBannerStorage.fileOf(context, bannerName)
        color = if (source == null) 0 else withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = decodeSmall(source) ?: return@runCatching 0
                bitmap.extractSeedColor()
            }.getOrDefault(0)
        }
    }

    private fun decodeSmall(file: File): Bitmap? {
        val ext = file.extension.lowercase()
        if (ext == "mp4") {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(file.absolutePath)
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                runCatching { retriever.release() }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val edge = maxOf(info.size.width, info.size.height)
                if (edge > 512) decoder.setTargetSampleSize(edge / 512)
            }
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = 4 }
        )
    }
}

/** Loads the inputs once and recomputes the seed whenever the banner or dynamic background changes. */
@Composable
fun HomeCardSeedColorEffect(context: Context) {
    LaunchedEffect(Unit) { HomeCardSeedColor.load(context) }
    val loaded = HomeCardSeedColor.loaded
    val enabled = ThemeConfig.isUseHomeCardSeedColor
    val banner = HomeCardSeedColor.bannerName
    val dynamic = HomeDynamicBackgroundStorage.file
    LaunchedEffect(loaded, enabled, banner, dynamic) {
        if (!loaded || !enabled) return@LaunchedEffect
        HomeCardSeedColor.refresh(context)
    }
}
