package com.devbehindyou.atomicfilemanager.core.designsystem.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.AtomicTheme
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicCheckbox
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicFilterPill
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconTile
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicLoading
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicMeter
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicProgressBar
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicSlider
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicSwitch
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextField
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicBorder
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicFileType
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicFileTypeColors
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicShape
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.core.designsystem.icons.AtomicIcons
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicEmptyState
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicErrorState
import com.devbehindyou.atomicfilemanager.core.designsystem.molecules.AtomicFileRow
import com.devbehindyou.atomicfilemanager.core.designsystem.organisms.AtomicMenuAction
import com.devbehindyou.atomicfilemanager.core.designsystem.organisms.AtomicMenuSheet
import com.devbehindyou.atomicfilemanager.ui.components.AtomicTopDialog

@Composable
internal fun AtomicComponentCatalog(darkTheme: Boolean) {
    AtomicTheme(darkTheme = darkTheme, wallpaperAccent = false) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(Atomic.colors.background)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s16),
        ) {
            AtomicText("Component catalogue", AtomicTextRole.DisplayTitle)
            CatalogSection("Actions") { CatalogActions() }
            CatalogSection("Controls") { CatalogControls() }
            CatalogSection("Semantic colors") { CatalogColors() }
            CatalogSection("File families") { CatalogFileFamilies() }
            CatalogSection("Feedback") { CatalogFeedback() }
            CatalogSection("Additional states") { CatalogAdditionalStates() }
        }
    }
}

@Composable
private fun CatalogSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(Atomic.colors.surfaceCard, AtomicShape.lg)
                .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s12),
    ) {
        AtomicText(title, AtomicTextRole.DisplayCard)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogActions() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
    ) {
        AtomicButton("Primary", onClick = {})
        AtomicButton("Secondary", onClick = {}, variant = AtomicButtonVariant.Ghost)
        AtomicButton("Quiet action", onClick = {}, variant = AtomicButtonVariant.Text)
        AtomicButton("Unavailable", onClick = {}, enabled = false, variant = AtomicButtonVariant.Ghost)
        AtomicIconButton(AtomicIcons.Search, "Search sample", onClick = {}, variant = AtomicIconButtonVariant.Inset)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogControls() {
    var selected by rememberSaveable { mutableStateOf(true) }
    var filter by rememberSaveable { mutableStateOf(false) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var range by rememberSaveable { mutableStateOf(0.5f) }
    var name by rememberSaveable { mutableStateOf("") }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
    ) {
        AtomicFilterPill(
            "Selected",
            selected,
            Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = { selected = it }),
        )
        AtomicFilterPill(
            "Filter",
            filter,
            Modifier.toggleable(value = filter, role = Role.Checkbox, onValueChange = { filter = it }),
        )
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AtomicText("Checkbox", AtomicTextRole.Body, Modifier.weight(1f))
        AtomicCheckbox(
            checked = checked,
            onCheckedChange = { checked = it },
            modifier = Modifier.semantics { contentDescription = "Sample checkbox" },
        )
    }
    AtomicTextField(
        value = name,
        onValueChange = { name = it },
        label = "Sample text",
        placeholder = "Folder name",
        errorText = if ('/' in name) "A folder name cannot contain a slash." else null,
        modifier = Modifier.testTag("catalog_sample_text"),
    )
    AtomicText("Sample range", AtomicTextRole.Body)
    AtomicSlider(
        value = range,
        onValueChange = { range = it },
        modifier = Modifier.semantics { contentDescription = "Sample range" },
    )
}

@Composable
private fun CatalogAdditionalStates() {
    var enabled by rememberSaveable { mutableStateOf(true) }
    var invalidName by rememberSaveable { mutableStateOf("Tickets/2026") }
    AtomicButton("Move to trash", onClick = {}, variant = AtomicButtonVariant.Destructive)
    AtomicSwitch(
        checked = enabled,
        onCheckedChange = { enabled = it },
        modifier = Modifier.semantics { contentDescription = "Sample switch" },
    )
    AtomicTextField(
        value = invalidName,
        onValueChange = { invalidName = it },
        label = "Invalid folder name",
        errorText = if ('/' in invalidName) "A folder name cannot contain a slash." else null,
    )
    AtomicMeter(fraction = 0.32f, contentDescription = "Phone, 32 percent used")
    AtomicMeter(fraction = 0.90f, contentDescription = "SD card, 90 percent used, nearly full")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogColors() {
    val colors = Atomic.colors
    val samples =
        listOf(
            "Accent" to colors.accentText,
            "Green" to Color(AtomicFileTypeColors.icon(AtomicFileType.IMAGE, colors.isDark)),
            "Orange" to colors.accent,
            "Red" to colors.error,
            "Blue" to Color(AtomicFileTypeColors.icon(AtomicFileType.DOCUMENT, colors.isDark)),
        )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s16),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s12),
    ) {
        samples.forEach { (label, color) ->
            Column(
                Modifier.width(96.dp).border(AtomicBorder.hair, colors.borderHair, AtomicShape.sm)
                    .padding(AtomicSpacing.s12),
                verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
            ) {
                Box(Modifier.fillMaxWidth().height(AtomicSpacing.s44).background(color, AtomicShape.sm))
                AtomicText(label, AtomicTextRole.MonoMeta)
            }
        }
    }
}

@Composable
private fun CatalogFileFamilies() {
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val dark = Atomic.colors.isDark
    catalogFiles.forEach { (name, icon, family) ->
        AtomicFileRow(
            name = name,
            meta = family.name.lowercase().replaceFirstChar(Char::uppercase),
            icon = icon,
            selectionMode = selectedName != null,
            selected = selectedName == name,
            onClick = { selectedName = name.takeUnless { it == selectedName } },
            leading = {
                AtomicIconTile(icon, tint = Color(AtomicFileTypeColors.icon(family, dark)))
            },
        )
    }
}

private data class CatalogFile(
    val name: String,
    val icon: ImageVector,
    val type: AtomicFileType,
)

private val catalogFiles =
    listOf(
        CatalogFile("Field notes.pdf", AtomicIcons.Pdf, AtomicFileType.PDF),
        CatalogFile("Weekend.jpg", AtomicIcons.Image, AtomicFileType.IMAGE),
        CatalogFile("Sample recording.mp3", AtomicIcons.Audio, AtomicFileType.AUDIO),
        CatalogFile("Sample clip.mp4", AtomicIcons.Video, AtomicFileType.VIDEO),
        CatalogFile("Project archive.zip", AtomicIcons.Archive, AtomicFileType.ARCHIVE),
        CatalogFile("Sample installer.apk", AtomicIcons.Apk, AtomicFileType.APK),
        CatalogFile("Checklist.txt", AtomicIcons.Text, AtomicFileType.TEXT),
        CatalogFile("Release notes.docx", AtomicIcons.Document, AtomicFileType.DOCUMENT),
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogFeedback() {
    var showCommands by rememberSaveable { mutableStateOf(false) }
    var showOptions by rememberSaveable { mutableStateOf(false) }
    AtomicEmptyState("No matching files", detail = "Try a different file type.")
    AtomicErrorState("Source disconnected", "Reconnect the source, then retry.")
    AtomicProgressBar(fraction = 0.42f, contentDescription = "Sample progress, 42 percent")
    AtomicLoading("Loading folder…")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
    ) {
        AtomicButton("Open command sheet", onClick = { showCommands = true })
        AtomicButton("Open compact popup", onClick = { showOptions = true })
    }
    if (showCommands) {
        AtomicMenuSheet(
            label = "Commands",
            actions = listOf(AtomicMenuAction("Done", AtomicIcons.Close, onClick = { showCommands = false })),
            onDismiss = { showCommands = false },
        )
    }
    if (showOptions) {
        AtomicTopDialog(onDismiss = { showOptions = false }, testTag = "catalog_options") {
            AtomicText("File options", AtomicTextRole.DisplayCard)
            AtomicButton("Close", onClick = { showOptions = false })
        }
    }
}

@Preview(name = "Catalogue light", widthDp = 400, heightDp = 1000)
@Composable
internal fun CatalogLightPreview() = AtomicComponentCatalog(darkTheme = false)

@Preview(name = "Catalogue dark", widthDp = 400, heightDp = 1000)
@Composable
internal fun CatalogDarkPreview() = AtomicComponentCatalog(darkTheme = true)

@Preview(name = "Catalogue narrow with large text", widthDp = 320, heightDp = 1000, fontScale = 2f)
@Composable
internal fun CatalogLargeFontPreview() = AtomicComponentCatalog(darkTheme = false)
