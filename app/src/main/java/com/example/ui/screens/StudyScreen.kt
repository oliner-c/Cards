package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppPreferences
import com.example.data.model.CardState
import com.example.data.model.FuriganaMode
import com.example.data.model.Rating
import com.example.data.model.SchedulerType
import com.example.data.srs.SchedulerFactory
import com.example.ui.StudyUiState
import com.example.ui.components.AsyncWabiDrawable
import com.example.ui.components.FuriganaText
import com.example.ui.components.WashiPaperCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalWabiExtras
import com.example.ui.theme.NotoSansJpFamily

@Composable
fun StudyScreen(
    state: StudyUiState,
    prefs: AppPreferences,
    onBack: () -> Unit,
    onReveal: () -> Unit,
    onRate: (Rating) -> Unit,
    onUndo: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleFurigana: () -> Unit,
    onToggleRomaji: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val s = LocalAppStrings.current
    val extras = LocalWabiExtras.current
    val haptics = LocalHapticFeedback.current
    val card = state.currentCard
    val deck = state.deck

    val showFurigana = state.showFuriganaOverride ?: when (prefs.furiganaMode) {
        FuriganaMode.ALWAYS -> true
        FuriganaMode.BACK_ONLY -> state.isAnswerRevealed
        FuriganaMode.HIDDEN -> false
    }
    val showRomaji = state.showRomajiOverride ?: prefs.showRomaji

    LaunchedEffect(state.isAnswerRevealed, card?.id) {
        if (state.isAnswerRevealed && prefs.autoPlayAudio && card != null) {
            onSpeak(card.front)
        }
    }

    val totalTarget = (state.reviewedInSession + state.queue.size).coerceAtLeast(1)
    val progress = (state.reviewedInSession.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f)

    val flipScale by animateFloatAsState(
        targetValue = if (state.isAnswerRevealed) 1f else 0.985f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_flip_scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("study_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = s.backToDecks
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deck?.let { s.localizedDeckName(it) }.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = "${if (prefs.schedulerType == SchedulerType.FSRS_V5) "FSRS v5" else "SM-2"} • ${state.reviewedInSession}/$totalTarget",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUndo()
                },
                enabled = state.canUndo,
                modifier = Modifier.testTag("study_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = s.undo
                )
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        if (state.isSessionComplete || card == null) {
            SessionCompleteContent(
                reviewed = state.reviewedInSession,
                accuracyPercent = state.sessionAccuracyPercent,
                onBack = onBack,
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        // Quick toggles row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showFurigana,
                    onClick = onToggleFurigana,
                    label = { Text(s.toggleFurigana) },
                    leadingIcon = {
                        Icon(
                            if (showFurigana) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("toggle_furigana_chip")
                )
                FilterChip(
                    selected = showRomaji,
                    onClick = onToggleRomaji,
                    label = { Text(s.toggleRomaji) },
                    modifier = Modifier.testTag("toggle_romaji_chip")
                )
            }

            // State badge
            val cardState = CardState.fromCode(card.cardState)
            val stateLabel = when (cardState) {
                CardState.NEW -> s.cardStateNew
                CardState.LEARNING -> s.cardStateLearning
                CardState.REVIEW -> s.cardStateReview
                CardState.RELEARNING -> s.cardStateRelearning
            }
            val stateFg = when (cardState) {
                CardState.NEW -> extras.ratingEasy
                CardState.LEARNING, CardState.RELEARNING -> extras.ratingHard
                CardState.REVIEW -> extras.ratingGood
            }
            val stateBg = when (cardState) {
                CardState.NEW -> extras.ratingEasyBg
                CardState.LEARNING, CardState.RELEARNING -> extras.ratingHardBg
                CardState.REVIEW -> extras.ratingGoodBg
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(stateBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = stateFg,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Main Flashcard Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            WashiPaperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = flipScale
                        scaleY = flipScale
                    }
                    .testTag("study_flashcard"),
                shape = RoundedCornerShape(26.dp),
                onClick = if (!state.isAnswerRevealed) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReveal()
                    }
                } else null
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Front Japanese Term
                    FuriganaText(
                        front = card.front,
                        fallbackReading = card.reading,
                        showFurigana = showFurigana,
                        mainFontSize = if (card.front.length <= 2) 68.sp else if (card.front.length <= 6) 44.sp else 32.sp,
                        rubyFontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    Spacer(Modifier.height(12.dp))

                    IconButton(
                        onClick = { onSpeak(card.front) },
                        modifier = Modifier.testTag("study_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = s.audioPronounce,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    if (!state.isAnswerRevealed) {
                        Spacer(Modifier.height(24.dp))
                        Text(
                            text = s.tapToReveal,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                    }

                    AnimatedVisibility(
                        visible = state.isAnswerRevealed,
                        enter = fadeIn() + slideInVertically { it / 6 },
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            // Romaji + Reading line
                            if (showRomaji && card.romaji.isNotBlank()) {
                                Text(
                                    text = card.romaji,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // Primary Meaning
                            Text(
                                text = s.localizedMeaning(card.meaningRu, card.meaningEn),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            // Example sentence box
                            if (card.exampleJp.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = s.exampleLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            IconButton(
                                                onClick = { onSpeak(card.exampleJp) },
                                                modifier = Modifier.testTag("study_example_audio_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = s.audioPronounce,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = card.exampleJp,
                                            fontFamily = NotoSansJpFamily,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val exTrans = s.localizedExampleTrans(
                                            card.exampleTranslationRu,
                                            card.exampleTranslationEn
                                        )
                                        if (exTrans.isNotBlank()) {
                                            Text(
                                                text = exTrans,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            if (card.notes.isNotBlank()) {
                                Text(
                                    text = "${s.noteLabel}: ${card.notes}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Subtle SRS telemetry footer
                            val metaText = if (prefs.schedulerType == SchedulerType.FSRS_V5) {
                                "${s.cardMetaStability}: ${String.format("%.1f", card.stability)}d  •  ${s.cardMetaDifficulty}: ${String.format("%.1f", card.difficulty)}"
                            } else {
                                "${s.cardMetaEase}: ${(card.easeFactor * 100).toInt()}%  •  I: ${String.format("%.0f", card.intervalDays)}d"
                            }
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Bottom action area: Show Answer OR 4 Rating Buttons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (!state.isAnswerRevealed) {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReveal()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("show_answer_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = s.showAnswer,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingButton(
                        label = s.rateAgain,
                        interval = state.previews[Rating.AGAIN]?.intervalMillis?.let {
                            SchedulerFactory.formatIntervalShort(it, s.langCode)
                        } ?: "1m",
                        fg = extras.ratingAgain,
                        bg = extras.ratingAgainBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rate_again_button"),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRate(Rating.AGAIN)
                        }
                    )
                    RatingButton(
                        label = s.rateHard,
                        interval = state.previews[Rating.HARD]?.intervalMillis?.let {
                            SchedulerFactory.formatIntervalShort(it, s.langCode)
                        } ?: "5m",
                        fg = extras.ratingHard,
                        bg = extras.ratingHardBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rate_hard_button"),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRate(Rating.HARD)
                        }
                    )
                    RatingButton(
                        label = s.rateGood,
                        interval = state.previews[Rating.GOOD]?.intervalMillis?.let {
                            SchedulerFactory.formatIntervalShort(it, s.langCode)
                        } ?: "10m",
                        fg = extras.ratingGood,
                        bg = extras.ratingGoodBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rate_good_button"),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRate(Rating.GOOD)
                        }
                    )
                    RatingButton(
                        label = s.rateEasy,
                        interval = state.previews[Rating.EASY]?.intervalMillis?.let {
                            SchedulerFactory.formatIntervalShort(it, s.langCode)
                        } ?: "4d",
                        fg = extras.ratingEasy,
                        bg = extras.ratingEasyBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rate_easy_button"),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRate(Rating.EASY)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingButton(
    label: String,
    interval: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = interval,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.88f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SessionCompleteContent(
    reviewed: Int,
    accuracyPercent: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extras = LocalWabiExtras.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(if (extras.isDark) Color(0xFFF7F3EA) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            AsyncWabiDrawable(
                resId = R.drawable.img_sumie_enso,
                contentDescription = s.sessionCompleteTitle,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(156.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = s.sessionCompleteTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = s.sessionCompleteSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WashiPaperCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$reviewed",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = s.sessionReviewedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            WashiPaperCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$accuracyPercent%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = s.sessionAccuracyLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("session_complete_back_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(s.backToDecks, style = MaterialTheme.typography.titleMedium)
        }
    }
}
