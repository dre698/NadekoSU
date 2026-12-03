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
import androidx.compose.runtime.remember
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

    private const val KEY_CACHE_SIG = "home_card_seed_cache_sig"
    private const val KEY_CACHE_COLOR = "home_card_seed_cache_color"

    private fun currentSource(context: Context): File? =
        HomeDynamicBackgroundStorage.file ?: HomeBannerStorage.fileOf(context, bannerName)

    /** Changes whenever the image is replaced, so the cached color is never used for another image. */
    private fun signature(file: File): String =
        "${file.name}|${file.lastModified()}|${file.length()}"

    /**
     * Reads everything needed for the very first frame, including the cached color, so the
     * theme does not flash the picker color before the image has been decoded.
     */
    fun load(context: Context) {
        if (loaded) return
        val prefs = context.appPreferences
        isDashboard = HomeLayoutStyle.fromValue(prefs.getString(HomeLayoutStyle.PREF_KEY)) ==
            HomeLayoutStyle.DASHBOARD
        bannerName = prefs.getString(HomeLayoutStyle.BANNER_PREF_KEY)
        ThemeConfig.isUseHomeCardSeedColor = prefs.getBoolean("use_home_card_seed_color", false)
        HomeDynamicBackgroundStorage.ensureLoaded(context)
        currentSource(context)?.let { source ->
            if (prefs.getString(KEY_CACHE_SIG) == signature(source)) {
                color = prefs.getInt(KEY_CACHE_COLOR, 0)
            }
        }
        loaded = true
    }

    suspend fun refresh(context: Context) {
        val source = currentSource(context)
        if (source == null) {
            color = 0
            return
        }
        val prefs = context.appPreferences
        val sig = signature(source)
        // Cache hit: same image as last time, nothing to decode
        if (color != 0 && prefs.getString(KEY_CACHE_SIG) == sig) return
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = decodeSmall(source) ?: return@runCatching 0
                bitmap.extractSeedColor()
            }.getOrDefault(0)
        }
        color = result
        if (result != 0) {
            prefs.putString(KEY_CACHE_SIG, sig)
            prefs.putInt(KEY_CACHE_COLOR, result)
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
    // Synchronous on purpose: the cached color must be ready before the first color scheme is built
    remember(context) { HomeCardSeedColor.load(context) }
    val loaded = HomeCardSeedColor.loaded
    val enabled = ThemeConfig.isUseHomeCardSeedColor
    val banner = HomeCardSeedColor.bannerName
    val dynamic = HomeDynamicBackgroundStorage.file
    LaunchedEffect(loaded, enabled, banner, dynamic) {
        if (!loaded || !enabled) return@LaunchedEffect
        HomeCardSeedColor.refresh(context)
    }
}
