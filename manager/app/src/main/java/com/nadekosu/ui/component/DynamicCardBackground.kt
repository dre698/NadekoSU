package com.nadekosu.ui.component

import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.os.Build
import android.view.View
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.nadekosu.ui.util.DynamicScaleMode
import com.nadekosu.ui.util.HomeDynamicBackgroundStorage
import java.io.File

/**
 * Looping, muted background for the home status card: an MP4 video, or an animated WebP / GIF
 * (animated images need Android 9+). Plays only while the screen is resumed.
 */
@Composable
fun DynamicCardBackground(file: File, modifier: Modifier = Modifier) {
    val mode = HomeDynamicBackgroundStorage.scaleMode
    val zoom = HomeDynamicBackgroundStorage.zoom
    val offsetX = HomeDynamicBackgroundStorage.offsetX
    val offsetY = HomeDynamicBackgroundStorage.offsetY
    if (file.extension.equals("mp4", ignoreCase = true)) {
        VideoBackground(file, mode, zoom, offsetX, offsetY, modifier)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        AnimatedImageBackground(file, mode, zoom, offsetX, offsetY, modifier)
    }
}

private class LoopingVideo(private val file: File) {
    private var view: TextureView? = null
    private var player: ExoPlayer? = null
    private var videoWidth = 0
    private var videoHeight = 0
    private var resumed = false
    private var mode = DynamicScaleMode.FILL
    private var zoom = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    private val layoutListener =
        View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applyTransform() }

    fun setScale(mode: DynamicScaleMode, zoom: Float, offsetX: Float, offsetY: Float) {
        this.mode = mode
        this.zoom = zoom
        this.offsetX = offsetX
        this.offsetY = offsetY
        applyTransform()
    }

    fun attach(context: Context, textureView: TextureView) {
        view = textureView
        textureView.addOnLayoutChangeListener(layoutListener)
        player = ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            // Muted background: skip decoding the audio track entirely.
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                    applyTransform()
                }
            })
            setVideoTextureView(textureView)
            playWhenReady = resumed
            prepare()
        }
    }

    /** TextureView stretches the video to the view, so rebuild the aspect ratio per scale mode. */
    private fun applyTransform() {
        val v = view ?: return
        if (videoWidth <= 0 || videoHeight <= 0 || v.width <= 0 || v.height <= 0) return
        val viewAspect = v.width.toFloat() / v.height
        val videoAspect = videoWidth.toFloat() / videoHeight
        val wider = videoAspect > viewAspect
        val fillSx = if (wider) videoAspect / viewAspect else 1f
        val fillSy = if (wider) 1f else viewAspect / videoAspect
        val matrix = Matrix()
        val cx = v.width / 2f
        val cy = v.height / 2f
        when (mode) {
            DynamicScaleMode.FIT -> {
                val sx = if (wider) 1f else videoAspect / viewAspect
                val sy = if (wider) viewAspect / videoAspect else 1f
                matrix.setScale(sx, sy, cx, cy)
            }
            DynamicScaleMode.FILL -> matrix.setScale(fillSx, fillSy, cx, cy)
            DynamicScaleMode.CUSTOM -> {
                val sx = fillSx * zoom
                val sy = fillSy * zoom
                matrix.setScale(sx, sy, cx, cy)
                val overflowX = maxOf(0f, (v.width * sx - v.width) / 2f)
                val overflowY = maxOf(0f, (v.height * sy - v.height) / 2f)
                matrix.postTranslate(-offsetX * overflowX, -offsetY * overflowY)
            }
        }
        v.setTransform(matrix)
    }

    fun resume() {
        resumed = true
        player?.playWhenReady = true
    }

    fun pause() {
        resumed = false
        player?.playWhenReady = false
    }

    fun release() {
        view?.let {
            it.removeOnLayoutChangeListener(layoutListener)
            player?.clearVideoTextureView(it)
        }
        player?.release()
        player = null
        view = null
    }
}

@Composable
private fun VideoBackground(
    file: File,
    mode: DynamicScaleMode,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    modifier: Modifier,
) {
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
        factory = { context -> TextureView(context).also { video.attach(context, it) } },
        update = { video.setScale(mode, zoom, offsetX, offsetY) },
    )
}

@RequiresApi(Build.VERSION_CODES.P)
@Composable
private fun AnimatedImageBackground(
    file: File,
    mode: DynamicScaleMode,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    modifier: Modifier,
) {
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
                ImageView(context).apply { setImageDrawable(drawable) }
            },
            update = { image ->
                image.scaleType = if (mode == DynamicScaleMode.FIT) {
                    ImageView.ScaleType.FIT_CENTER
                } else {
                    ImageView.ScaleType.CENTER_CROP
                }
                val z = if (mode == DynamicScaleMode.CUSTOM) zoom else 1f
                image.scaleX = z
                image.scaleY = z
                image.post {
                    image.translationX = -offsetX * maxOf(0f, (image.width * z - image.width) / 2f)
                    image.translationY = -offsetY * maxOf(0f, (image.height * z - image.height) / 2f)
                    if (mode != DynamicScaleMode.CUSTOM) {
                        image.translationX = 0f
                        image.translationY = 0f
                    }
                }
            },
        )
    }
}
