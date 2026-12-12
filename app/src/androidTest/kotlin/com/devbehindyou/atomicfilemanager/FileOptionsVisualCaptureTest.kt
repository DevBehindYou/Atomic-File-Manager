package com.devbehindyou.atomicfilemanager

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileOptionsVisualCaptureTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturesFileOptionsAndItsSubmenus() {
        requireRevampVisualEmulator()

        compose.waitUntil(15_000) { compose.onAllNodesWithTag("tab_browse").fetchSemanticsNodes().isNotEmpty() }
        val screenWidth = compose.activity.resources.configuration.screenWidthDp
        val navigation = if (screenWidth >= 760) "nav_rail" else "bottom_nav_bar"
        compose.onNodeWithTag(navigation).assertIsDisplayed()
        compose.onNodeWithTag("tab_settings").assertIsDisplayed()
        capturePrimarySurfaces()
        compose.onNodeWithTag("tab_browse").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("file_list").fetchSemanticsNodes().isNotEmpty() }
        captureScreen("files")
        compose.onNodeWithTag("browse_options_button").performClick()
        compose.onNodeWithTag("browse_options_popup").assertIsDisplayed()
        capture("file-options")

        val submenus =
            listOf(
                Triple("View", "view", "Grid"),
                Triple("Sort by", "sort", "Date ascending"),
                Triple("Filter", "filter", "Folders only"),
            )
        for ((label, id, choice) in submenus) {
            compose.onNodeWithText(label).performScrollTo().performClick()
            compose.onNodeWithContentDescription("Back to file options").assertIsDisplayed()
            compose.onNodeWithText(choice).assertExists()
            capture(id)
            if (id == "filter") {
                compose.onNodeWithText("Archives").performScrollTo().assertIsDisplayed()
                capture("filter-end")
            }
            compose.onNodeWithContentDescription("Back to file options").performClick()
        }
        compose.onNodeWithText("Sort by").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close file options").performClick()
        compose.onNodeWithTag("browse_options_popup").assertDoesNotExist()
    }

    private fun capturePrimarySurfaces() {
        compose.onNodeWithTag("home_screen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Browse by type").assertExists()
        captureScreen("home")
        captureHomeCollectionsAndSearch()

        compose.onNodeWithTag("tasks_button").performClick()
        compose.onNodeWithContentDescription("Task history").performScrollTo().performClick()
        compose.onNodeWithTag("operations_screen").assertIsDisplayed()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Browse files").fetchSemanticsNodes().isNotEmpty()
        }
        captureScreen("tasks")
        compose.onNodeWithContentDescription("Browse files").performClick()
        compose.onNodeWithTag("operations_screen").assertDoesNotExist()
        compose.onNodeWithTag("browse_folder_title").assertIsDisplayed()

        compose.onNodeWithTag("tab_storage").performClick()
        compose.onNodeWithTag("storage_screen").assertIsDisplayed()
        compose.onNodeWithTag("storage_capacity_summary").assertIsDisplayed()
        captureScreen("storage")
        compose.onNodeWithTag("open_storage_intelligence_button").performScrollTo().performClick()
        compose.onNodeWithTag("storage_intelligence_screen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Analyze file types").assertExists()
        captureScreen("analysis")
        goBack()

        compose.onNodeWithTag("tab_settings").performClick()
        compose.onNodeWithTag("settings_screen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Make it yours").assertIsDisplayed()
        captureScreen("settings")
        captureAboutAndPlugins()
    }

    private fun captureAboutAndPlugins() {
        compose.onNodeWithTag("setting_link_about").performScrollTo().performClick()
        compose.onNodeWithTag("about_screen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Help & notices").assertExists()
        captureScreen("about-atomic")
        compose.onNodeWithTag("home_search_button").performClick()
        compose.onNodeWithTag("search_screen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("about_screen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("settings_screen").assertIsDisplayed()

        compose.onNodeWithTag("setting_link_plugins").performScrollTo().performClick()
        compose.onNodeWithTag("plugins_screen").assertIsDisplayed()
        compose.onNodeWithText("8 bundled tools").assertExists()
        compose.onNodeWithTag("tasks_button").assertIsDisplayed()
        compose.onNodeWithTag("home_palette_button").assertIsDisplayed()
        captureScreen("plugins")
        compose.onNodeWithTag("plugins_details_image").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Image viewer · v0.2").assertExists()
        capture("plugin-about", compose.onNodeWithTag("plugins_about_dialog"))
        compose.onNodeWithContentDescription("Back to plugins").performClick()
        compose.onNodeWithTag("plugins_about_dialog").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("settings_screen").assertIsDisplayed()
    }

    private fun captureHomeCollectionsAndSearch() {
        compose.onNodeWithTag("category_document").performScrollTo().performClick()
        captureAndReturnHome("category_screen", "category-documents")

        compose.onNodeWithContentDescription("View all").performScrollTo().performClick()
        captureAndReturnHome("recently_opened_screen", "recently-opened")

        compose.onNodeWithContentDescription("Manage").performScrollTo().performClick()
        captureAndReturnHome("pinned_locations_screen", "pinned-locations")

        compose.onNodeWithTag("home_search_button").performClick()
        captureAndReturnHome("search_screen", "search")
    }

    private fun captureAndReturnHome(
        tag: String,
        name: String,
    ) {
        compose.onNodeWithTag(tag).assertIsDisplayed()
        captureScreen(name)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag(tag).assertDoesNotExist()
        compose.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    private fun goBack() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }

    private fun captureScreen(name: String) = capture(name, compose.onRoot(), "surface")

    private fun capture(
        name: String,
        node: SemanticsNodeInteraction = compose.onNodeWithTag("browse_options_popup"),
        crop: String = "popup",
    ) {
        compose.waitForIdle()
        captureRevampVisual(name, compose.activity.resources.configuration, node, crop)
    }
}
