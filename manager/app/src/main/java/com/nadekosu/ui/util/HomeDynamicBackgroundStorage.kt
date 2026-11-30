package com.nadekosu.ui.util

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nadekosu.data.appPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class DynamicScaleMode { FIT, FILL, CUSTOM }

/**
 * Keeps the dynamic home card background (MP4, animated WebP or GIF) in app-private storage.
 * Every pick gets a new file name. [file] is observable, so the home card updates right away.
 */
object HomeDynamicBackgroundStorage {
    private const val DIR = "home_dynamic_bg"
    private const val PREF_KEY = "home_dynamic_bg_file"
    private const val KEY_SCALE = "home_dynamic_bg_scale"
    private const val KEY_ZOOM = "home_dynamic_bg_zoom"
    private const val KEY_OFFSET_X = "home_dynamic_bg_offset_x"
    private const val KEY_OFFSET_Y = "home_dynamic_bg_offset_y"
    const val MAX_MB = 300
    private const val MAX_BYTES = MAX_MB * 1024L * 1024L

    var file: File? by mutableStateOf(null)
        private set

    var scaleMode: DynamicScaleMode by mutableStateOf(DynamicScaleMode.FILL)
        private set
    var zoom by mutableFloatStateOf(1f)
        private set
    var offsetX by mutableFloatStateOf(0f)
        private set
    var offsetY by mutableFloatStateOf(0f)
        private set

    @Volatile
    private var loaded = false

    private fun dir(context: Context) = File(context.filesDir, DIR)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.appPreferences
        scaleMode = runCatching { DynamicScaleMode.valueOf(prefs.getString(KEY_SCALE) ?: "") }
            .getOrDefault(DynamicScaleMode.FILL)
        zoom = prefs.getFloat(KEY_ZOOM, 1f).coerceIn(1f, 3f)
        offsetX = prefs.getFloat(KEY_OFFSET_X, 0f).coerceIn(-1f, 1f)
        offsetY = prefs.getFloat(KEY_OFFSET_Y, 0f).coerceIn(-1f, 1f)
        val name = prefs.getString(PREF_KEY) ?: return
        file = File(dir(context), name).takeIf { it.isFile }
    }

    fun setScaleMode(context: Context, mode: DynamicScaleMode) {
        scaleMode = mode
        context.appPreferences.putString(KEY_SCALE, mode.name)
    }

    fun setZoom(context: Context, value: Float) {
        zoom = value.coerceIn(1f, 3f)
        context.appPreferences.putFloat(KEY_ZOOM, zoom)
    }

    fun setOffsetX(context: Context, value: Float) {
        offsetX = value.coerceIn(-1f, 1f)
        context.appPreferences.putFloat(KEY_OFFSET_X, offsetX)
    }

    fun setOffsetY(context: Context, value: Float) {
        offsetY = value.coerceIn(-1f, 1f)
        context.appPreferences.putFloat(KEY_OFFSET_Y, offsetY)
    }

    private fun extensionFor(mime: String?): String? = when {
        mime == null -> null
        mime == "image/webp" -> "webp"
        mime == "image/gif" -> "gif"
        mime.startsWith("video/") -> "mp4"
        else -> null
    }

    /** Copies [uri] into private storage. Returns false for unsupported or oversized files. */
    suspend fun import(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val ext = extensionFor(resolver.getType(uri)) ?: return@runCatching false
            val folder = dir(context).apply { mkdirs() }
            val name = "dyn_${System.currentTimeMillis()}.$ext"
            val target = File(folder, name)

            var total = 0L
            val copied = resolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BYTES) return@use false
                        out.write(buffer, 0, read)
                    }
                    true
                }
            } ?: false
            if (!copied) {
                target.delete()
                return@runCatching false
            }

            val old = file
            context.appPreferences.putString(PREF_KEY, name)
            file = target
            if (old != null && old != target) runCatching { old.delete() }
            true
        }.getOrDefault(false)
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        context.appPreferences.remove(PREF_KEY)
        file = null
        dir(context).listFiles()?.forEach { runCatching { it.delete() } }
    }
}
