package com.devbehindyou.atomicfilemanager

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.devbehindyou.atomicfilemanager.core.designsystem.preview.AtomicComponentCatalog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogVisualCaptureTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun capturesComponentSectionsAndDialogs() {
        requireRevampVisualEmulator()
        val config = compose.activity.resources.configuration
        val dark = config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        compose.setContent { AtomicComponentCatalog(darkTheme = dark) }

        val sections =
            listOf(
                "Actions" to "catalog-actions",
                "Controls" to "catalog-controls",
                "Semantic colors" to "catalog-semantic-colors",
                "File families" to "catalog-file-families",
                "Feedback" to "catalog-feedback",
            )
        sections.forEach { (label, file) ->
            compose.onNodeWithContentDescription(label).performScrollTo().assertIsDisplayed()
            capture(file)
            if (file == "catalog-semantic-colors") {
                compose.onNodeWithText("Blue").performScrollTo().assertIsDisplayed()
                capture("catalog-semantic-colors-end")
            }
        }

        compose.onNodeWithText("A folder name cannot contain a slash.").performScrollTo().assertIsDisplayed()
        capture("catalog-additional-states")

        val input = compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("catalog_sample_text")))
        val filter = compose.onNodeWithText("Filter").performScrollTo()
        filter.assertIsOff().performClick().assertIsOn()
        filter.performClick().assertIsOff()
        compose.onNodeWithText("Selected").assertIsOn()
        input.assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        val unselected = SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected)
        val file = compose.onNodeWithText("Field notes.pdf").performScrollTo()
        file.assert(unselected)
        file.performClick().assertIsSelected()
        file.performClick().assert(unselected)

        compose.onNodeWithContentDescription("Unavailable").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Open command sheet").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Done").assertIsDisplayed()
        capture("catalog-commands")
        compose.onNodeWithContentDescription("Done").performClick()

        compose.onNodeWithContentDescription("Open compact popup").performScrollTo().performClick()
        compose.onNodeWithTag("catalog_options").assertIsDisplayed()
        capture("catalog-popup")
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithTag("catalog_options").assertDoesNotExist()

        input.performScrollTo().performTextReplacement("Tickets/2026")
        input.assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "A folder name cannot contain a slash."))
        input.performTextReplacement("")
        input.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))

        val range = compose.onNodeWithContentDescription("Sample range").performScrollTo()
        range.performSemanticsAction(SemanticsActions.SetProgress) { update -> check(update(0.75f)) }
        range.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.75f, 0f..1f)),
        )
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        captureRevampVisual(name, compose.activity.resources.configuration)
    }
}
