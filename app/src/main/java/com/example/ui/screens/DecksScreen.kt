package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DeckAccent
import com.example.data.model.DeckEntity
import com.example.data.model.SchedulerType
import com.example.ui.DeckWithStats
import com.example.ui.StatsSnapshot
import com.example.ui.components.AsyncWabiDrawable
import com.example.ui.components.HankoBadge
import com.example.ui.components.SpeedDialAction
import com.example.ui.components.WabiFabSpeedDialOverlay
import com.example.ui.components.WashiPaperCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalWabiExtras
import com.example.ui.theme.NotoSerifJpFamily

@Composable
fun DecksScreen(
    decks: List<DeckWithStats>,
    stats: StatsSnapshot,
    schedulerType: SchedulerType,
    onStudyDeck: (DeckEntity) -> Unit,
    onPreviewDeck: (DeckEntity) -> Unit,
    onSaveDeck: (DeckEntity?, String, String, String, DeckAccent, Int, Int) -> Unit,
    onDeleteDeck: (String) -> Unit,
    onOpenImport: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var showDeckDialog by remember { mutableStateOf(false) }
    var editingDeck by remember { mutableStateOf<DeckEntity?>(null) }
    var deckToDelete by remember { mutableStateOf<DeckEntity?>(null) }
    var fabExpanded by remember { mutableStateOf(false) }

    val totalDue = remember(decks) { decks.sumOf { it.totalDueToday } }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Washi Banner
                    item(key = "hero_banner") {
                        WashiHeroBanner(
                            title = s.appTitle,
                            subtitle = s.decksHeroSubtitle,
                            dueCount = totalDue,
                            dueLabel = s.dueNowLabel,
                            reviewedToday = stats.reviewedToday,
                            todayLabel = String.format(s.todayReviewedFormat, stats.reviewedToday),
                            streakDays = stats.currentStreakDays,
                            streakLabel = String.format(s.streakDaysFormat, stats.currentStreakDays),
                            schedulerBadge = if (schedulerType == SchedulerType.FSRS_V5) "FSRS v5" else "SM-2"
                        )
                    }

                if (decks.isEmpty()) {
                    item(key = "empty_decks") {
                        WashiPaperCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncWabiDrawable(
                                    resId = R.drawable.img_sumie_enso,
                                    contentDescription = s.emptyDecksTitle,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Text(
                                    text = s.emptyDecksTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = s.emptyDecksHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = onOpenImport,
                                    modifier = Modifier.testTag("empty_decks_import_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FileDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.importDialogTitle)
                                }
                            }
                        }
                    }
                } else {
                    items(decks, key = { it.deck.id }) { item ->
                        DeckCard(
                            item = item,
                            onClick = { onStudyDeck(item.deck) },
                            onPreview = { onPreviewDeck(item.deck) },
                            onEdit = {
                                editingDeck = item.deck
                                showDeckDialog = true
                            },
                            onDelete = { deckToDelete = item.deck }
                        )
                    }
                }
            }
            }
        }

        WabiFabSpeedDialOverlay(
            expanded = fabExpanded,
            onExpandedChange = { fabExpanded = it },
            fabLabel = s.newDeck,
            closeContentDescription = s.close,
            fabTestTag = "add_deck_fab",
            actions = listOf(
                SpeedDialAction(
                    label = s.exportTsv,
                    icon = Icons.Outlined.FileUpload,
                    testTag = "decks_speed_dial_export",
                    onClick = onExport
                ),
                SpeedDialAction(
                    label = s.importTsv,
                    icon = Icons.Outlined.FileDownload,
                    testTag = "decks_speed_dial_import",
                    onClick = onOpenImport
                ),
                SpeedDialAction(
                    label = s.newDeck,
                    icon = Icons.Rounded.Add,
                    testTag = "decks_speed_dial_new_deck",
                    isPrimary = true,
                    onClick = {
                        editingDeck = null
                        showDeckDialog = true
                    }
                )
            )
        )
    }

    if (showDeckDialog) {
        DeckEditorDialog(
            initial = editingDeck,
            onDismiss = { showDeckDialog = false },
            onSave = { name, desc, glyph, accent, newLimit, revLimit ->
                onSaveDeck(editingDeck, name, desc, glyph, accent, newLimit, revLimit)
                showDeckDialog = false
            }
        )
    }

    deckToDelete?.let { deck ->
        AlertDialog(
            onDismissRequest = { deckToDelete = null },
            title = { Text(s.confirmDeleteDeckTitle) },
            text = { Text(String.format(s.confirmDeleteDeckBody, s.localizedDeckName(deck))) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDeck(deck.id)
                        deckToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_deck_button")
                ) {
                    Text(s.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deckToDelete = null }) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun WashiHeroBanner(
    title: String,
    subtitle: String,
    dueCount: Int,
    dueLabel: String,
    reviewedToday: Int,
    todayLabel: String,
    streakDays: Int,
    streakLabel: String,
    schedulerBadge: String
) {
    val extras = LocalWabiExtras.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val overlayColor = if (extras.isDark) Color(0xD91D1C1A) else Color(0x8CF7F3EA)
    val overlayEnd = if (extras.isDark) Color(0x99141413) else Color(0x18F7F3EA)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .background(surfaceColor)
    ) {
        AsyncWabiDrawable(
            resId = R.drawable.img_washi_banner,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (extras.isDark) 0.22f else 0.92f,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(overlayColor, overlayEnd)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "カード",
                            fontFamily = NotoSerifJpFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = schedulerBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroStatPill(
                    label = dueLabel,
                    value = "$dueCount",
                    tint = MaterialTheme.colorScheme.primary
                )
                HeroStatPill(
                    label = todayLabel,
                    value = if (reviewedToday > 0) "✓" else "·",
                    tint = MaterialTheme.colorScheme.secondary
                )
                if (streakDays > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = streakLabel,
                            tint = extras.ratingAgain,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = streakLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    label: String,
    value: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tint
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DeckCard(
    item: DeckWithStats,
    onClick: () -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalWabiExtras.current
    val accent = DeckAccent.fromCode(item.deck.accentTag)
    var menuExpanded by remember { mutableStateOf(false) }

    WashiPaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deck_card_${item.deck.id}"),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HankoBadge(
                    glyph = item.deck.kanjiBadge,
                    accent = accent,
                    size = 48.dp
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.localizedDeckName(item.deck),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val desc = s.localizedDeckDesc(item.deck)
                    if (desc.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onPreview,
                    modifier = Modifier.testTag("deck_preview_button_${item.deck.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = s.previewDeck,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("deck_menu_${item.deck.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = s.editDeck,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(s.previewDeck) },
                            leadingIcon = { Icon(Icons.Outlined.Visibility, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onPreview()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(s.editDeck) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(s.deleteDeck, color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountChip(
                        label = s.badgeNew,
                        count = item.newCount,
                        fg = extras.ratingEasy,
                        bg = extras.ratingEasyBg
                    )
                    CountChip(
                        label = s.badgeLearn,
                        count = item.learningCount,
                        fg = extras.ratingHard,
                        bg = extras.ratingHardBg
                    )
                    CountChip(
                        label = s.badgeDue,
                        count = item.dueReviewCount,
                        fg = extras.ratingGood,
                        bg = extras.ratingGoodBg
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format(s.totalCardsFormat, item.totalCards),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(extras.accentBg(accent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = s.studyButton,
                            tint = extras.accentColor(accent),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountChip(
    label: String,
    count: Int,
    fg: Color,
    bg: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (count > 0) bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (count > 0) fg else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (count > 0) fg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun DeckEditorDialog(
    initial: DeckEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, DeckAccent, Int, Int) -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalWabiExtras.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var glyph by remember { mutableStateOf(initial?.kanjiBadge ?: "漢") }
    var accent by remember { mutableStateOf(DeckAccent.fromCode(initial?.accentTag)) }
    var newLimit by remember { mutableIntStateOf(initial?.newCardsPerDay ?: 20) }
    var revLimit by remember { mutableIntStateOf(initial?.maxReviewsPerDay ?: 200) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.newDeck else s.editDeck) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.deckNameHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deck_name_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(s.deckDescHint) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = glyph,
                    onValueChange = { if (it.length <= 2) glyph = it },
                    label = { Text(s.deckKanjiHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(s.deckAccentLabel, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeckAccent.entries.forEach { option ->
                        val selected = option == accent
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(extras.accentBg(option))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) extras.accentColor(option) else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { accent = option },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = glyph.ifBlank { "語" },
                                fontFamily = NotoSerifJpFamily,
                                fontSize = 18.sp,
                                color = extras.accentColor(option)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newLimit.toString(),
                        onValueChange = { newLimit = it.toIntOrNull()?.coerceIn(1, 200) ?: newLimit },
                        label = { Text(s.newPerDayLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = revLimit.toString(),
                        onValueChange = { revLimit = it.toIntOrNull()?.coerceIn(10, 1000) ?: revLimit },
                        label = { Text(s.reviewsPerDayLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, desc, glyph, accent, newLimit, revLimit) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_deck_button")
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}
