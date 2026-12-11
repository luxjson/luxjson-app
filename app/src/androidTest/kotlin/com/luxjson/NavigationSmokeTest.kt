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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.isNotDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.pressBack
import org.junit.Rule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipe

@RunWith(AndroidJUnit4::class)
class NavigationSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun navigationItem(destination: String) = composeRule.onNodeWithTag(
        "navigation-$destination"
    )

    private fun waitForSelected(destination: String) {
        composeRule.waitUntil(5_000) {
            runCatching { navigationItem(destination).assertIsSelected() }.isSuccess
        }
    }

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
        navigationItem("settings").performClick()
        waitForSelected("settings")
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
    fun projectsSearchReplacesProfileStatisticsAndHeaderMatchesHomeInset() {
        val homeHeaderRight = composeRule.onNodeWithTag("header-information")
            .fetchSemanticsNode().boundsInRoot.right

        navigationItem("projects").performClick()
        waitForSelected("projects")
        composeRule.onNodeWithTag("projects-search").assertIsDisplayed()
        composeRule.onAllNodesWithText("followers", substring = true, ignoreCase = true).assertCountEquals(0)

        val projectsHeaderRight = composeRule.onNodeWithTag("header-information")
            .fetchSemanticsNode().boundsInRoot.right
        assertEquals("Page headers should share the Home screen's horizontal inset.", homeHeaderRight, projectsHeaderRight, 1f)
    }

    @Test
    fun horizontalSwipesChangePrimaryTabs() {
        navigationItem("home").assertIsSelected()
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
        navigationItem("projects").assertIsSelected()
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
        navigationItem("home").assertIsSelected()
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
        navigationItem("home").assertDoesNotExist()
        composeRule.onNodeWithText("Language", substring = false).performScrollTo().assertIsDisplayed()
        pressBack()
        navigationItem("home").assertIsDisplayed()
    }

    @Test
    fun contactSheetKeepsMessageAndSendReachableWithKeyboard() {
        composeRule.onNodeWithContentDescription("chat", substring = true, ignoreCase = true).performClick()
        composeRule.onNodeWithText("NAME").performClick()
        showImeAndWait()
        navigationItem("home").assertDoesNotExist()
        composeRule.onNodeWithText("MESSAGE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SEND MESSAGE").performScrollTo().assertIsDisplayed()
        pressBack()
    }

    @Test
    fun primaryTabsAndSettingsFlowsRender() {
        composeRule.onRoot().printToLog("NavigationSmokeTest.merged")
        composeRule.onRoot(useUnmergedTree = true).printToLog("NavigationSmokeTest.unmerged")
        listOf("home", "projects", "community", "blog", "settings").forEach { destination ->
            navigationItem(destination).assertIsDisplayed()
        }

        navigationItem("home").assertIsDisplayed()
        navigationItem("projects").performClick()
        waitForSelected("projects")
        waitForTextToDisappear("Quick access")

        navigationItem("community").performClick()
        waitForSelected("community")
        waitForText("Log in to interact.")

        navigationItem("blog").performClick()
        waitForSelected("blog")
        waitForTextToDisappear("Quick access")

        openSettings()

        composeRule.onNodeWithText("Customization").performScrollTo().performClick()
        composeRule.onNodeWithText("Uses Android 12+ dynamic colors when available.", substring = false).assertIsDisplayed()
        composeRule.onAllNodesWithText("Material You", substring = false).assertCountEquals(1)
        composeRule.onNodeWithText("AMOLED mode").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Navigation").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Floating").performScrollTo().performClick()
        composeRule.onNodeWithText("Back").performClick()

        waitForSelected("settings")
        navigationItem("projects").performClick()
        waitForTextToDisappear("Quick access")
        openSettings()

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
    fun connectionsSettingsShowsTheConfiguredGitHubProfile() {
        openSettings()
        composeRule.onNodeWithText("Connections", substring = false)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("github.com/luxjson", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("GitHub", substring = false).assertIsDisplayed()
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
        composeRule.onNodeWithTag("header-information").performClick()
        composeRule.onNodeWithText("luxjson development portfolio.", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("REPOSITORY", substring = false).assertIsDisplayed()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(5_000) {
            composeRule.onNodeWithText("REPOSITORY", substring = false).isNotDisplayed()
        }
        composeRule.onNodeWithText("Quick access").assertIsDisplayed()

        navigationItem("projects").performClick()
        waitForSelected("projects")
        composeRule.onNodeWithTag("header-information").performClick()
        composeRule.onNodeWithText("luxjson development portfolio.", substring = false).assertIsDisplayed()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(5_000) {
            composeRule.onNodeWithText("REPOSITORY", substring = false).isNotDisplayed()
        }
        composeRule.onNodeWithText("Selected projects from GitHub.", substring = false).assertIsDisplayed()
    }

}
