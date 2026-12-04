package com.devbehindyou.atomicfilemanager.ui.components

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.devbehindyou.atomicfilemanager.core.designsystem.AtomicTheme
import com.devbehindyou.atomicfilemanager.domain.model.AccessFlags
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import com.devbehindyou.atomicfilemanager.domain.model.StorageType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp", application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArchiveExtractionReviewComposeTest {
    @get:Rule val compose = createComposeRule()

    private val folder =
        FileNode(
            id = FileNodeId.file("/storage/Downloads"),
            name = "Downloads",
            displayName = "Downloads",
            mimeType = null,
            size = -1,
            modifiedAt = 0,
            isDirectory = true,
            isHidden = false,
            parentId = null,
            storageType = StorageType.INTERNAL_SHARED,
            access = AccessFlags.FULL,
            childCount = null,
            extras = null,
        )
    private val archive =
        folder.copy(
            id = FileNodeId.file("/storage/Downloads/Archive.zip"),
            name = "Archive.zip",
            displayName = "Archive.zip",
            isDirectory = false,
            size = 52,
            modifiedAt = 1000,
            parentId = folder.id,
        )
    private var publicationSupported = true
    private var currentFolder = folder
    private var currentArchive = archive
    private val accepted = mutableListOf<FileNodeId>()

    @Test
    fun cancelDoesNotSubmit() {
        show()
        compose.onNodeWithText("Downloads").assertIsDisplayed()
        compose.onNodeWithContentDescription("Cancel").performClick()
        compose.onNodeWithContentDescription("Review extraction").assertDoesNotExist()
        compose.runOnIdle { assertEquals(emptyList<FileNodeId>(), accepted) }
    }

    @Test
    fun confirmSubmitsTheReviewedFolder() {
        show()
        confirm().assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(listOf(folder.id), accepted) }
    }

    @Test
    fun confirmRejectsFolderThatLostWriteAccess() {
        show()
        confirm().assertIsEnabled()
        compose.runOnIdle { currentFolder = folder.copy(access = AccessFlags.READ_ONLY) }
        confirm().performClick()
        compose.onNodeWithText("The destination changed", substring = true).assertIsDisplayed()
        confirm().assertIsNotEnabled()
        compose.runOnIdle { assertEquals(emptyList<FileNodeId>(), accepted) }
    }

    @Test
    fun confirmRejectsChangedArchive() {
        show()
        confirm().assertIsEnabled()
        compose.runOnIdle { currentArchive = archive.copy(modifiedAt = 2000) }
        confirm().performClick()
        compose.onNodeWithText("The archive changed", substring = true).assertIsDisplayed()
        confirm().assertIsNotEnabled()
        compose.runOnIdle { assertEquals(emptyList<FileNodeId>(), accepted) }
    }

    @Test
    fun confirmRejectsPublicationWhenTheDestinationCannotRename() {
        show()
        confirm().assertIsEnabled()
        compose.runOnIdle { publicationSupported = false }
        confirm().performClick()
        compose.onNodeWithText("The destination changed", substring = true).assertIsDisplayed()
        confirm().assertIsNotEnabled()
        compose.runOnIdle { assertEquals(emptyList<FileNodeId>(), accepted) }
    }

    private fun confirm() = compose.onNodeWithContentDescription("Extract here")

    private fun show() {
        val open = mutableStateOf(true)
        compose.setContent {
            AtomicTheme(darkTheme = false, wallpaperAccent = false) {
                if (open.value) {
                    ArchiveExtractionReview(
                        source = archive,
                        destination = folder.id,
                        entryCount = 4,
                        loadNode = { id -> FileResult.Success(if (id == folder.id) currentFolder else currentArchive) },
                        supportsExtraction = { publicationSupported },
                        onConfirm = {
                            accepted += it
                            open.value = false
                        },
                        onDismiss = { open.value = false },
                    )
                }
            }
        }
    }
}
