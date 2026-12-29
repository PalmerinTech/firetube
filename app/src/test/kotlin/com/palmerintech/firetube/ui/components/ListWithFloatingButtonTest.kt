package com.palmerintech.firetube.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A TV remote's D-pad around [ListWithFloatingButton], laid out like Library beside the side tabs. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-mdpi")
class ListWithFloatingButtonTest {

    @get:Rule val compose = createComposeRule()

    private val button = FocusRequester()
    private val importItem = FocusRequester()
    private lateinit var listState: LazyListState
    private lateinit var inputMode: InputModeManager

    private fun show(rows: Int) {
        compose.setContent {
            inputMode = LocalInputModeManager.current
            listState = rememberLazyListState()
            // Positions are the ones measured on a 960x540dp TV.
            Row(Modifier.requiredSize(960.dp, 540.dp)) {
                Box(Modifier.width(80.dp).fillMaxHeight()) {
                    repeat(3) { Box(Modifier.offset(y = (224 + 60 * it).dp).size(80.dp, 56.dp).testTag("$TAB$it").focusable()) }
                }
                ListWithFloatingButton(
                    modifier = Modifier.fillMaxSize(),
                    button = { modifier ->
                        ExtendedFloatingActionButton(
                            onClick = {},
                            modifier = modifier.padding(16.dp).size(150.dp, 56.dp).testTag(BUTTON).focusRequester(button),
                        ) { Text("New playlist") }
                    },
                ) { modifier ->
                    // The padding stands in for the top bar.
                    LazyColumn(modifier.padding(top = 64.dp), listState) {
                        item { Spacer(Modifier.height(67.dp)) }
                        items(rows) { Box(Modifier.fillMaxWidth().height(76.dp).testTag("$ROW$it").focusable()) }
                        // The "no playlists" message, which can't be focused.
                        item { Spacer(Modifier.height(129.dp)) }
                        item { Box(Modifier.padding(start = 8.dp).size(219.dp, 48.dp).testTag(IMPORT).focusRequester(importItem).focusable()) }
                    }
                }
            }
        }
        compose.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
    }

    private fun focus(requester: FocusRequester, tag: String) {
        compose.runOnIdle { requester.requestFocus() }
        compose.onNodeWithTag(tag).assertIsFocused()
    }

    private fun press(key: Key) {
        compose.onRoot().performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }

    @Test
    fun downFromTheListReachesTheButton() {
        show(rows = 2)
        focus(importItem, IMPORT)
        press(Key.DirectionDown)
        compose.onNodeWithTag(BUTTON).assertIsFocused()
    }

    @Test
    fun upFromTheButtonGoesToTheList() {
        show(rows = 50)
        compose.runOnIdle { check(listState.firstVisibleItemIndex == 0) }
        focus(button, BUTTON)
        press(Key.DirectionUp)
        val isRow = SemanticsMatcher("is a list row") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(ROW) == true }
        compose.onNode(isFocused()).assert(isRow).assertIsDisplayed()
    }

    private companion object {
        const val TAB = "tab"
        const val ROW = "row"
        const val IMPORT = "import"
        const val BUTTON = "button"
    }
}
