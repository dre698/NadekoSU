package com.nadekosu.ui.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.material3.TopAppBarState as MaterialTopAppBarState
import top.yukonga.miuix.kmp.basic.TopAppBarState as MiuixTopAppBarState

/*
 * A list page keeps its scroll position when the UI style is switched, but the new top bar starts
 * out expanded, so it sat fully open above a list that was already scrolled down until the first
 * small scroll collapsed it. These put the bar where the list says it should be, once the bar has
 * measured itself and knows how far it can collapse.
 */

private fun collapseFor(listState: LazyListState, limit: Float): Float {
    val scrolled = if (listState.firstVisibleItemIndex > 0) {
        Float.MAX_VALUE
    } else {
        listState.firstVisibleItemScrollOffset.toFloat()
    }
    return if (scrolled > 0f) maxOf(limit, -scrolled) else 0f
}

/** Material top bar: collapse to match [listState]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncTopBarWithList(state: MaterialTopAppBarState, listState: LazyListState) {
    LaunchedEffect(Unit) {
        // The limit stays at -Float.MAX_VALUE until the bar has been measured
        val limit = snapshotFlow { state.heightOffsetLimit }.first { it < 0f && it > -Float.MAX_VALUE }
        if (state.heightOffset == 0f) state.heightOffset = collapseFor(listState, limit)
    }
}

/** Miuix top bar: collapse to match [listState]. */
@Composable
fun SyncTopBarWithList(state: MiuixTopAppBarState, listState: LazyListState) {
    LaunchedEffect(Unit) {
        val limit = snapshotFlow { state.heightOffsetLimit }.first { it < 0f && it > -Float.MAX_VALUE }
        if (state.heightOffset == 0f) state.heightOffset = collapseFor(listState, limit)
    }
}
