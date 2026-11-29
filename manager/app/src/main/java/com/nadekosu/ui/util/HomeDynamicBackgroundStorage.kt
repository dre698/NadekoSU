package com.nadekosu.ui.util

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nadekosu.data.appPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Keeps the dynamic home card background (MP4, animated WebP or GIF) in app-private storage.
 * Every pick gets a new file name. [file] is observable, so the home card updates right away.
 */
object HomeDynamicBackgroundStorage {
    private const val DIR = "home_dynamic_bg"
    private const val PREF_KEY = "home_dynamic_bg_file"
    private const val MAX_BYTES = 64L * 1024 * 1024

    var file: File? by mutableStateOf(null)
        private set

    @Volatile
    private var loaded = false

    private fun dir(context: Context) = File(context.filesDir, DIR)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val name = context.appPreferences.getString(PREF_KEY) ?: return
        file = File(dir(context), name).takeIf { it.isFile }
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
