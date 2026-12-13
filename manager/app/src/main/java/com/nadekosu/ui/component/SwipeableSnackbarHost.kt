package com.nadekosu.ui.component

import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.data.UiStyle
import com.nadekosu.ui.theme.NadekoMiuixTheme
import com.nadekosu.ui.component.miuix.MiuixSnackbar
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.nadekosu.ui.util.LocalSnackbarHost

@Composable
fun SwipeableSnackbarHost(
    modifier: Modifier = Modifier,
    hostState: SnackbarHostState = LocalSnackbarHost.current,
    snackbar: @Composable (SnackbarData) -> Unit = { DefaultSnackbar(it) },
) {
    val state = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = state,
        backgroundContent = {},
        onDismiss = {
            hostState.currentSnackbarData?.dismiss()
        }
    ) {
        SnackbarHost(
            modifier = modifier,
            hostState = hostState,
            snackbar = snackbar,
        )
    }

    LaunchedEffect(hostState.currentSnackbarData) {
        if (hostState.currentSnackbarData == null) return@LaunchedEffect

        state.snapTo(SwipeToDismissBoxValue.Settled)
    }
}

/** Follows the UI style, so no page is left with a Material snackbar in Miuix mode. */
@Composable
private fun DefaultSnackbar(data: SnackbarData) {
    if (ThemeConfig.uiStyle == UiStyle.MIUIX) {
        NadekoMiuixTheme { MiuixSnackbar(data) }
    } else {
        Snackbar(data)
    }
}
