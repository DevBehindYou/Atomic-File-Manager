package com.devbehindyou.atomicfilemanager

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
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
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FileOptionsVisualCaptureTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturesFileOptionsAndItsSubmenus() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captureAtomicFileOptions") == "true")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val emulatorCheck = instrumentation.uiAutomation.executeShellCommand("getprop ro.kernel.qemu")
        val isEmulator =
            ParcelFileDescriptor.AutoCloseInputStream(emulatorCheck).bufferedReader().use {
                it.readText().trim() == "1"
            }
        assumeTrue(isEmulator)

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
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val destination = File(instrumentation.targetContext.filesDir, "atomic-file-options-visual")
        check(destination.isDirectory || destination.mkdir())
        // Synchronize the composed pixels before taking the display screenshot.
        val rendered = node.captureToImage().asAndroidBitmap()
        try {
            File(destination, "$name-$crop.png").outputStream().use {
                check(rendered.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            rendered.recycle()
        }
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            File(destination, "$name.png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            val config = compose.activity.resources.configuration
            val details =
                listOf(
                    "widthDp=${config.screenWidthDp}",
                    "heightDp=${config.screenHeightDp}",
                    "densityDpi=${config.densityDpi}",
                    "fontScale=${config.fontScale}",
                    "orientation=${config.orientation}",
                    "uiMode=${config.uiMode}",
                    "bitmapPx=${bitmap.width}x${bitmap.height}",
                )
            File(destination, "$name.txt").writeText(details.joinToString("\n", postfix = "\n"))
        } finally {
            bitmap.recycle()
        }
    }
}
