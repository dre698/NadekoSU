package com.nadekosu.ui.component

import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaPlayer
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File

/**
 * Looping, muted background for the home status card: an MP4 video, or an animated WebP / GIF
 * (animated images need Android 9+). Plays only while the screen is resumed.
 */
@Composable
fun DynamicCardBackground(file: File, modifier: Modifier = Modifier) {
    if (file.extension.equals("mp4", ignoreCase = true)) {
        VideoBackground(file, modifier)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        AnimatedImageBackground(file, modifier)
    }
}

private class LoopingVideo(private val file: File) {
    private var view: TextureView? = null
    private var surface: Surface? = null
    private var player: MediaPlayer? = null
    private var prepared = false
    private var resumed = false
    private var videoWidth = 0
    private var videoHeight = 0

    fun attach(textureView: TextureView) {
        view = textureView
        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                surface = Surface(st)
                open()
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                applyCenterCrop()
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                close()
                surface?.release()
                surface = null
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
        }
    }

    private fun open() {
        close()
        runCatching {
            val mp = MediaPlayer()
            player = mp
            mp.setDataSource(file.absolutePath)
            mp.setSurface(surface)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, w, h ->
                videoWidth = w
                videoHeight = h
                applyCenterCrop()
            }
            mp.setOnPreparedListener {
                prepared = true
                if (resumed) it.start()
            }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
        }.onFailure { close() }
    }

    private fun close() {
        prepared = false
        runCatching { player?.release() }
        player = null
    }

    /** TextureView stretches the video to the view; scale it back so it fills the card cropped. */
    private fun applyCenterCrop() {
        val v = view ?: return
        if (videoWidth <= 0 || videoHeight <= 0 || v.width <= 0 || v.height <= 0) return
        val viewAspect = v.width.toFloat() / v.height
        val videoAspect = videoWidth.toFloat() / videoHeight
        val sx = if (videoAspect > viewAspect) videoAspect / viewAspect else 1f
        val sy = if (videoAspect > viewAspect) 1f else viewAspect / videoAspect
        v.setTransform(Matrix().apply { setScale(sx, sy, v.width / 2f, v.height / 2f) })
    }

    fun resume() {
        resumed = true
        if (prepared) runCatching { player?.start() }
    }

    fun pause() {
        resumed = false
        runCatching { if (player?.isPlaying == true) player?.pause() }
    }

    fun release() {
        close()
        surface?.release()
        surface = null
        view?.surfaceTextureListener = null
        view = null
    }
}

@Composable
private fun VideoBackground(file: File, modifier: Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val video = remember(file) { LoopingVideo(file) }
    DisposableEffect(video, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> video.resume()
                Lifecycle.Event.ON_PAUSE -> video.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            video.release()
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { context -> TextureView(context).also { video.attach(it) } },
    )
}

@RequiresApi(Build.VERSION_CODES.P)
@Composable
private fun AnimatedImageBackground(file: File, modifier: Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val drawable = remember(file) {
        runCatching { ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) }.getOrNull()
    }
    DisposableEffect(drawable, lifecycleOwner) {
        val animated = drawable as? AnimatedImageDrawable
        animated?.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> animated?.start()
                Lifecycle.Event.ON_PAUSE -> animated?.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            animated?.stop()
        }
    }
    if (drawable != null) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                ImageView(context).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageDrawable(drawable)
                }
            },
        )
    }
}
