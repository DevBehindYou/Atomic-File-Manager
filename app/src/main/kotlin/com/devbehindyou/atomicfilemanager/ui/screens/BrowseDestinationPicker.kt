package com.devbehindyou.atomicfilemanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devbehindyou.atomicfilemanager.AppContainer
import com.devbehindyou.atomicfilemanager.AtomicApp
import com.devbehindyou.atomicfilemanager.R
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicChip
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicLoading
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicShape
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.core.designsystem.icons.AtomicIcons
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicFileRow
import com.devbehindyou.atomicfilemanager.core.designsystem.organisms.AtomicSheet
import com.devbehindyou.atomicfilemanager.domain.model.FileError
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import com.devbehindyou.atomicfilemanager.domain.model.StorageType
import com.devbehindyou.atomicfilemanager.domain.model.StorageVolumeInfo
import com.devbehindyou.atomicfilemanager.ui.components.BreadcrumbItem
import com.devbehindyou.atomicfilemanager.ui.components.NewFolderDialog
import com.devbehindyou.atomicfilemanager.ui.util.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun BrowseDestinationPicker(
    clip: ClipboardState,
    initial: BrowseUiState,
    volumes: List<StorageVolumeInfo>,
    onConfirm: (FileNodeId) -> Boolean,
    onDismiss: () -> Unit,
) {
    val path = initial.breadcrumbs.takeIf { it.lastOrNull()?.path == initial.currentFolderId.raw }
    val copy = clip.operation == ClipboardOp.COPY
    val summary = if (copy) R.plurals.destination_copy_count else R.plurals.destination_move_count
    DirectoryDestinationPicker(
        initialPath = path ?: listOf(BreadcrumbItem(initial.currentFolderName, initial.currentFolderId.raw)),
        volumes = volumes,
        title = stringResource(R.string.destination_title),
        confirmLabel = stringResource(if (copy) R.string.destination_copy else R.string.destination_move),
        accepts = { folder, id -> canUseDestination(folder, id, clip) },
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        AtomicText(
            pluralStringResource(summary, clip.items.size, clip.items.size),
            AtomicTextRole.Name,
            Modifier.fillMaxWidth().background(Atomic.colors.surfaceInset, AtomicShape.sm).padding(AtomicSpacing.s12),
        )
        clip.sourceLabel?.let {
            AtomicText(stringResource(R.string.destination_from, it), AtomicTextRole.BodySecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DirectoryDestinationPicker(
    initialPath: List<BreadcrumbItem>,
    volumes: List<StorageVolumeInfo>,
    title: String,
    confirmLabel: String,
    accepts: (FileNode?, FileNodeId) -> Boolean,
    onConfirm: (FileNodeId) -> Boolean,
    onDismiss: () -> Unit,
    allowNewFolder: Boolean = false,
    intro: @Composable () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as AtomicApp
    val container = app.container
    val scope = rememberCoroutineScope()
    var path by remember { mutableStateOf(initialPath) }
    var attempt by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    var confirmFailed by remember { mutableStateOf(false) }
    var newFolderParent by remember { mutableStateOf<FileNode?>(null) }
    var creating by remember { mutableStateOf(false) }
    var creationError by remember { mutableStateOf<String?>(null) }
    val destination = FileNodeId(path.last().path)
    val currentVolume = currentStorageVolume(volumes, destination, path)
    val available = volumes.filter { it.isMounted && it.rootNodeId != null && !it.requiresGrant }

    fun changePath(next: List<BreadcrumbItem>) {
        path = next
        confirmFailed = false
    }

    val parent = newFolderParent
    if (parent != null) {
        val removable = parent.storageType == StorageType.SD_CARD || parent.storageType == StorageType.USB
        NewFolderDialog(
            onDismiss = { newFolderParent = null },
            parentName = parent.displayName,
            removable = removable,
            submitting = creating,
            creationError = creationError,
            onConfirm = { name ->
                if (!creating) {
                    creating = true
                    creationError = null
                    scope.launch {
                        try {
                            when (val result = createLocalDestination(container, parent.id, name, accepts)) {
                                is FileResult.Success -> {
                                    val created = result.value
                                    changePath(path + BreadcrumbItem(created.displayName, created.id.raw))
                                    newFolderParent = null
                                }
                                is FileResult.Failure -> creationError = result.error.browseMessage()
                            }
                        } finally {
                            creating = false
                        }
                    }
                }
            },
        )
        return
    }

    AtomicSheet(label = title, onDismiss = onDismiss) {
        intro()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8)) {
            available.forEach { volume ->
                key(volume.id) {
                    AtomicChip(
                        label = volume.label,
                        selected = volume.id == currentVolume?.id,
                        onSelectedChange = {
                            changePath(listOf(BreadcrumbItem(volume.label, checkNotNull(volume.rootNodeId).raw)))
                        },
                        modifier = Modifier.testTag("destination_volume_" + volume.id),
                        enabled = !checking,
                    )
                }
            }
        }
        AtomicText(path.joinToString(" / ") { it.name }, AtomicTextRole.Name, Modifier.testTag("destination_path"))
        currentVolume?.takeIf { it.totalBytes > 0 }?.let {
            AtomicText(
                stringResource(R.string.destination_available, FileUtils.formatBytes(it.freeBytes)),
                AtomicTextRole.MonoMeta,
            )
        }
        if (path.size > 1) {
            AtomicButton(
                stringResource(R.string.destination_parent),
                onClick = { changePath(path.dropLast(1)) },
                enabled = !checking,
                variant = AtomicButtonVariant.Text,
                leadingIcon = AtomicIcons.Back,
            )
        }
        key(destination, attempt) {
            val loadedFolder by produceState<FileResult<FileNode>?>(null) {
                value = container.getNodeUseCase(destination)
            }
            val folder = (loadedFolder as? FileResult.Success)?.value
            val listing by produceState<DestinationFolders?>(null) {
                val folders = linkedMapOf<FileNodeId, FileNode>()
                var failed = false
                container.getDirectoryListingUseCase(destination).collect { batch ->
                    when (batch) {
                        is FileResult.Success ->
                            batch.value.filter { it.isDirectory && it.access.readable }
                                .forEach { folders[it.id] = it }
                        is FileResult.Failure -> failed = true
                    }
                }
                value = DestinationFolders(folders.values.toList(), failed)
            }
            if (allowNewFolder && folder != null && canCreateLocalDestination(container, destination)) {
                AtomicButton(
                    stringResource(R.string.archive_destination_new_folder),
                    onClick = {
                        creationError = null
                        newFolderParent = folder
                    },
                    enabled = !checking && accepts(folder, destination),
                    variant = AtomicButtonVariant.Ghost,
                )
            }
            DestinationFolderList(listing, enabled = !checking, onRetry = { attempt++ }) { next ->
                changePath(path + BreadcrumbItem(next.displayName, next.id.raw))
            }
            if (confirmFailed || (loadedFolder != null && !accepts(folder, destination))) {
                AtomicText(stringResource(R.string.destination_unavailable), AtomicTextRole.BodySecondary)
            }
            AtomicButton(
                confirmLabel,
                onClick = {
                    if (!checking) {
                        checking = true
                        scope.launch {
                            try {
                                val verified = (container.getNodeUseCase(destination) as? FileResult.Success)?.value
                                if (accepts(verified, destination) && onConfirm(destination)) {
                                    onDismiss()
                                } else {
                                    confirmFailed = true
                                }
                            } finally {
                                checking = false
                            }
                        }
                    }
                },
                enabled = !checking && listing?.failed == false && accepts(folder, destination),
                modifier = Modifier.fillMaxWidth().testTag("destination_confirm"),
            )
        }
    }
}

private fun canCreateLocalDestination(
    container: AppContainer,
    id: FileNodeId,
): Boolean =
    id.prefix == FileNodeId.Prefix.FILE && container.storageBackendSelector.forNode(id).capabilities.canCreate

private suspend fun createLocalDestination(
    container: AppContainer,
    parent: FileNodeId,
    name: String,
    accepts: (FileNode?, FileNodeId) -> Boolean,
): FileResult<FileNode> =
    withContext(Dispatchers.IO) {
        try {
            val verified = (container.getNodeUseCase(parent) as? FileResult.Success)?.value
            if (!canCreateLocalDestination(container, parent) || !accepts(verified, parent)) {
                return@withContext FileResult.Failure(FileError.InvalidDestination(name))
            }
            when (val result = container.createDirectoryUseCase(parent, name)) {
                is FileResult.Failure -> result
                is FileResult.Success -> {
                    val created = result.value
                    if (created.id != parent && created.parentId == parent && accepts(created, created.id)) {
                        result
                    } else {
                        FileResult.Failure(FileError.InvalidDestination(name))
                    }
                }
            }
        } catch (_: SecurityException) {
            FileResult.Failure(FileError.AccessDenied(name))
        }
    }

internal fun canUseDestination(
    folder: FileNode?,
    id: FileNodeId,
    clip: ClipboardState,
): Boolean =
    folder != null && folder.id == id && folder.isDirectory && folder.access.writable && clip.items.none { it.id == id }

private data class DestinationFolders(
    val folders: List<FileNode>,
    val failed: Boolean,
)

@Composable
private fun DestinationFolderList(
    listing: DestinationFolders?,
    enabled: Boolean,
    onRetry: () -> Unit,
    onOpen: (FileNode) -> Unit,
) {
    when {
        listing == null -> AtomicLoading(stringResource(R.string.destination_loading))
        listing.failed ->
            AtomicButton(
                stringResource(R.string.action_retry),
                onClick = onRetry,
                enabled = enabled,
                variant = AtomicButtonVariant.Ghost,
            )
        listing.folders.isEmpty() ->
            AtomicText(stringResource(R.string.destination_no_folders), AtomicTextRole.BodySecondary)
        else ->
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                items(listing.folders, key = { it.id.raw }) { child ->
                    AtomicFileRow(
                        name = child.displayName,
                        meta = stringResource(R.string.destination_folder),
                        icon = AtomicIcons.FolderOpen,
                        onClick = { if (enabled) onOpen(child) },
                    )
                }
            }
    }
}
