package com.nadekosu.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.nadekosu.ui.component.miuix.MiuixDialogButtons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun LoadingDialogMiuix(
    showDialog: MutableState<Boolean>,
) {
    if (popupGlassActive()) {
        // Nothing to dismiss: the popup swallows back and outside taps until the work is done
        GlassPopup(
            show = showDialog.value,
            onDismissRequest = {},
            alignment = Alignment.Center,
            modifier = Modifier.size(112.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                InfiniteProgressIndicator(color = MiuixTheme.colorScheme.onBackground)
            }
        }
        return
    }
    WindowDialog(
        show = showDialog.value,
        content = {
            // Consume the back gesture before the dialog's own handler
            val navEventState = rememberNavigationEventState(NavigationEventInfo.None)
            // Typed value: a bare `{ }` is ambiguous between the two NavigationBackHandler overloads
            val ignoreBack: () -> Unit = {}
            NavigationBackHandler(
                state = navEventState,
                isBackEnabled = true,
                onBackCompleted = ignoreBack,
            )
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                InfiniteProgressIndicator(
                    color = MiuixTheme.colorScheme.onBackground
                )
            }
        }
    )
}

@Composable
fun ConfirmDialogMiuix(
    visuals: ConfirmDialogVisuals,
    confirm: () -> Unit,
    dismiss: () -> Unit,
    showDialog: MutableState<Boolean>
) {
    if (popupGlassActive()) {
        val cancel = {
            dismiss()
            showDialog.value = false
        }
        GlassDialog(showDialog.value, visuals.title, cancel) {
            Column(
                modifier = Modifier
                    .heightIn(max = 325.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                ConfirmDialogBody(visuals)
            }
            MiuixDialogButtons(
                onDismiss = cancel,
                onConfirm = {
                    confirm()
                    showDialog.value = false
                },
                confirmText = visuals.confirm ?: stringResource(android.R.string.ok),
                dismissText = visuals.dismiss ?: stringResource(android.R.string.cancel),
            )
        }
        return
    }
    WindowDialog(
        show = showDialog.value,
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
        title = visuals.title,
        onDismissRequest = {
            dismiss()
            showDialog.value = false
        },
        content = {
            val dismissState = LocalDismissState.current
            Column {
                Column(
                    modifier = Modifier
                        .heightIn(max = 325.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    ConfirmDialogBody(visuals)
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    TextButton(
                        text = visuals.dismiss ?: stringResource(id = android.R.string.cancel),
                        onClick = {
                            dismiss()
                            dismissState?.invoke()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(20.dp))
                    TextButton(
                        text = visuals.confirm ?: stringResource(id = android.R.string.ok),
                        onClick = {
                            confirm()
                            dismissState?.invoke()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary()
                    )
                }
            }
        }
    )
}

/** Plain title + message + cancel/confirm dialog in the Miuix look, for the simple Material alerts. */
@Composable
fun MiuixMessageDialog(
    show: Boolean,
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
) {
    if (popupGlassActive()) {
        GlassDialog(show, title, onDismiss) {
            Text(text = message, color = MiuixTheme.colorScheme.onSurface)
            MiuixDialogButtons(
                onDismiss = onDismiss,
                onConfirm = onConfirm,
                confirmEnabled = confirmEnabled,
                confirmText = confirmText,
                dismissText = dismissText,
            )
        }
        return
    }
    WindowDialog(
        show = show,
        title = title,
        onDismissRequest = onDismiss,
        content = {
            Column {
                Text(text = message, color = MiuixTheme.colorScheme.onSurface)
                MiuixDialogButtons(
                    onDismiss = onDismiss,
                    onConfirm = onConfirm,
                    confirmEnabled = confirmEnabled,
                    confirmText = confirmText,
                    dismissText = dismissText,
                )
            }
        }
    )
}

@Composable
private fun ConfirmDialogBody(visuals: ConfirmDialogVisuals) {
    val textColor = MiuixTheme.colorScheme.onSurface
    when {
        visuals.isMarkdown -> MarkdownContent(
            content = visuals.content,
            contentColor = textColor,
        )

        visuals.isHtml -> GithubMarkdown(
            content = visuals.content,
            backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
        )

        else -> Text(text = visuals.content)
    }
}

@Composable
internal fun GlassDialog(
    show: Boolean,
    title: String?,
    onDismissRequest: () -> Unit,
    summary: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassPopup(
        show = show,
        onDismissRequest = onDismissRequest,
        alignment = Alignment.BottomCenter,
        modifier = Modifier
            .navigationBarsPadding()
            // Lifts the glass above the keyboard for dialogs with a text field
            .imePadding()
            .padding(12.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        contentPadding = 24.dp,
    ) {
        if (title != null) {
            Text(
                text = title,
                fontSize = MiuixTheme.textStyles.title4.fontSize,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
        }
        if (summary != null) {
            Text(
                text = summary,
                textAlign = TextAlign.Center,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
        }
        content()
    }
}

/**
 * Drop-in for Miuix's `OverlayDialog` / `WindowDialog` that becomes a glass dialog when the popup
 * glass is on. [windowLevel] picks the window dialog for callers that had to sit above the bars.
 */
@Composable
fun MiuixDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    summary: String? = null,
    windowLevel: Boolean = false,
    content: @Composable () -> Unit,
) {
    if (popupGlassActive()) {
        GlassDialog(show, title, onDismissRequest, summary) { content() }
        return
    }
    if (windowLevel) {
        WindowDialog(
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
            content = {
                Column {
                    if (summary != null) {
                        Text(
                            text = summary,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    content()
                }
            },
        )
    } else {
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = show,
            title = title,
            summary = summary,
            onDismissRequest = onDismissRequest,
            content = content,
        )
    }
}
