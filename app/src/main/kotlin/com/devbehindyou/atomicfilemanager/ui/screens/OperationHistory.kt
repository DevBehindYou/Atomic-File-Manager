package com.devbehindyou.atomicfilemanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devbehindyou.atomicfilemanager.R
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconTile
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicBorder
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicShape
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.core.designsystem.icons.AtomicIcons
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicFact
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicFactSheet
import com.devbehindyou.atomicfilemanager.core.designsystem.organisms.AtomicSheet
import com.devbehindyou.atomicfilemanager.data.database.room.OperationJournalEntity
import com.devbehindyou.atomicfilemanager.data.database.room.OperationJournalState
import com.devbehindyou.atomicfilemanager.domain.model.FileNodeId
import com.devbehindyou.atomicfilemanager.domain.model.OperationType
import com.devbehindyou.atomicfilemanager.ui.util.FileUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OperationHistoryCard(
    entry: OperationJournalEntity,
    onDetails: () -> Unit,
    onRunAgain: () -> Unit,
) {
    val colors = Atomic.colors
    val failed = entry.state == OperationJournalState.FAILED || entry.state == OperationJournalState.PARTIAL
    val icon =
        when (entry.type) {
            OperationType.COPY -> AtomicIcons.Copy
            OperationType.MOVE -> AtomicIcons.Move
            OperationType.COMPRESS, OperationType.EXTRACT -> AtomicIcons.Archive
            OperationType.DELETE, OperationType.TRASH -> AtomicIcons.Trash
            else -> AtomicIcons.Files
        }
    Column(
        Modifier.fillMaxWidth()
            .background(colors.surfaceCard, AtomicShape.lg)
            .border(AtomicBorder.rule, colors.borderHair, AtomicShape.lg)
            .padding(AtomicSpacing.s16),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s12)) {
            AtomicIconTile(icon, tint = if (failed) colors.error else colors.accentText)
            Column(Modifier.weight(1f)) {
                AtomicText(OperationText.historyTitle(entry), AtomicTextRole.Name)
                val timestamp = FileUtils.formatDate(entry.updatedAt)
                val progress = entry.itemProgress()?.let { "$timestamp · $it" } ?: timestamp
                AtomicText(progress, AtomicTextRole.MonoMeta)
            }
        }
        entry.errorMessage?.let { AtomicText(it, AtomicTextRole.BodySecondary, maxLines = 2, color = colors.error) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8)) {
            AtomicButton(
                stringResource(R.string.operation_details),
                onClick = onDetails,
                variant = AtomicButtonVariant.Ghost,
            )
            if (entry.sources.isNotEmpty()) {
                OperationText.action(entry.state)?.let { action ->
                    AtomicButton(action, onClick = onRunAgain, variant = AtomicButtonVariant.Ghost)
                }
            }
        }
    }
}

@Composable
internal fun OperationHistoryDetails(
    entry: OperationJournalEntity,
    onDismiss: () -> Unit,
) {
    val facts =
        buildList {
            add(AtomicFact(stringResource(R.string.operation_updated), FileUtils.formatDate(entry.updatedAt)))
            add(AtomicFact(stringResource(R.string.operation_source_count), OperationText.items(entry.sources.size)))
            if (entry.type != OperationType.MOVE_TO_PRIVATE) {
                entry.sources.firstOrNull()?.let {
                    val label =
                        if (entry.sources.size == 1) R.string.operation_source else R.string.operation_first_source
                    add(AtomicFact(stringResource(label), operationLocation(it)))
                }
                entry.destination?.let {
                    add(AtomicFact(stringResource(R.string.operation_destination), operationLocation(it)))
                }
            }
            entry.itemProgress()?.let {
                add(AtomicFact(stringResource(R.string.operation_items_processed), it))
            }
            if (entry.bytesTotal > 0 || entry.bytesDone > 0) {
                val done = FileUtils.formatBytes(entry.bytesDone)
                val total = entry.bytesTotal.takeIf { it > 0 }?.let { FileUtils.formatBytes(it) }
                val progress = if (total == null) done else "$done / $total"
                add(AtomicFact(stringResource(R.string.operation_data_processed), progress))
            }
            entry.errorMessage?.let { add(AtomicFact(stringResource(R.string.operation_error), it)) }
        }
    AtomicSheet(label = stringResource(R.string.operation_details), onDismiss = onDismiss) {
        AtomicText(OperationText.historyTitle(entry), AtomicTextRole.DisplayCard)
        AtomicFactSheet(facts)
        AtomicButton(stringResource(R.string.action_close), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

private fun OperationJournalEntity.itemProgress(): String? = if (itemsTotal > 0) "$itemsDone / $itemsTotal" else null

@Composable
private fun operationLocation(raw: String): String =
    when (FileNodeId(raw).prefix) {
        FileNodeId.Prefix.FILE -> raw.removePrefix(FileNodeId.Prefix.FILE.scheme)
        FileNodeId.Prefix.SAF -> stringResource(R.string.operation_linked_folder)
        FileNodeId.Prefix.USB -> stringResource(R.string.operation_usb_storage)
        FileNodeId.Prefix.FTP, FileNodeId.Prefix.FTPS, FileNodeId.Prefix.SFTP, FileNodeId.Prefix.SMB,
        FileNodeId.Prefix.WEBDAV,
        -> stringResource(R.string.operation_network_location)
        else -> stringResource(R.string.operation_provider_location)
    }
