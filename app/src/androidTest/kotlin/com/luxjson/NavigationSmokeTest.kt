package com.luxjson

import android.view.WindowInsets as AndroidWindowInsets
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.pressBack
import org.junit.Rule
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipe

@RunWith(AndroidJUnit4::class)
class NavigationSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String) {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(text, substring = false).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTextToDisappear(text: String) {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(text, substring = false).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun openSettings() {
        composeRule.onNodeWithContentDescription("settings", ignoreCase = true).performClick()
        waitForText("Search settings")
    }

    private fun showImeAndWait() {
        composeRule.runOnUiThread {
            WindowInsetsControllerCompat(
                composeRule.activity.window,
                composeRule.activity.window.decorView
            ).show(WindowInsetsCompat.Type.ime())
        }
        composeRule.waitUntil(5_000) {
            composeRule.activity.window.decorView.rootWindowInsets
                ?.isVisible(AndroidWindowInsets.Type.ime()) == true
        }
    }

    @Test
    fun horizontalSwipesChangePrimaryTabs() {
        composeRule.onNodeWithContentDescription("home", ignoreCase = true).assertIsSelected()
        val rootSize = composeRule.onRoot().fetchSemanticsNode().size
        composeRule.onRoot().performTouchInput {
            swipe(
                start = Offset(rootSize.width * 0.82f, rootSize.height * 0.12f),
                end = Offset(rootSize.width * 0.18f, rootSize.height * 0.12f),
                durationMillis = 650
            )
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Quick access").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithContentDescription("projects", ignoreCase = true).assertIsSelected()
        composeRule.onRoot().performTouchInput {
            swipe(
                start = Offset(rootSize.width * 0.18f, rootSize.height * 0.12f),
                end = Offset(rootSize.width * 0.82f, rootSize.height * 0.12f),
                durationMillis = 650
            )
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Quick access").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("home", ignoreCase = true).assertIsSelected()
        composeRule.onNodeWithText("Quick access").assertIsDisplayed()
    }

    @Test
    fun nativeBackReturnsToPreviousSettingsDestination() {
        openSettings()
        composeRule.onNodeWithText("Language").performScrollTo().performClick()
        composeRule.onNodeWithText("English").assertIsDisplayed()
        pressBack()
        waitForText("Search settings")
        composeRule.onNodeWithText("Updates").performScrollTo().assertIsDisplayed()
    }


    @Test
    fun settingsSearchKeepsContentReachableAndHidesNavigationWhenKeyboardOpens() {
        openSettings()
        composeRule.onNodeWithText("Search settings", substring = false).performClick()
        composeRule.onNodeWithText("Search settings", substring = false).performTextInput("language")
        showImeAndWait()
        composeRule.onNodeWithContentDescription("home", ignoreCase = true).assertDoesNotExist()
        composeRule.onNodeWithText("Language", substring = false).performScrollTo().assertIsDisplayed()
        pressBack()
        composeRule.onNodeWithContentDescription("home", ignoreCase = true).assertIsDisplayed()
    }

    @Test
    fun contactSheetKeepsMessageAndSendReachableWithKeyboard() {
        composeRule.onNodeWithContentDescription("chat", substring = true, ignoreCase = true).performClick()
        composeRule.onNodeWithText("NAME").performClick()
        showImeAndWait()
        composeRule.onNodeWithContentDescription("home", ignoreCase = true).assertDoesNotExist()
        composeRule.onNodeWithText("MESSAGE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SEND MESSAGE").performScrollTo().assertIsDisplayed()
        pressBack()
    }

    @Test
    fun primaryTabsAndSettingsFlowsRender() {
        composeRule.onRoot().printToLog("NavigationSmokeTest.merged")
        composeRule.onRoot(useUnmergedTree = true).printToLog("NavigationSmokeTest.unmerged")
        composeRule.onNodeWithContentDescription("home", ignoreCase = true).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("projects", ignoreCase = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onNodeWithContentDescription("projects", ignoreCase = true)
                .fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Selected) == true &&
                composeRule.onAllNodesWithText("Quick access", substring = false).fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithContentDescription("community", ignoreCase = true).performClick()
        composeRule.onNodeWithText("Log in to interact.").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("blog", ignoreCase = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onNodeWithContentDescription("blog", ignoreCase = true)
                .fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Selected) == true &&
                composeRule.onAllNodesWithText("Quick access", substring = false).fetchSemanticsNodes().isEmpty()
        }

        openSettings()

        composeRule.onNodeWithText("Customization").performScrollTo().performClick()
        composeRule.onNodeWithText("Uses Android 12+ dynamic colors when available.", substring = false).assertIsDisplayed()
        composeRule.onAllNodesWithText("Material You", substring = false).assertCountEquals(1)
        composeRule.onNodeWithText("AMOLED mode").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Navigation").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Floating").performScrollTo().performClick()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithContentDescription("home", ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("projects", ignoreCase = true).performClick()
        waitForTextToDisappear("Quick access")
        composeRule.onNodeWithContentDescription("settings", ignoreCase = true).performClick()

        composeRule.onNodeWithText("Language").performScrollTo().performClick()
        composeRule.onNodeWithText("Português").assertIsDisplayed()
        composeRule.onNodeWithText("Français").assertIsDisplayed()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Account").performScrollTo().performClick()
        composeRule.onNodeWithText("Login").assertIsDisplayed()
        composeRule.onNodeWithText("Login").performClick()
        composeRule.onNodeWithText("USERNAME").performClick()
        showImeAndWait()
        composeRule.onNodeWithText("PASSWORD").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sign up →").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Sign up →").performClick()
        composeRule.onNodeWithText("Full name").performScrollTo().performClick()
        showImeAndWait()
        composeRule.onNodeWithText("Confirm password").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Back").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun scrollingSettingsDoesNotAutomaticallyOpenKeyboard() {
        openSettings()
        val rootSize = composeRule.onRoot().fetchSemanticsNode().size
        repeat(8) {
            composeRule.onRoot().performTouchInput {
                swipe(
                    start = Offset(rootSize.width * 0.5f, rootSize.height * 0.78f),
                    end = Offset(rootSize.width * 0.5f, rootSize.height * 0.22f),
                    durationMillis = 520
                )
            }
        }
        composeRule.waitForIdle()
        val imeVisible = composeRule.activity.window.decorView.rootWindowInsets
            ?.isVisible(AndroidWindowInsets.Type.ime()) == true
        assertFalse("Scrolling the Settings list must not open the software keyboard.", imeVisible)
    }

    @Test
    fun appInfoOpensMaterialDrawerAndClosesWithSystemBack() {
        composeRule.onNodeWithContentDescription("Information", ignoreCase = true).performClick()
        composeRule.onNodeWithText("luxjson development portfolio.", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("REPOSITORY", substring = false).assertIsDisplayed()
        pressBack()
        composeRule.onNodeWithText("Quick access").assertIsDisplayed()
    }

}
