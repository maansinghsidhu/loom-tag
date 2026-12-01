package io.appfactory.loomtag

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import io.appfactory.loomtag.platform.DistributionInfo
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
        val verticalListMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Developer & Preview"))
        composeRule.onNodeWithText("Developer & Preview").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Free Tier Active"))
        composeRule.onNodeWithText("Free Tier Active").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Pro Preview Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Pro Preview Active"))
        composeRule.onNodeWithText("Pro Preview Active").assertIsDisplayed()
    }

    @Test
    fun settings_opensSubscriptionComparisonAndOfflineProfileAndReturns() {
        composeRule.setContent {
            AppRoot()
        }

        val verticalListMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Manage Plan & Compare Features"))
        composeRule.onNodeWithText("Manage Plan & Compare Features").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Plans & Pro Features").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Plans & Pro Features").assertIsDisplayed()
        composeRule.onNodeWithText("Free vs Pro Comparison").assertIsDisplayed()
        composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Yearly"))
        composeRule.onNodeWithText("Yearly").assertIsDisplayed()

        composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Plans & Pro Features"))
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Subscription & Plan").fetchSemanticsNodes().isNotEmpty()
        }

        if (DistributionInfo.IS_FOSS) {
            composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Set Local Closet Label"))
            composeRule.onNodeWithText("Set Local Closet Label").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("100% Local FOSS Edition").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("100% Local FOSS Edition").assertIsDisplayed()
            composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Continue Offline"))
            composeRule.onNodeWithText("Continue Offline").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Set Local Closet Label").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Set Local Closet Label").assertIsDisplayed()
        } else {
            composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Sign In / Create Account"))
            composeRule.onNodeWithText("Sign In / Create Account").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Optional Cloud Backup").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Optional Cloud Backup").assertIsDisplayed()
            composeRule.onNode(verticalListMatcher).performScrollToNode(hasText("Continue Offline (Not Now)"))
            composeRule.onNodeWithText("Continue Offline (Not Now)").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Sign In / Create Account").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Sign In / Create Account").assertIsDisplayed()
        }
    }

    @Test
    fun darkTheme_rendersCleanly() {
        composeRule.setContent {
            AppRoot(overrideThemePreference = ThemePreference.DARK)
        }

        composeRule.onNodeWithText("LoomTag Lab").assertIsDisplayed()
    }
}
