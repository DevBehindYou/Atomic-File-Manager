package com.devbehindyou.atomicfilemanager.ui.screens

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.devbehindyou.atomicfilemanager.core.designsystem.AtomicTheme
import com.devbehindyou.atomicfilemanager.data.database.room.OperationJournalState
import com.devbehindyou.atomicfilemanager.data.database.room.toJournalEntry
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.FileOperation
import com.devbehindyou.atomicfilemanager.domain.model.OperationId
import com.devbehindyou.atomicfilemanager.domain.model.OperationOptions
import com.devbehindyou.atomicfilemanager.domain.model.OperationType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp", application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OperationHistoryComposeTest {
    @get:Rule val compose = createComposeRule()

    private val destination = FileNodeId.saf("content://example.test/tree/provider-id")
    private val operation =
        FileOperation(
            id = OperationId("fixture-copy"),
            type = OperationType.COPY,
            sources = listOf(FileNodeId.file("/storage/Camera/a.jpg")),
            destination = destination,
            options = OperationOptions(),
            createdAt = 0L,
        )

    @Test
    fun failedEntryOpensReadOnlyDetailsAndRetryRemainsSeparate() {
        val entry =
            operation.toJournalEntry(OperationJournalState.FAILED)
                .copy(itemsTotal = 1, errorMessage = "Storage full")
        val details = mutableStateOf(false)
        var retries = 0
        compose.setContent {
            AtomicTheme(darkTheme = true, wallpaperAccent = false) {
                OperationHistoryCard(entry, onDetails = { details.value = true }, onRunAgain = { retries++ })
                if (details.value) OperationHistoryDetails(entry, onDismiss = { details.value = false })
            }
        }

        compose.onNodeWithContentDescription("Task details").performClick()
        compose.onNodeWithText("Linked folder").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0 / 1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(destination.raw).assertDoesNotExist()
        compose.onNodeWithContentDescription("Close").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(0, retries) }
        compose.onNodeWithContentDescription("Retry").performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun completedEntryOffersDetailsWithoutRetry() {
        compose.setContent {
            AtomicTheme(darkTheme = false, wallpaperAccent = false) {
                OperationHistoryCard(operation.toJournalEntry(OperationJournalState.COMPLETED), {}, {})
            }
        }
        compose.onNodeWithText("Copy 1 item · done").assertIsDisplayed()
        compose.onNodeWithContentDescription("Task details").assertIsDisplayed()
        compose.onNodeWithContentDescription("Retry").assertDoesNotExist()
        compose.onNodeWithContentDescription("Resume").assertDoesNotExist()
    }

    @Test
    fun privateMoveDetailsOmitSourceAndDestination() {
        val entry = operation.copy(type = OperationType.MOVE_TO_PRIVATE).toJournalEntry(OperationJournalState.COMPLETED)
        compose.setContent {
            AtomicTheme(darkTheme = false, wallpaperAccent = false) {
                OperationHistoryDetails(entry, onDismiss = {})
            }
        }
        compose.onNodeWithContentDescription("Hide 1 item · done").assertIsDisplayed()
        compose.onNodeWithContentDescription("Items requested").assertIsDisplayed()
        compose.onNodeWithText("/storage/Camera/a.jpg").assertDoesNotExist()
        compose.onNodeWithText("Linked folder").assertDoesNotExist()
    }
}
