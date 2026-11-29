package com.nadekosu.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.mutableStateMapOf
import com.nadekosu.data.appPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * The four tabs that can carry a custom bottom bar icon.
 * [key] is persisted in the pref name and in file names, so it must not be renamed.
 */
enum class BottomBarIconSlot(val key: String) {
    Home("home"),
    SuperUser("superuser"),
    Module("module"),
    Settings("settings"),
}

/**
 * Keeps custom bottom bar tab icons in app-private storage.
 * Every pick gets a new file name so image caches never serve a stale icon.
 * [paths] is observable: the bars recompose as soon as an icon is picked or cleared.
 */
object BottomBarIconStorage {
    private const val DIR = "bottom_bar_icons"
    private const val MAX_EDGE = 192

    /** slot key -> absolute path of the custom icon file. */
    val paths = mutableStateMapOf<String, String>()

    @Volatile
    private var loaded = false

    private fun prefKey(slot: BottomBarIconSlot) = "bottom_bar_icon_${slot.key}"

    private fun dir(context: Context) = File(context.filesDir, DIR)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.appPreferences
        BottomBarIconSlot.entries.forEach { slot ->
            val name = prefs.getString(prefKey(slot)) ?: return@forEach
            val file = File(dir(context), name)
            if (file.isFile) paths[slot.key] = file.absolutePath
        }
    }

    /** Decodes, downsizes and stores [uri] for [slot]. Returns false on failure. */
    suspend fun import(context: Context, slot: BottomBarIconSlot, uri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2
                val decoded = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: return@runCatching false

                val scale = MAX_EDGE.toFloat() / maxOf(decoded.width, decoded.height)
                val bitmap = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).roundToInt().coerceAtLeast(1),
                        (decoded.height * scale).roundToInt().coerceAtLeast(1),
                        true
                    )
                } else decoded

                val folder = dir(context).apply { mkdirs() }
                val name = "${slot.key}_${System.currentTimeMillis()}.png"
                val target = File(folder, name)
                target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

                deleteFiles(context, slot, keep = name)
                context.appPreferences.putString(prefKey(slot), name)
                paths[slot.key] = target.absolutePath
                true
            }.getOrDefault(false)
        }

    suspend fun clear(context: Context, slot: BottomBarIconSlot) = withContext(Dispatchers.IO) {
        context.appPreferences.remove(prefKey(slot))
        paths.remove(slot.key)
        deleteFiles(context, slot, keep = null)
    }

    suspend fun clearAll(context: Context) {
        BottomBarIconSlot.entries.forEach { clear(context, it) }
    }

    private fun deleteFiles(context: Context, slot: BottomBarIconSlot, keep: String?) {
        dir(context).listFiles { f -> f.name.startsWith("${slot.key}_") && f.name != keep }
            ?.forEach { runCatching { it.delete() } }
    }
}
