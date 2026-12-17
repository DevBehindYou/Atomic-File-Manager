package com.devbehindyou.atomicfilemanager

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.devbehindyou.atomicfilemanager.core.designsystem.AtomicTheme
import com.devbehindyou.atomicfilemanager.core.navigation.StorageToolPage
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.StorageType
import com.devbehindyou.atomicfilemanager.domain.model.StorageVolumeInfo
import com.devbehindyou.atomicfilemanager.ui.screens.StorageToolScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorageAccessStatesDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun actionsFollowRemovableStorageAvailability() {
        val connected =
            StorageVolumeInfo(
                id = "connected",
                label = "Connected SD card",
                type = StorageType.SD_CARD,
                totalBytes = 100,
                freeBytes = 50,
                isRemovable = true,
                isMounted = true,
                rootNodeId = FileNodeId.file("/storage/fixture"),
                requiresGrant = false,
            )
        val disconnected =
            connected.copy(id = "disconnected", label = "Disconnected SD card", isMounted = false, rootNodeId = null)
        val unresolved =
            connected.copy(
                id = "unresolved",
                label = "Unresolved USB drive",
                type = StorageType.USB,
                rootNodeId = null,
                requiresGrant = true,
            )
        val hasAccess = mutableStateOf(false)
        var requestedVolume: StorageVolumeInfo? = null
        compose.setContent {
            AtomicTheme(darkTheme = true, wallpaperAccent = false) {
                StorageToolScreen(
                    page = StorageToolPage.STORAGE_ACCESS,
                    onBack = {},
                    volumes = listOf(disconnected, connected, unresolved),
                    hasStorageAccess = hasAccess.value,
                    onRequestStorageAccess = {},
                    onBrowseVolume = { requestedVolume = it },
                    onBrowseFolder = {},
                    onCompareFolders = { _, _ -> },
                    onOpenFolderCompare = {},
                    onOpenFiles = {},
                    onOpenTool = {},
                    onNotify = {},
                )
            }
        }

        compose.onNodeWithText("Not mounted. Reconnect this storage.").performScrollTo().assertExists()
        compose.onNodeWithText(disconnected.label).assert(!hasClickAction())
        compose.onNodeWithText(connected.label).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(connected, requestedVolume) }

        compose.onNodeWithText("Access required").assertExists()
        compose.onNodeWithText(unresolved.label).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(unresolved, requestedVolume)
            hasAccess.value = true
        }

        compose.onNodeWithText("Unavailable. Reconnect and try again.").assertExists()
        compose.onNodeWithText(unresolved.label).assert(!hasClickAction())
    }
}
