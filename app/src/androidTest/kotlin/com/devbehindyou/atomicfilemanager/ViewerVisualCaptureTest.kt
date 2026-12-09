package com.devbehindyou.atomicfilemanager

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.AtomicTheme
import com.devbehindyou.atomicfilemanager.data.backend.FileSystemBackend
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import com.devbehindyou.atomicfilemanager.ui.components.ArchivePreviewContent
import com.devbehindyou.atomicfilemanager.ui.components.TextEditorDialog
import com.devbehindyou.atomicfilemanager.ui.components.preview.MarkdownPreviewContent
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
class ViewerVisualCaptureTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun capturesEditorDocument() {
        withFixture(
            "equipment.js",
            { writeText("// Expedition notes\nconst destination = \"North ridge\";\n") },
        ) { file, _ ->
            TextEditorDialog(file, onDismiss = {})
        }.use {
            compose.waitUntil(15_000) {
                compose.onAllNodesWithTag("text_editor_field").fetchSemanticsNodes().isNotEmpty()
            }
            capture("viewer-editor")
            compose.onNodeWithTag("text_editor_field").performTextInput("// Draft\n")
            compose.onNodeWithContentDescription("Close editor").performClick()
            compose.onNodeWithContentDescription("Close without saving?").assertIsDisplayed()
            capture("viewer-editor-dirty-exit")
        }
    }

    @Test
    fun capturesMarkdownReadingAndRaw() {
        withFixture("Field notes.md", { writeText("# Field notes\n\nThe trail starts at dawn.\n") }) { file, app ->
            MarkdownPreviewContent(file, app.container)
        }.use {
            awaitText("Field notes")
            capture("viewer-markdown-reading")
            compose.onNodeWithContentDescription("Raw").performClick()
            awaitText("# Field notes")
            capture("viewer-markdown-raw")
        }
    }

    @Test
    fun capturesArchiveEntriesAndExtractionReview() {
        withFixture(
            "Expedition kit.zip",
            {
                ZipOutputStream(outputStream()).use { zip ->
                    zip.putNextEntry(ZipEntry("checklist.txt"))
                    zip.write("Owned visual fixture".toByteArray())
                    zip.closeEntry()
                }
            },
        ) { file, app ->
            ArchivePreviewContent(file, app.container)
        }.use {
            awaitText("checklist.txt")
            compose.onNodeWithText("Size unavailable").assertIsDisplayed()
            capture("viewer-archive-entries")
            compose.onNodeWithTag("archive_extract").assertIsDisplayed().performClick()
            compose.onNodeWithContentDescription("Review extraction").assertIsDisplayed()
            capture("viewer-archive-review")
            compose.onNodeWithContentDescription("Choose extraction folder").performScrollTo().performClick()
            compose.onNodeWithContentDescription("Use this folder").assertExists()
            capture("viewer-archive-destination")
        }
    }

    private fun withFixture(
        filename: String,
        write: File.() -> Unit,
        content: @Composable (FileNode, AtomicApp) -> Unit,
    ): AutoCloseable {
        requireRevampVisualEmulator()
        val app = compose.activity.application as AtomicApp
        val directory = Files.createTempDirectory(app.cacheDir.toPath(), "revamp-viewer-").toFile()
        val source = File(directory, filename)
        val cleanup =
            AutoCloseable {
                check(source.delete() || !source.exists())
                check(directory.delete())
            }
        try {
            source.write()
            val node = runBlocking { FileSystemBackend(app).getNode(FileNodeId.file(source.absolutePath)) }
            val file = (node as FileResult.Success).value
            val config = compose.activity.resources.configuration
            val dark = config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            compose.setContent {
                AtomicTheme(darkTheme = dark, wallpaperAccent = false) {
                    Column(Modifier.fillMaxSize().background(Atomic.colors.background)) { content(file, app) }
                }
            }
            return cleanup
        } catch (failure: Throwable) {
            cleanup.close()
            throw failure
        }
    }

    private fun awaitText(text: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        captureRevampVisual(name, compose.activity.resources.configuration)
    }
}
