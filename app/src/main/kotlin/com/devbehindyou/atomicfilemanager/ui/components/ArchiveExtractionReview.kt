package com.devbehindyou.atomicfilemanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.devbehindyou.atomicfilemanager.R
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicLoading
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicFact
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicFactSheet
import com.devbehindyou.atomicfilemanager.core.designsystem.organisms.AtomicSheet
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ArchiveExtractionReview(
    source: FileNode,
    destination: FileNodeId,
    entryCount: Int,
    loadNode: suspend (FileNodeId) -> FileResult<FileNode>,
    onConfirm: (FileNodeId) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val loaded by produceState<FileResult<FileNode>?>(null, destination) { value = loadNode(destination) }
    val folder = (loaded as? FileResult.Success)?.value?.takeIf { it.isWritableFolder(destination) }
    var checking by remember { mutableStateOf(false) }
    var reviewError by remember { mutableStateOf<Int?>(null) }
    AtomicSheet(label = stringResource(R.string.archive_extraction_review), onDismiss = onDismiss) {
        AtomicText(source.displayName, AtomicTextRole.Name)
        AtomicText(
            pluralStringResource(R.plurals.archive_entry_count, entryCount, entryCount),
            AtomicTextRole.BodySecondary,
        )
        if (loaded == null) AtomicLoading(stringResource(R.string.destination_loading))
        if (folder != null) {
            AtomicFactSheet(
                listOf(AtomicFact(stringResource(R.string.archive_extraction_destination), folder.displayName)),
            )
            AtomicText(stringResource(R.string.archive_extraction_keeps_source), AtomicTextRole.BodySecondary)
        }
        val problem = reviewError
        when {
            problem != null ->
                AtomicText(stringResource(problem), AtomicTextRole.BodySecondary, color = Atomic.colors.error)
            loaded != null && folder == null ->
                AtomicText(stringResource(R.string.destination_unavailable), AtomicTextRole.BodySecondary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8)) {
            AtomicButton(
                stringResource(R.string.archive_extraction_cancel),
                onClick = onDismiss,
                variant = AtomicButtonVariant.Ghost,
            )
            AtomicButton(
                stringResource(R.string.archive_extraction_confirm),
                enabled = folder != null && !checking && reviewError == null,
                onClick = {
                    if (!checking) {
                        checking = true
                        scope.launch {
                            try {
                                val currentSource = (loadNode(source.id) as? FileResult.Success)?.value
                                val currentFolder = (loadNode(destination) as? FileResult.Success)?.value
                                currentCoroutineContext().ensureActive()
                                when {
                                    !source.matchesInspectedArchive(currentSource) ->
                                        reviewError = R.string.archive_extraction_source_changed
                                    currentFolder == null || !currentFolder.isWritableFolder(destination) ||
                                        currentFolder.displayName != folder?.displayName ->
                                        reviewError = R.string.archive_extraction_destination_changed
                                    else -> onConfirm(destination)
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
