package com.devbehindyou.atomicfilemanager.ui.components.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devbehindyou.atomicfilemanager.R
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicShape
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSize
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing

private val markdownReadingWidth = 780.dp
private val markdownModesWidth = 260.dp

@Composable
internal fun MarkdownReadingLayout(
    reading: Boolean,
    onModeChange: (Boolean) -> Unit,
    previewLines: Int,
    truncated: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = AtomicSpacing.s16, vertical = AtomicSpacing.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
    ) {
        Row(
            Modifier.widthIn(max = markdownModesWidth).fillMaxWidth()
                .background(Atomic.colors.surfaceInset, AtomicShape.pill)
                .selectableGroup()
                .padding(AtomicSpacing.s4),
            horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s4),
        ) {
            MarkdownModeButton(stringResource(R.string.markdown_reading_mode), reading) { onModeChange(true) }
            MarkdownModeButton(stringResource(R.string.markdown_raw_mode), !reading) { onModeChange(false) }
        }
        if (truncated) {
            AtomicText(
                stringResource(R.string.markdown_preview_truncated),
                AtomicTextRole.BodySecondary,
                Modifier.widthIn(max = markdownReadingWidth).fillMaxWidth(),
            )
        }
        Box(
            Modifier.widthIn(max = markdownReadingWidth).fillMaxWidth().weight(1f)
                .clip(AtomicShape.lg)
                .background(Atomic.colors.surfaceCard),
        ) {
            content()
        }
        AtomicText(
            pluralStringResource(R.plurals.markdown_preview_lines, previewLines, previewLines),
            AtomicTextRole.MonoMeta,
        )
    }
}

@Composable
private fun RowScope.MarkdownModeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Atomic.colors
    Box(
        Modifier.weight(1f)
            .heightIn(min = AtomicSize.touchTarget)
            .clip(AtomicShape.pill)
            .background(if (selected) colors.accent else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = AtomicSpacing.s8, vertical = AtomicSpacing.s4),
        contentAlignment = Alignment.Center,
    ) {
        AtomicText(
            label,
            AtomicTextRole.DisplayButton,
            color = if (selected) colors.onAccent else colors.content,
            textAlign = TextAlign.Center,
        )
    }
}
