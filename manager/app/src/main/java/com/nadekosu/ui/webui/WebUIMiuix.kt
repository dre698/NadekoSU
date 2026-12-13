package com.nadekosu.ui.webui

import com.nadekosu.ui.component.PopupTextButton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nadekosu.R
import com.nadekosu.ui.component.MiuixMessageDialog
import com.nadekosu.ui.component.miuix.MiuixDialogButtons
import com.nadekosu.ui.component.miuix.MiuixLoadingBox
import com.nadekosu.ui.theme.NadekoMiuixTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import com.nadekosu.ui.component.PopupTextField as TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/** Full screen spinner shown while the module's WebUI is being prepared. */
@Composable
internal fun MiuixWebUILoading() {
    NadekoMiuixTheme {
        MiuixLoadingBox(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface))
    }
}

/** True for the events that the WebView raises as a JS alert, confirm or prompt dialog. */
internal fun WebUIEvent.isJsDialog(): Boolean =
    this is WebUIEvent.ShowAlert || this is WebUIEvent.ShowConfirm || this is WebUIEvent.ShowPrompt

/** Miuix version of the JS alert / confirm / prompt dialogs of a module's WebUI. */
@Composable
internal fun MiuixWebUIDialogHost(webUIState: WebUIState, event: WebUIEvent) {
    if (!event.isJsDialog()) return
    NadekoMiuixTheme {
        val title = stringResource(R.string.module_webui_alert, webUIState.moduleName)
        val confirmText = stringResource(R.string.confirm)
        val cancelText = stringResource(R.string.cancel)
        var show by remember(event) { mutableStateOf(true) }

        when (event) {
            is WebUIEvent.ShowAlert -> {
                val close = {
                    webUIState.onAlertResult()
                    show = false
                }
                com.nadekosu.ui.component.MiuixDialog(
                    windowLevel = true,
                    show = show,
                    title = title,
                    onDismissRequest = close,
                    content = {
                        Column {
                            Text(text = event.message, color = MiuixTheme.colorScheme.onSurface)
                            PopupTextButton(
                                text = confirmText,
                                onClick = close,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                primary = true,
                            )
                        }
                    }
                )
            }

            is WebUIEvent.ShowConfirm -> {
                MiuixMessageDialog(
                    show = show,
                    title = title,
                    message = event.message,
                    confirmText = confirmText,
                    dismissText = cancelText,
                    onConfirm = {
                        webUIState.onConfirmResult(true)
                        show = false
                    },
                    onDismiss = {
                        webUIState.onConfirmResult(false)
                        show = false
                    },
                )
            }

            is WebUIEvent.ShowPrompt -> {
                var value by remember(event) { mutableStateOf(event.defaultValue) }
                val cancel = {
                    webUIState.onPromptResult(null)
                    show = false
                }
                com.nadekosu.ui.component.MiuixDialog(
                    windowLevel = true,
                    show = show,
                    title = title,
                    onDismissRequest = cancel,
                    content = {
                        Column {
                            TextField(
                                value = value,
                                onValueChange = { value = it },
                                label = event.message,
                                singleLine = true,
                            )
                            MiuixDialogButtons(
                                onDismiss = cancel,
                                onConfirm = {
                                    webUIState.onPromptResult(value)
                                    show = false
                                },
                                confirmText = confirmText,
                                dismissText = cancelText,
                            )
                        }
                    }
                )
            }

            else -> {}
        }
    }
}
