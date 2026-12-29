package com.palmerintech.firetube.ui.components

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester

/**
 * A list with a button floating over its bottom end corner. The button isn't in the list, so on a TV
 * remote Up from it would go to whatever is closest on screen (the side tabs); this sends it to the list.
 */
@Composable
internal fun ListWithFloatingButton(
    button: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    list: @Composable (Modifier) -> Unit,
) {
    val listFocus = remember { FocusRequester() }
    Box(modifier) {
        list(Modifier.focusRequester(listFocus).focusGroup())
        button(Modifier.align(Alignment.BottomEnd).focusProperties { up = listFocus })
    }
}
