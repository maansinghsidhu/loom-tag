package io.appfactory.loomtag

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.appfactory.loomtag.ui.AppRoot
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appRoot_displaysAppName() {
        composeRule.setContent {
            LoomTagTheme {
                AppRoot()
            }
        }
        composeRule.onNodeWithText("LoomTag Lab").assertIsDisplayed()
    }
}
