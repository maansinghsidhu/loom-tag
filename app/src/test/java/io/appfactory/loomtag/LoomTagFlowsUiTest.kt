package io.appfactory.loomtag

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import io.appfactory.loomtag.ui.AppRoot
import io.appfactory.loomtag.ui.theme.ThemePreference
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LoomTagFlowsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun scanScreen_rendersDemoBenchAndSlotCorrectionSheet() {
        composeRule.setContent {
            AppRoot()
        }

        composeRule.onNodeWithText("LoomTag Lab").assertIsDisplayed()
        composeRule.onNodeWithTag("scan_list").performScrollToNode(hasText("WASH"))
        composeRule.onNodeWithText("WASH").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Adjust Wash Symbol").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Adjust Wash Symbol").assertIsDisplayed()

        // ModalBottomSheet renders inside a Dialog window where Robolectric pointer injection can drop clicks.
        composeRule.onNodeWithTag("tumbler_row").performScrollToNode(hasText("Do not wash"))
        composeRule
            .onNodeWithText("Do not wash")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule
            .onNodeWithText("Lock Symbol")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Adjust Wash Symbol").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Adjust Wash Symbol").assertDoesNotExist()
        composeRule.onNodeWithTag("scan_list").performScrollToNode(hasText("Do not wash"))
        composeRule.onNodeWithText("Do not wash").assertIsDisplayed()
    }

    @Test
    fun navigation_switchesAllTabs_andTogglesProPreview() {
        composeRule.setContent {
            AppRoot()
        }

        composeRule.onNodeWithText("Stain SOS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Stain × Fabric chemistry triage", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Red wine", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Wardrobe").performClick()
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithText("Load 4 Samples").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Load 4 Samples").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Search garment or fiber").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("wardrobe_list").performScrollToNode(hasText("Merino Crewneck"))
        composeRule.onNodeWithText("Merino Crewneck").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithText("Free Tier Active").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Free Tier Active").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Pro Preview Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pro Preview Active").assertIsDisplayed()
    }

    @Test
    fun darkTheme_rendersCleanly() {
        composeRule.setContent {
            AppRoot(overrideThemePreference = ThemePreference.DARK)
        }

        composeRule.onNodeWithText("LoomTag Lab").assertIsDisplayed()
    }
}
