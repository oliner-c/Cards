package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeckEntity
import com.example.data.service.ExportFormat
import com.example.ui.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportDeckDialog(
    decks: List<DeckEntity>,
    initialSelectedDeckId: String?,
    isExporting: Boolean,
    onDismiss: () -> Unit,
    onConfirmSaveFile: (
        format: ExportFormat,
        selectedDeckId: String?,
        includeScheduling: Boolean
    ) -> Unit
) {
    val s = LocalAppStrings.current
    var selectedFormat by remember { mutableStateOf(ExportFormat.APKG) }
    var menuExpanded by remember { mutableStateOf(false) }
    var exportAllDecks by remember { mutableStateOf(initialSelectedDeckId == null || decks.isEmpty()) }
    var selectedDeckId by remember { mutableStateOf(initialSelectedDeckId ?: decks.firstOrNull()?.id) }
    var includeScheduling by remember { mutableStateOf(true) }

    val selectedScopeLabel = if (exportAllDecks || decks.isEmpty()) {
        s.exportAllDecksOption
    } else {
        val deck = decks.firstOrNull { it.id == selectedDeckId } ?: decks.first()
        s.localizedDeckName(deck)
    }

    val isAnkiArchive = selectedFormat == ExportFormat.APKG || selectedFormat == ExportFormat.COLPKG

    AlertDialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FileUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(s.exportDialogTitle)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = s.exportDialogDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = s.exportFormatLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExportFormat.entries.forEach { format ->
                            FilterChip(
                                selected = selectedFormat == format,
                                onClick = {
                                    if (!isExporting) {
                                        selectedFormat = format
                                        if (format == ExportFormat.COLPKG) {
                                            exportAllDecks = true
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = format.badge,
                                        fontWeight = if (selectedFormat == format) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.testTag("export_format_${format.extension}")
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = menuExpanded,
                    onExpandedChange = { if (!isExporting) menuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedScopeLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.exportScopeLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("export_scope_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(s.exportAllDecksOption) },
                            onClick = {
                                exportAllDecks = true
                                menuExpanded = false
                            }
                        )
                        decks.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(s.localizedDeckName(d)) },
                                onClick = {
                                    exportAllDecks = false
                                    selectedDeckId = d.id
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }

                if (isAnkiArchive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.exportIncludeSchedulingLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Switch(
                            checked = includeScheduling,
                            onCheckedChange = { includeScheduling = it },
                            enabled = !isExporting,
                            modifier = Modifier.testTag("export_include_scheduling_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmSaveFile(
                        selectedFormat,
                        if (exportAllDecks) null else selectedDeckId,
                        includeScheduling
                    )
                },
                enabled = !isExporting && decks.isNotEmpty(),
                modifier = Modifier.testTag("export_save_file_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(s.exportingProgress)
                } else {
                    Text(s.exportChooseLocation)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isExporting
            ) {
                Text(s.cancel)
            }
        }
    )
}
