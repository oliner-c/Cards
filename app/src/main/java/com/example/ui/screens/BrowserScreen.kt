package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CardEntity
import com.example.data.model.CardState
import com.example.data.model.DeckEntity
import com.example.data.srs.FuriganaParser
import com.example.ui.DeckWithStats
import com.example.ui.components.FuriganaText
import com.example.ui.components.SpeedDialAction
import com.example.ui.components.WabiFabSpeedDialOverlay
import com.example.ui.components.WashiPaperCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalWabiExtras
import com.example.ui.theme.NotoSerifJpFamily
import java.util.UUID

private enum class CardFilter { ALL, NEW, LEARNING, REVIEW, SUSPENDED }

@Composable
fun BrowserScreen(
    decks: List<DeckWithStats>,
    cards: List<CardEntity>,
    onSaveCard: (CardEntity) -> Unit,
    onDeleteCard: (String) -> Unit,
    onToggleSuspend: (String) -> Unit,
    onResetProgress: (String) -> Unit,
    onOpenImport: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CardFilter.ALL) }
    var selectedDeckId by remember { mutableStateOf<String?>(null) }
    var editingCard by remember { mutableStateOf<CardEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }

    val deckMap = remember(decks) { decks.associate { it.deck.id to it.deck } }

    val filtered = remember(cards, query, filter, selectedDeckId) {
        val q = query.trim().lowercase()
        cards.filter { c ->
            if (selectedDeckId != null && c.deckId != selectedDeckId) return@filter false
            val st = CardState.fromCode(c.cardState)
            val passFilter = when (filter) {
                CardFilter.ALL -> true
                CardFilter.NEW -> !c.isSuspended && st == CardState.NEW
                CardFilter.LEARNING -> !c.isSuspended && (st == CardState.LEARNING || st == CardState.RELEARNING)
                CardFilter.REVIEW -> !c.isSuspended && st == CardState.REVIEW
                CardFilter.SUSPENDED -> c.isSuspended
            }
            if (!passFilter) return@filter false
            if (q.isEmpty()) true else {
                c.front.lowercase().contains(q) ||
                    c.reading.lowercase().contains(q) ||
                    c.romaji.lowercase().contains(q) ||
                    c.meaningRu.lowercase().contains(q) ||
                    c.meaningEn.lowercase().contains(q) ||
                    c.tags.lowercase().contains(q)
            }
        }
    }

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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.tabCards,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(s.searchCardsHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = s.close)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_cards_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filterItems = listOf(
                            CardFilter.ALL to s.filterAll,
                            CardFilter.NEW to s.filterNew,
                            CardFilter.LEARNING to s.filterLearning,
                            CardFilter.REVIEW to s.filterReview,
                            CardFilter.SUSPENDED to s.filterSuspended
                        )
                        filterItems.forEach { (item, label) ->
                            FilterChip(
                                selected = filter == item,
                                onClick = { filter = item },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (decks.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedDeckId == null,
                                onClick = { selectedDeckId = null },
                                label = { Text(s.filterAll) }
                            )
                            decks.forEach { d ->
                                FilterChip(
                                    selected = selectedDeckId == d.deck.id,
                                    onClick = { selectedDeckId = if (selectedDeckId == d.deck.id) null else d.deck.id },
                                    label = { Text(s.localizedDeckName(d.deck)) }
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.emptyCardsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = s.emptyCardsHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { card ->
                            BrowserCardRow(
                                card = card,
                                deck = deckMap[card.deckId],
                                onEdit = {
                                    editingCard = card
                                    showEditor = true
                                },
                                onToggleSuspend = { onToggleSuspend(card.id) },
                                onReset = { onResetProgress(card.id) },
                                onDelete = { onDeleteCard(card.id) }
                            )
                        }
                    }
                }
            }
            }
        }

        val speedDialActions = buildList {
            add(
                SpeedDialAction(
                    label = s.exportTsv,
                    icon = Icons.Outlined.FileUpload,
                    testTag = "browser_speed_dial_export",
                    onClick = onExport
                )
            )
            add(
                SpeedDialAction(
                    label = s.importTsv,
                    icon = Icons.Outlined.FileDownload,
                    testTag = "browser_speed_dial_import",
                    onClick = onOpenImport
                )
            )
            if (decks.isNotEmpty()) {
                add(
                    SpeedDialAction(
                        label = s.addCard,
                        icon = Icons.Rounded.Add,
                        testTag = "browser_speed_dial_add_card",
                        isPrimary = true,
                        onClick = {
                            editingCard = null
                            showEditor = true
                        }
                    )
                )
            }
        }

        WabiFabSpeedDialOverlay(
            expanded = fabExpanded,
            onExpandedChange = { fabExpanded = it },
            fabLabel = if (decks.isNotEmpty()) s.addCard else s.importTsv,
            closeContentDescription = s.close,
            fabTestTag = "add_card_fab",
            actions = speedDialActions
        )
    }

    if (showEditor && decks.isNotEmpty()) {
        CardEditorDialog(
            decks = decks.map { it.deck },
            initial = editingCard,
            defaultDeckId = selectedDeckId ?: decks.first().deck.id,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSaveCard(updated)
                showEditor = false
            }
        )
    }
}

@Composable
private fun BrowserCardRow(
    card: CardEntity,
    deck: DeckEntity?,
    onEdit: () -> Unit,
    onToggleSuspend: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalWabiExtras.current
    var menuOpen by remember { mutableStateOf(false) }

    val st = CardState.fromCode(card.cardState)
    val stateBg = when {
        card.isSuspended -> MaterialTheme.colorScheme.surfaceVariant
        st == CardState.NEW -> extras.ratingEasyBg
        st == CardState.REVIEW -> extras.ratingGoodBg
        else -> extras.ratingHardBg
    }
    val stateFg = when {
        card.isSuspended -> MaterialTheme.colorScheme.onSurfaceVariant
        st == CardState.NEW -> extras.ratingEasy
        st == CardState.REVIEW -> extras.ratingGood
        else -> extras.ratingHard
    }
    val stateLabel = when {
        card.isSuspended -> s.suspendedBadge
        st == CardState.NEW -> s.cardStateNew
        st == CardState.REVIEW -> s.cardStateReview
        st == CardState.RELEARNING -> s.cardStateRelearning
        else -> s.cardStateLearning
    }

    WashiPaperCard(
        modifier = Modifier.fillMaxWidth(),
        showGrain = false,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = FuriganaParser.stripFurigana(card.front),
                        fontFamily = NotoSerifJpFamily,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.reading.isNotBlank() && card.reading != FuriganaParser.stripFurigana(card.front)) {
                        Text(
                            text = card.reading,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = s.localizedMeaning(card.meaningRu, card.meaningEn),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(stateBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = stateFg,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (deck != null) {
                        Text(
                            text = s.localizedDeckName(deck),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = s.editCard,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(s.editCard) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (card.isSuspended) s.resumeCard else s.suspendCard) },
                        leadingIcon = {
                            Icon(
                                if (card.isSuspended) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle,
                                contentDescription = null
                            )
                        },
                        onClick = { menuOpen = false; onToggleSuspend() }
                    )
                    DropdownMenuItem(
                        text = { Text(s.resetProgress) },
                        leadingIcon = { Icon(Icons.Outlined.RestartAlt, contentDescription = null) },
                        onClick = { menuOpen = false; onReset() }
                    )
                    DropdownMenuItem(
                        text = { Text(s.deleteCard, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardEditorDialog(
    decks: List<DeckEntity>,
    initial: CardEntity?,
    defaultDeckId: String,
    onDismiss: () -> Unit,
    onSave: (CardEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var deckId by remember { mutableStateOf(initial?.deckId ?: defaultDeckId) }
    var deckMenuExpanded by remember { mutableStateOf(false) }
    var front by remember { mutableStateOf(initial?.front.orEmpty()) }
    var reading by remember { mutableStateOf(initial?.reading.orEmpty()) }
    var romaji by remember { mutableStateOf(initial?.romaji.orEmpty()) }
    var meaningRu by remember { mutableStateOf(initial?.meaningRu.orEmpty()) }
    var meaningEn by remember { mutableStateOf(initial?.meaningEn.orEmpty()) }
    var exampleJp by remember { mutableStateOf(initial?.exampleJp.orEmpty()) }
    var exampleRu by remember { mutableStateOf(initial?.exampleTranslationRu.orEmpty()) }
    var exampleEn by remember { mutableStateOf(initial?.exampleTranslationEn.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var tags by remember { mutableStateOf(initial?.tags.orEmpty()) }

    val selectedDeck = decks.firstOrNull { it.id == deckId } ?: decks.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.addCard else s.editCard) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = deckMenuExpanded,
                    onExpandedChange = { deckMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = s.localizedDeckName(selectedDeck),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.fieldDeck) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deckMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = deckMenuExpanded,
                        onDismissRequest = { deckMenuExpanded = false }
                    ) {
                        decks.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(s.localizedDeckName(d)) },
                                onClick = {
                                    deckId = d.id
                                    deckMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                if (front.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = s.furiganaPreview,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            FuriganaText(
                                front = front,
                                fallbackReading = reading,
                                showFurigana = true,
                                mainFontSize = 24.sp,
                                rubyFontSize = 10.sp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text(s.fieldFront) },
                    supportingText = { Text(s.fieldFrontHelper) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_front_input")
                )
                OutlinedTextField(
                    value = reading,
                    onValueChange = { reading = it },
                    label = { Text(s.fieldReading) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = romaji,
                    onValueChange = { romaji = it },
                    label = { Text(s.fieldRomaji) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = meaningRu,
                    onValueChange = { meaningRu = it },
                    label = { Text(s.fieldMeaningRu) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_meaning_ru_input")
                )
                OutlinedTextField(
                    value = meaningEn,
                    onValueChange = { meaningEn = it },
                    label = { Text(s.fieldMeaningEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exampleJp,
                    onValueChange = { exampleJp = it },
                    label = { Text(s.fieldExampleJp) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exampleRu,
                    onValueChange = { exampleRu = it },
                    label = { Text(s.fieldExampleRu) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exampleEn,
                    onValueChange = { exampleEn = it },
                    label = { Text(s.fieldExampleEn) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.fieldNotes) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text(s.fieldTags) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val entity = (initial ?: CardEntity(
                        id = UUID.randomUUID().toString(),
                        deckId = deckId,
                        front = front.trim(),
                        dueAtMillis = now,
                        createdAt = now,
                        updatedAt = now
                    )).copy(
                        deckId = deckId,
                        front = front.trim(),
                        reading = reading.trim(),
                        romaji = romaji.trim(),
                        meaningRu = meaningRu.trim(),
                        meaningEn = meaningEn.trim(),
                        exampleJp = exampleJp.trim(),
                        exampleTranslationRu = exampleRu.trim(),
                        exampleTranslationEn = exampleEn.trim(),
                        notes = notes.trim(),
                        tags = tags.trim(),
                        updatedAt = now
                    )
                    onSave(entity)
                },
                enabled = front.isNotBlank() && (meaningRu.isNotBlank() || meaningEn.isNotBlank()),
                modifier = Modifier.testTag("save_card_button")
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
