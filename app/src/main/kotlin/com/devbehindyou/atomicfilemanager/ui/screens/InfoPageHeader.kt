package com.devbehindyou.atomicfilemanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicPushedHeader

@Composable
internal fun InfoPageHeader(
    onBack: () -> Unit,
    title: String,
    actions: @Composable RowScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val separateActions = maxWidth < 380.dp || LocalDensity.current.fontScale > 1.25f
        Column {
            AtomicPushedHeader(
                onBack = onBack,
                title = title,
                backVariant = AtomicIconButtonVariant.Bare,
                actions = if (separateActions) ({}) else actions,
            )
            if (separateActions) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = AtomicSpacing.screenMargin),
                    horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s4, Alignment.End),
                    content = actions,
                )
            }
        }
    }
}
