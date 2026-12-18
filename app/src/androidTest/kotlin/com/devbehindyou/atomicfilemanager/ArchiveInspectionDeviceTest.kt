package com.devbehindyou.atomicfilemanager

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devbehindyou.atomicfilemanager.core.designsystem.AtomicTheme
import com.devbehindyou.atomicfilemanager.data.backend.FileSystemBackend
import com.devbehindyou.atomicfilemanager.domain.model.FileError
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import com.devbehindyou.atomicfilemanager.domain.usecase.InspectArchiveUseCase
import com.devbehindyou.atomicfilemanager.ui.components.ArchiveContents
import com.devbehindyou.atomicfilemanager.ui.components.ArchivePreviewContent
import kotlinx.coroutines.runBlocking
import net.lingala.zip4j.io.outputstream.ZipOutputStream
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.file.Files

@RunWith(AndroidJUnit4::class)
class ArchiveInspectionDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun distinctTarPathsOpenAndDuplicatePathsFailWithoutChangingFiles() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val directory = Files.createTempDirectory(context.cacheDir.toPath(), "archive-inspection-").toFile()
            try {
                val paths = listOf("first/readme.txt", "second/readme.txt")
                val valid = File(directory, "valid.tar")
                val duplicate = File(directory, "duplicate.tar")
                val sentinel = File(directory, "sentinel.txt")
                writeTar(valid, paths)
                writeTar(duplicate, listOf(paths.first(), paths.first()))
                sentinel.writeText("untouched")
                val originalValid = valid.readBytes()
                val originalDuplicate = duplicate.readBytes()
                val originalSentinel = sentinel.readBytes()
                val backend = FileSystemBackend(context)
                val inspect = InspectArchiveUseCase { backend }

                val listed = inspect(FileNodeId.file(valid.absolutePath))
                assertTrue("Distinct paths should be listed: $listed", listed is FileResult.Success)
                assertEquals(paths, (listed as FileResult.Success).value.map { it.path })
                val rejected = inspect(FileNodeId.file(duplicate.absolutePath))
                assertTrue("Duplicate paths should be rejected: $rejected", rejected is FileResult.Failure)
                assertTrue((rejected as FileResult.Failure).error is FileError.SuspiciousArchive)

                assertArrayEquals(originalValid, valid.readBytes())
                assertArrayEquals(originalDuplicate, duplicate.readBytes())
                assertArrayEquals(originalSentinel, sentinel.readBytes())
                assertEquals(setOf(valid.name, duplicate.name, sentinel.name), directory.list()?.toSet())
            } finally {
                directory.deleteRecursively()
            }
        }

    @Test
    fun realTarFoldersNavigateAndEachFileShowsItsExactPath() {
        val context = compose.activity.applicationContext
        val source = File.createTempFile("archive-navigation-", ".tar", context.cacheDir)
        try {
            writeTar(source, listOf("first/readme.txt", "second/readme.txt", "top.txt"))
            val original = source.readBytes()
            val backend = FileSystemBackend(context)
            val inspected = runBlocking { InspectArchiveUseCase { backend }(FileNodeId.file(source.absolutePath)) }
            val entries = (inspected as FileResult.Success).value

            compose.setContent {
                AtomicTheme(darkTheme = true, wallpaperAccent = false) { ArchiveContents(entries) }
            }
            awaitEntry("first")
            compose.onNodeWithContentDescription("Search this archive folder").performClick()
            val query = compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("archive_search_query")))
            query.performTextInput("no-match")
            awaitEntry("No matching entries in this folder.")
            compose.onNodeWithText("first").assertDoesNotExist()
            compose.onNodeWithContentDescription("Close archive search").performClick()
            awaitEntry("first")
            compose.onNodeWithText("first").performClick()
            awaitEntry("readme.txt")
            compose.onNodeWithText("top.txt").assertDoesNotExist()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            awaitEntry("second")
            compose.onNodeWithText("second").performClick()
            awaitEntry("readme.txt")
            compose.onNodeWithText("readme.txt").performClick()
            compose.onNodeWithText("second/readme.txt").assertIsDisplayed()
            assertArrayEquals(original, source.readBytes())
        } finally {
            assertTrue(source.delete() || !source.exists())
        }
    }

    @Test
    fun encryptedArchiveReviewCanCreateAndSelectAFolderWithoutExtracting() {
        val app = compose.activity.application as AtomicApp
        val directory = Files.createTempDirectory(app.cacheDir.toPath(), "archive-review-").toFile()
        val source = File(directory, "review.zip")
        val chosenFolder = File(directory, "Selected destination")
        val newFolder = File(chosenFolder, "New extraction folder")
        val password = "local-test-password"
        try {
            check(chosenFolder.mkdir())
            writeEncryptedZip(source, password)
            val original = source.readBytes()
            val preview = runBlocking { FileSystemBackend(app).getNode(FileNodeId.file(source.absolutePath)) }
            val node = (preview as FileResult.Success).value
            compose.setContent {
                AtomicTheme(darkTheme = true, wallpaperAccent = false) {
                    Column { ArchivePreviewContent(node, app.container) }
                }
            }
            awaitTag("archive_password")
            compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("archive_password")))
                .performTextInput(password)
            compose.onNodeWithTag("archive_password_open").performClick()
            awaitTag("archive_extract")
            compose.onNodeWithTag("archive_extract").performClick()
            compose.onNodeWithContentDescription("Review extraction").assertIsDisplayed()
            val leading = compose.onNodeWithTag("archive_review_leading").fetchSemanticsNode().boundsInRoot
            val trailing = compose.onNodeWithTag("archive_review_trailing").fetchSemanticsNode().boundsInRoot
            val title = compose.onNodeWithTag("archive_review_heading").fetchSemanticsNode().boundsInRoot
            assertEquals(
                "Extraction review title is centered",
                (leading.right + trailing.left) / 2f,
                title.center.x,
                1f,
            )
            awaitEntry(directory.name)
            awaitEnabled("Extract here")
            compose.onNodeWithContentDescription("Choose extraction folder").performScrollTo().performClick()
            awaitEntry(chosenFolder.name)
            compose.onNodeWithText(chosenFolder.name).performScrollTo().performClick()
            awaitEnabled("Use this folder")
            compose.onNodeWithContentDescription("New folder").performScrollTo().performClick()
            compose.onNodeWithTag("cancel_create_folder_button").performScrollTo().performClick()
            awaitEnabled("Use this folder")
            assertEquals(emptySet<String>(), chosenFolder.list()?.toSet())

            compose.onNodeWithContentDescription("New folder").performScrollTo().performClick()
            awaitTag("new_folder_input")
            compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("new_folder_input")))
                .performTextInput(newFolder.name)
            compose.onNodeWithTag("confirm_create_folder_button").performScrollTo().performClick()
            awaitEnabled("Use this folder")
            compose.onNodeWithTag("destination_path").assertTextContains(newFolder.name, substring = true)
            assertTrue(newFolder.isDirectory)
            compose.onNodeWithContentDescription("Use this folder").performScrollTo().performClick()
            compose.onNodeWithContentDescription("Review extraction").assertIsDisplayed()
            awaitEntry(newFolder.name)
            awaitEnabled("Extract here")
            compose.onNodeWithContentDescription("Cancel").performScrollTo().performClick()
            compose.onNodeWithContentDescription("Review extraction").assertDoesNotExist()
            compose.onNodeWithTag("archive_extract").performClick()
            compose.onNodeWithContentDescription("Close extraction review").assertIsDisplayed().performClick()
            compose.onNodeWithContentDescription("Review extraction").assertDoesNotExist()
            assertEquals(setOf(source.name, chosenFolder.name), directory.list()?.toSet())
            assertEquals(setOf(newFolder.name), chosenFolder.list()?.toSet())
            assertEquals(emptySet<String>(), newFolder.list()?.toSet())
            assertArrayEquals(original, source.readBytes())
        } finally {
            assertTrue(source.delete() || !source.exists())
            assertTrue("Unexpected outputs must be retained", newFolder.delete() || !newFolder.exists())
            assertTrue("Unexpected outputs must be retained", chosenFolder.delete() || !chosenFolder.exists())
            assertTrue("Unexpected outputs must be retained", directory.delete())
        }
    }

    private fun awaitEnabled(label: String) {
        compose.waitUntil(10_000) {
            val node = compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().singleOrNull()
            node != null && !node.config.contains(SemanticsProperties.Disabled)
        }
        compose.onNodeWithContentDescription(label).assertIsEnabled()
    }

    private fun awaitTag(tag: String) {
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun awaitEntry(name: String) {
        compose.waitUntil(10_000) { compose.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun writeTar(
        file: File,
        paths: List<String>,
    ) {
        val bytes = "fixture".toByteArray()
        TarArchiveOutputStream(file.outputStream()).use { tar ->
            for (path in paths) {
                val entry = TarArchiveEntry(path)
                entry.size = bytes.size.toLong()
                tar.putArchiveEntry(entry)
                tar.write(bytes)
                tar.closeArchiveEntry()
            }
        }
    }

    private fun writeEncryptedZip(
        file: File,
        password: String,
    ) {
        val parameters =
            ZipParameters().apply {
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.AES
                aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                fileNameInZip = "fixture.txt"
            }
        ZipOutputStream(file.outputStream(), password.toCharArray()).use { zip ->
            zip.putNextEntry(parameters)
            zip.write("owned fixture".toByteArray())
            zip.closeEntry()
        }
    }
}
