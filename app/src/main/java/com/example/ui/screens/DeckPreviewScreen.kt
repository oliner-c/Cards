package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppPreferences
import com.example.data.model.CardEntity
import com.example.data.model.CardState
import com.example.data.model.DeckAccent
import com.example.data.model.DeckEntity
import com.example.data.model.FuriganaMode
import com.example.data.srs.FuriganaParser
import com.example.ui.components.FuriganaText
import com.example.ui.components.HankoBadge
import com.example.ui.components.WashiPaperCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalWabiExtras
import com.example.ui.theme.NotoSerifJpFamily
import java.util.Locale

private enum class PreviewFilter { ALL, NEW, LEARNING, REVIEW, SUSPENDED }

@Composable
fun DeckPreviewScreen(
    deck: DeckEntity,
    cards: List<CardEntity>,
    prefs: AppPreferences,
    onBack: () -> Unit,
    onStartStudy: () -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PreviewFilter.ALL) }
    var showFurigana by remember(prefs.furiganaMode) {
        mutableStateOf(prefs.furiganaMode != FuriganaMode.HIDDEN)
    }
    var showRomaji by remember(prefs.showRomaji) { mutableStateOf(prefs.showRomaji) }
    var expandedCardId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(cards, query, filter) {
        val q = query.trim().lowercase()
        cards.sortedBy { it.createdAt }.filter { c ->
            val st = CardState.fromCode(c.cardState)
            val passFilter = when (filter) {
                PreviewFilter.ALL -> true
                PreviewFilter.NEW -> !c.isSuspended && st == CardState.NEW
                PreviewFilter.LEARNING -> !c.isSuspended && (st == CardState.LEARNING || st == CardState.RELEARNING)
                PreviewFilter.REVIEW -> !c.isSuspended && st == CardState.REVIEW
                PreviewFilter.SUSPENDED -> c.isSuspended
            }
            if (!passFilter) return@filter false
            if (q.isEmpty()) true else {
                c.front.lowercase().contains(q) ||
                    c.reading.lowercase().contains(q) ||
                    c.romaji.lowercase().contains(q) ||
                    c.meaningRu.lowercase().contains(q) ||
                    c.meaningEn.lowercase().contains(q) ||
                    c.exampleJp.lowercase().contains(q) ||
                    c.tags.lowercase().contains(q)
            }
        }
    }

    val accent = DeckAccent.fromCode(deck.accentTag)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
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
                    .widthIn(max = 760.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = s.backToDecks
                        )
                    }
                    HankoBadge(
                        glyph = deck.kanjiBadge,
                        accent = accent,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.localizedDeckName(deck),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${s.previewDeck} · ${String.format(s.totalCardsFormat, filtered.size)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onStartStudy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("preview_study_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(s.studyButton, maxLines = 1)
                    }
                }

                // Search & Filters
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                            .testTag("preview_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = showFurigana,
                            onClick = { showFurigana = !showFurigana },
                            label = { Text(s.toggleFurigana) },
                            modifier = Modifier.testTag("preview_toggle_furigana")
                        )
                        FilterChip(
                            selected = showRomaji,
                            onClick = { showRomaji = !showRomaji },
                            label = { Text(s.toggleRomaji) },
                            modifier = Modifier.testTag("preview_toggle_romaji")
                        )
                        val filters = listOf(
                            PreviewFilter.ALL to s.filterAll,
                            PreviewFilter.NEW to s.filterNew,
                            PreviewFilter.LEARNING to s.filterLearning,
                            PreviewFilter.REVIEW to s.filterReview,
                            PreviewFilter.SUSPENDED to s.filterSuspended
                        )
                        filters.forEach { (item, label) ->
                            FilterChip(
                                selected = filter == item,
                                onClick = { filter = item },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = s.previewEmptyHint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, card -> card.id }) { idx, card ->
                            PreviewCardItem(
                                index = idx + 1,
                                card = card,
                                showFurigana = showFurigana,
                                showRomaji = showRomaji,
                                expanded = expandedCardId == card.id,
                                onToggleExpand = {
                                    expandedCardId = if (expandedCardId == card.id) null else card.id
                                },
                                onSpeak = onSpeak
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewCardItem(
    index: Int,
    card: CardEntity,
    showFurigana: Boolean,
    showRomaji: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSpeak: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalWabiExtras.current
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

    val cleanFront = remember(card.front) { FuriganaParser.stripFurigana(card.front) }
    val primaryMeaning = s.localizedMeaning(card.meaningRu, card.meaningEn)
    val secondaryMeaning = if (s.langCode == "EN") card.meaningRu else card.meaningEn

    WashiPaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preview_card_${card.id}"),
        showGrain = false,
        onClick = onToggleExpand
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "#$index",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                    }

                    FuriganaText(
                        front = card.front,
                        fallbackReading = card.reading,
                        showFurigana = showFurigana,
                        mainFontSize = 24.sp,
                        rubyFontSize = 10.sp
                    )

                    if (showRomaji && card.romaji.isNotBlank()) {
                        Text(
                            text = card.romaji,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (primaryMeaning.isNotBlank()) {
                        Text(
                            text = primaryMeaning,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = { onSpeak(card.reading.ifBlank { cleanFront }) },
                        modifier = Modifier.testTag("preview_speak_${card.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = s.audioPronounce,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (secondaryMeaning.isNotBlank() && secondaryMeaning != primaryMeaning) {
                        Text(
                            text = secondaryMeaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (card.exampleJp.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = s.exampleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = card.exampleJp,
                                    fontFamily = NotoSerifJpFamily,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val exTrans = s.localizedMeaning(card.exampleTranslationRu, card.exampleTranslationEn)
                                if (exTrans.isNotBlank()) {
                                    Text(
                                        text = exTrans,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onSpeak(card.exampleJp) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = s.audioPronounce,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (card.notes.isNotBlank()) {
                        Text(
                            text = "${s.noteLabel}: ${card.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (card.reps > 0 || card.intervalDays > 0.0) {
                            MetaChip(
                                text = "${String.format(Locale.US, "%.1f", card.intervalDays)} d · ×${card.reps}"
                            )
                        }
                        if (card.stability > 0.0) {
                            MetaChip(
                                text = "${s.cardMetaStability}: ${String.format(Locale.US, "%.1f", card.stability)}"
                            )
                        }
                        card.tags.split(Regex("""[\s,;]+"""))
                            .filter { it.isNotBlank() }
                            .forEach { tag ->
                                MetaChip(text = "#$tag")
                            }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
