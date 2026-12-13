package com.nadekosu.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Thin, rounded outline icons for the Miuix home page. */
object NadekoIcons {
    val Tag: ImageVector by lazy {
        outline(
            "Tag",
            "M4 11.2 V6 a2 2 0 0 1 2 -2 h5.2 a2 2 0 0 1 1.4 0.6 l6.8 6.8 a2 2 0 0 1 0 2.8 l-5.2 5.2 a2 2 0 0 1 -2.8 0 l-6.8 -6.8 a2 2 0 0 1 -0.6 -1.4 z",
            "M8.3 8.3 h0.01",
        )
    }
    val Chip: ImageVector by lazy {
        outline(
            "Chip",
            "M8 6 h8 a2 2 0 0 1 2 2 v8 a2 2 0 0 1 -2 2 h-8 a2 2 0 0 1 -2 -2 v-8 a2 2 0 0 1 2 -2 z",
            "M9.5 3 v3 M14.5 3 v3 M9.5 18 v3 M14.5 18 v3 M3 9.5 h3 M3 14.5 h3 M18 9.5 h3 M18 14.5 h3",
        )
    }
    val Phone: ImageVector by lazy {
        outline(
            "Phone",
            "M8.5 3 h7 a2.5 2.5 0 0 1 2.5 2.5 v13 a2.5 2.5 0 0 1 -2.5 2.5 h-7 a2.5 2.5 0 0 1 -2.5 -2.5 v-13 a2.5 2.5 0 0 1 2.5 -2.5 z",
            "M10.5 17.5 h3",
        )
    }
    val Android: ImageVector by lazy {
        outline(
            "Android",
            "M4 17 a8 8 0 0 1 16 0 z",
            "M7 7 l1.8 3.2 M17 7 l-1.8 3.2 M9 13.8 h0.01 M15 13.8 h0.01",
        )
    }
    val Driver: ImageVector by lazy {
        outline(
            "Driver",
            "M12 3.5 l8.5 4.5 l-8.5 4.5 l-8.5 -4.5 z",
            "M4 12.5 l8 4.2 l8 -4.2 M4 16.5 l8 4.2 l8 -4.2",
        )
    }
    val Info: ImageVector by lazy {
        outline(
            "Info",
            "M12 3.5 a8.5 8.5 0 1 1 0 17 a8.5 8.5 0 1 1 0 -17 z",
            "M12 11 v5 M12 8 h0.01",
        )
    }
    val Shield: ImageVector by lazy {
        outline(
            "Shield",
            "M12 3 l7.5 3 v5.5 c0 4.6 -3.1 8 -7.5 9.5 c-4.4 -1.5 -7.5 -4.9 -7.5 -9.5 v-5.5 z",
            "M8.7 11.8 l2.3 2.3 l4.3 -4.3",
        )
    }
    val Filter: ImageVector by lazy {
        outline(
            "Filter",
            "M3.5 5 h13 l-5 6 v7.5 l-3 -2 v-5.5 z",
            "M15 12.5 h5.5 M15 15.5 h5.5 M15 18.5 h5.5",
        )
    }
    val Group: ImageVector by lazy {
        outline(
            "Group",
            "M9 5 a3.5 3.5 0 1 1 0 7 a3.5 3.5 0 1 1 0 -7 z",
            "M3 20 c0 -3.3 2.7 -5.5 6 -5.5 s6 2.2 6 5.5",
            "M15.5 5.3 a3.3 3.3 0 0 1 0 6.4 M17.5 14.8 c2.1 0.7 3.5 2.6 3.5 5.2",
        )
    }
    val Hook: ImageVector by lazy {
        outline(
            "Hook",
            "M4 7 h9 M17 7 h3 M4 17 h3 M11 17 h9",
            "M15 5 v4 M9 15 v4",
        )
    }
    val Puzzle: ImageVector by lazy {
        outline(
            "Puzzle",
            "M9 5.5 a2.2 2.2 0 0 1 4.4 0 h4.1 v4.6 a2.2 2.2 0 0 1 0 4.4 v5 h-13 v-5 a2.2 2.2 0 0 0 0 -4.4 v-4.6 z",
        )
    }
    val Box: ImageVector by lazy {
        outline(
            "Box",
            "M12 3 l8 4.5 v9 l-8 4.5 l-8 -4.5 v-9 z",
            "M4 7.5 l8 4.5 l8 -4.5 M12 12 v9",
        )
    }

    private fun outline(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        paths.forEach { path ->
            builder.addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }
}
