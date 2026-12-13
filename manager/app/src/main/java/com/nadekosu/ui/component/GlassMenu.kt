package com.nadekosu.ui.component

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.menu.WindowIconDropdownMenu
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

class GlassMenuItem(val text: String, val selected: Boolean, val onClick: () -> Unit)

/** A glass list hanging from [anchor], right edges aligned, flipped upward when it would not fit. */
@Composable
fun GlassMenu(
    show: Boolean,
    anchor: Rect,
    items: List<GlassMenuItem>,
    onDismissRequest: () -> Unit,
    closeOnSelect: Boolean = true,
) {
    var opensUp by remember { mutableStateOf(false) }
    GlassPopup(
        show = show,
        onDismissRequest = onDismissRequest,
        alignment = Alignment.TopStart,
        modifier = Modifier.layout { measurable, constraints ->
            val margin = 16.dp.roundToPx()
            val placeable = measurable.measure(
                constraints.copy(minWidth = 0, minHeight = 0, maxWidth = constraints.maxWidth - margin * 2)
            )
            val x = (anchor.right.roundToInt() - placeable.width)
                .coerceIn(margin, (constraints.maxWidth - placeable.width - margin).coerceAtLeast(margin))
            val below = anchor.bottom.roundToInt()
            opensUp = below + placeable.height + margin > constraints.maxHeight
            val y = if (!opensUp) {
                below
            } else {
                (anchor.top.roundToInt() - placeable.height).coerceAtLeast(margin)
            }
            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x, y) }
        },
        corner = 24.dp,
        contentPadding = 8.dp,
        scrimAlpha = 0.3f,
        menuOrigin = { TransformOrigin(1f, if (opensUp) 1f else 0f) },
    ) {
        // Scrolls so a long list stays reachable
        androidx.compose.foundation.layout.Column(
            Modifier
                .width(IntrinsicSize.Max)
                .widthIn(min = 160.dp)
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            items.forEach { item ->
                val color =
                    if (item.selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (closeOnSelect) onDismissRequest()
                            item.onClick()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.text,
                        fontSize = MiuixTheme.textStyles.body1.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = color,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(16.dp))
                    Box(Modifier.width(20.dp)) {
                        if (item.selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = color)
                    }
                }
            }
        }
    }
}

/** An icon button opening a menu: glass when the popup effect is on, the Miuix one otherwise. */
@Composable
fun GlassIconDropdownMenu(
    entry: DropdownEntry,
    modifier: Modifier = Modifier,
    closeOnSelect: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!popupGlassActive()) {
        WindowIconDropdownMenu(entry = entry, modifier = modifier, content = content)
        return
    }
    var expanded by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(Rect.Zero) }
    IconButton(
        onClick = { expanded = true },
        holdDownState = expanded,
        modifier = modifier.onGloballyPositioned { anchor = it.boundsInWindow() },
    ) {
        content()
    }
    GlassMenu(
        show = expanded,
        anchor = anchor,
        items = entry.items.map { GlassMenuItem(it.text, it.selected) { it.onClick?.invoke() } },
        onDismissRequest = { expanded = false },
        closeOnSelect = closeOnSelect,
    )
}

/** The preference row counterpart of [GlassIconDropdownMenu]. Only used while the glass is on. */
@Composable
fun GlassDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    summary: String? = null,
    enabled: Boolean = true,
    startAction: @Composable (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(Rect.Zero) }
    BasicComponent(
        title = title,
        summary = summary,
        startAction = startAction,
        endActions = {
            Text(
                text = items.getOrNull(selectedIndex).orEmpty(),
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        },
        onClick = { expanded = true },
        enabled = enabled,
        modifier = Modifier.onGloballyPositioned { anchor = it.boundsInWindow() },
    )
    GlassMenu(
        show = expanded,
        anchor = anchor.copy(right = anchor.right - 16f),
        items = items.mapIndexed { index, text ->
            GlassMenuItem(text, index == selectedIndex) { onSelectedIndexChange(index) }
        },
        onDismissRequest = { expanded = false },
    )
}
