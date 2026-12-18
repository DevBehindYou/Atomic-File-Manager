package com.devbehindyou.atomicfilemanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.devbehindyou.atomicfilemanager.AtomicApp
import com.devbehindyou.atomicfilemanager.R
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicLoading
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.core.designsystem.organisms.AtomicSheet
import com.devbehindyou.atomicfilemanager.data.volume.StorageVolumes
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import com.devbehindyou.atomicfilemanager.ui.screens.DirectoryDestinationPicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ArchiveExtractionReview(
    source: FileNode,
    destination: FileNodeId,
    entryCount: Int,
    loadNode: suspend (FileNodeId) -> FileResult<FileNode>,
    supportsExtraction: (FileNodeId) -> Boolean,
    onConfirm: (FileNodeId) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var target by remember(source.id, destination) { mutableStateOf(destination) }
    var choosingFolder by remember { mutableStateOf(false) }
    val loaded by produceState<FileResult<FileNode>?>(null, target) {
        value = null
        value = loadNode(target)
    }
    val folder = (loaded as? FileResult.Success)?.value?.takeIf { it.isWritableFolder(target) }
    var checking by remember { mutableStateOf(false) }
    var reviewError by remember(target) { mutableStateOf<Int?>(null) }
    if (choosingFolder) {
        val app = LocalContext.current.applicationContext as AtomicApp
        val volumes by produceState(emptyList(), app) {
            value = withContext(Dispatchers.IO) { StorageVolumes.enumerate(app) }
        }
        val currentLabel = folder?.displayName ?: stringResource(R.string.archive_extraction_current_folder)
        DirectoryDestinationPicker(
            initialPath = listOf(BreadcrumbItem(currentLabel, target.raw)),
            volumes = volumes,
            title = stringResource(R.string.archive_extraction_choose_folder),
            confirmLabel = stringResource(R.string.archive_extraction_use_folder),
            accepts = { candidate, id -> candidate?.isWritableFolder(id) == true && supportsExtraction(id) },
            onConfirm = {
                target = it
                reviewError = null
                true
            },
            onDismiss = { choosingFolder = false },
            allowNewFolder = true,
        )
        return
    }
    val title = stringResource(R.string.archive_extraction_review)
    AtomicSheet(
        label = title,
        onDismiss = onDismiss,
        header = {
            BalancedPopupHeader(
                title = title,
                closeDescription = stringResource(R.string.archive_extraction_close_review),
                onClose = onDismiss,
                testTagPrefix = "archive_review",
                buttonVariant = AtomicIconButtonVariant.Inset,
            )
        },
    ) {
        AtomicText(source.displayName, AtomicTextRole.Name)
        AtomicText(
            pluralStringResource(R.plurals.archive_entry_count, entryCount, entryCount),
            AtomicTextRole.BodySecondary,
        )
        AtomicText(stringResource(R.string.archive_extraction_keeps_source), AtomicTextRole.BodySecondary)
        Column(verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8)) {
            AtomicText(stringResource(R.string.archive_extraction_destination), AtomicTextRole.Name)
            if (loaded == null) AtomicLoading(stringResource(R.string.destination_loading))
            if (folder != null) AtomicText(folder.displayName, AtomicTextRole.Body)
            AtomicButton(
                stringResource(R.string.archive_extraction_choose_folder),
                onClick = { choosingFolder = true },
                enabled = !checking,
                variant = AtomicButtonVariant.Ghost,
            )
        }
        val problem = reviewError
        when {
            problem != null ->
                AtomicText(stringResource(problem), AtomicTextRole.BodySecondary, color = Atomic.colors.error)
            loaded != null && (folder == null || !supportsExtraction(target)) ->
                AtomicText(stringResource(R.string.destination_unavailable), AtomicTextRole.BodySecondary)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
            verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
        ) {
            AtomicButton(
                stringResource(R.string.archive_extraction_cancel),
                onClick = onDismiss,
                variant = AtomicButtonVariant.Ghost,
            )
            AtomicButton(
                stringResource(R.string.archive_extraction_confirm),
                enabled = folder != null && supportsExtraction(target) && !checking && reviewError == null,
                onClick = {
                    if (!checking) {
                        checking = true
                        scope.launch {
                            try {
                                val currentSource = (loadNode(source.id) as? FileResult.Success)?.value
                                val currentFolder = (loadNode(target) as? FileResult.Success)?.value
                                currentCoroutineContext().ensureActive()
                                when {
                                    !source.matchesInspectedArchive(currentSource) ->
                                        reviewError = R.string.archive_extraction_source_changed
                                    currentFolder == null || !currentFolder.isWritableFolder(target) ||
                                        !supportsExtraction(target) ||
                                        currentFolder.displayName != folder?.displayName ->
                                        reviewError = R.string.archive_extraction_destination_changed
                                    else -> onConfirm(target)
                                }
                            } finally {
                                checking = false
                            }
                        }
                    }
                },
            )
        }
    }
}

private fun FileNode.isWritableFolder(expectedId: FileNodeId): Boolean =
    id == expectedId && isDirectory && access.writable

private fun FileNode.matchesInspectedArchive(current: FileNode?): Boolean =
    current != null && current.id == id && current.parentId == parentId &&
        current.size == size && current.modifiedAt == modifiedAt && !current.isDirectory && current.access.readable
