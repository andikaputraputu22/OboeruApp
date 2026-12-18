package com.acs.oboeruapp.core.designsystem.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch

/**
 * Returns a dismiss callback that smoothly animates [sheetState] down via [SheetState.hide]
 * before invoking [onDismiss], while ignoring repeated taps during the hide transition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAnimatedSheetDismiss(
    sheetState: SheetState,
    onDismiss: () -> Unit,
): () -> Unit {
    val dismissWithAction = rememberAnimatedSheetDismissWithAction(sheetState, onDismiss)
    return remember(dismissWithAction) { { dismissWithAction(null) } }
}

/**
 * Returns a callback that smoothly animates [sheetState] down via [SheetState.hide], then runs
 * the optional `afterHide` action before calling [onDismiss]. Deferring mutations such as
 * removing or updating the backing item prevents the sheet from popping out mid-animation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAnimatedSheetDismissWithAction(
    sheetState: SheetState,
    onDismiss: () -> Unit,
): ((afterHide: (() -> Unit)?) -> Unit) {
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var isDismissing by remember(sheetState) { mutableStateOf(false) }

    return remember(sheetState, scope) {
        { afterHide ->
            if (!isDismissing) {
                isDismissing = true
                scope.launch {
                    sheetState.hide()
                }.invokeOnCompletion { cause ->
                    isDismissing = false
                    if (cause == null && !sheetState.isVisible) {
                        try {
                            afterHide?.invoke()
                        } finally {
                            currentOnDismiss()
                        }
                    }
                }
            }
        }
    }
}
