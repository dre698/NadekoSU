package com.nadekosu.ui.component

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nadekosu.ui.screen.BottomBarDestination
import com.nadekosu.ui.util.BottomBarIconSlot
import com.nadekosu.ui.util.BottomBarIconStorage

val BottomBarDestination.iconSlot: BottomBarIconSlot
    get() = when (this) {
        BottomBarDestination.Home -> BottomBarIconSlot.Home
        BottomBarDestination.SuperUser -> BottomBarIconSlot.SuperUser
        BottomBarDestination.Module -> BottomBarIconSlot.Module
        BottomBarDestination.Settings -> BottomBarIconSlot.Settings
    }

/**
 * Draws the custom image for [slot] when one is set, otherwise the built-in [fallback] vector.
 * Custom images keep their own colours (no tint); the built-in vector takes [tint].
 */
@Composable
fun BottomBarIconImage(
    slot: BottomBarIconSlot,
    fallback: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp,
) {
    val context = LocalContext.current
    remember(context) { BottomBarIconStorage.ensureLoaded(context) }

    val path = BottomBarIconStorage.paths[slot.key]
    val bitmap = remember(path) {
        path?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier.size(size),
            contentScale = ContentScale.Fit,
        )
    } else {
        Icon(
            imageVector = fallback,
            contentDescription = contentDescription,
            modifier = modifier.size(size),
            tint = tint,
        )
    }
}
