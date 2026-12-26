package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CardsRepository
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.SyncSummary
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.CardEntity
import com.example.data.model.CardState
import com.example.data.model.DeckAccent
import com.example.data.model.DeckEntity
import com.example.data.model.FuriganaMode
import com.example.data.model.Rating
import com.example.data.model.ReviewLogEntity
import com.example.data.model.SchedulerType
import com.example.data.model.ThemeMode
import com.example.data.service.AnkiPackageExporter
import com.example.data.service.AnkiPackageImporter
import com.example.data.service.ExportErrorReason
import com.example.data.service.ExportException
import com.example.data.service.ExportFormat
import com.example.data.service.ImportErrorReason
import com.example.data.service.ImportException
import com.example.data.srs.SchedulerFactory
import com.example.data.srs.SchedulingOptions
import com.example.data.srs.SchedulingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

data class DeckWithStats(
    val deck: DeckEntity,
    val totalCards: Int,
    val newCount: Int,
    val learningCount: Int,
    val dueReviewCount: Int,
    val masteredCount: Int
) {
    val totalDueToday: Int get() = newCount + learningCount + dueReviewCount
}

data class UndoSnapshot(
    val previousCard: CardEntity,
    val logId: String,
    val rating: Rating
)

data class StudyUiState(
    val isActive: Boolean = false,
    val deck: DeckEntity? = null,
    val queue: List<CardEntity> = emptyList(),
    val isAnswerRevealed: Boolean = false,
    val showFuriganaOverride: Boolean? = null,
    val showRomajiOverride: Boolean? = null,
    val cardShownAtMillis: Long = 0L,
    val reviewedInSession: Int = 0,
    val goodOrEasyInSession: Int = 0,
    val undoStack: List<UndoSnapshot> = emptyList(),
    val previews: Map<Rating, SchedulingResult> = emptyMap(),
    val isSessionComplete: Boolean = false
) {
    val currentCard: CardEntity? get() = queue.firstOrNull()
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val sessionAccuracyPercent: Int
        get() = if (reviewedInSession == 0) 100 else ((goodOrEasyInSession * 100f) / reviewedInSession).toInt()
}

data class StatsSnapshot(
    val totalReviews: Int = 0,
    val reviewedToday: Int = 0,
    val retentionPercent: Int = 0,
    val currentStreakDays: Int = 0,
    val newCards: Int = 0,
    val learningCards: Int = 0,
    val reviewCards: Int = 0,
    val matureCards: Int = 0,
    val heatmapCounts: List<Int> = List(84) { 0 }, // 12 weeks x 7 days
    val forecast7Days: List<Int> = List(7) { 0 }
)

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Success(val summary: SyncSummary) : SyncStatus
    data class Error(val message: String) : SyncStatus
}

enum class MainTab {
    DECKS, CARDS, STATS, SETTINGS
}

class MainViewModel(
    private val repository: CardsRepository,
    private val prefsRepo: PreferencesRepository,
    private val cloudSyncRepo: CloudSyncRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val allCards: StateFlow<List<CardEntity>> = repository.allActiveCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviewLogs: StateFlow<List<ReviewLogEntity>> = repository.allReviewLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val decksWithStats: StateFlow<List<DeckWithStats>> = combine(
        repository.activeDecks,
        repository.allActiveCards,
        repository.allReviewLogs,
        preferences
    ) { decks, cards, logs, prefs ->
        val now = System.currentTimeMillis()
        val startOfDay = CardsRepository.startOfDayMillis(now)
        val byDeck = cards.groupBy { it.deckId }
        decks.map { deck ->
            val deckCards = byDeck[deck.id].orEmpty().filter { !it.isSuspended }
            val newDoneToday = logs.count { it.deckId == deck.id && it.reviewedAtMillis >= startOfDay && it.previousState == CardState.NEW.code }
            val newPool = deckCards.count { CardState.fromCode(it.cardState) == CardState.NEW }
            val newAvailable = minOf(newPool, (deck.newCardsPerDay.coerceAtMost(prefs.dailyNewLimit) - newDoneToday).coerceAtLeast(0))
            val learningDue = deckCards.count {
                val s = CardState.fromCode(it.cardState)
                s == CardState.LEARNING || s == CardState.RELEARNING
            }
            val reviewDue = deckCards.count {
                CardState.fromCode(it.cardState) == CardState.REVIEW && it.dueAtMillis <= now
            }
            val mastered = deckCards.count {
                CardState.fromCode(it.cardState) == CardState.REVIEW && it.intervalDays >= 21.0
            }
            DeckWithStats(
                deck = deck,
                totalCards = byDeck[deck.id]?.size ?: 0,
                newCount = newAvailable,
                learningCount = learningDue,
                dueReviewCount = reviewDue,
                masteredCount = mastered
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statsSnapshot: StateFlow<StatsSnapshot> = combine(
        repository.allActiveCards,
        repository.allReviewLogs
    ) { cards, logs ->
        computeStats(cards, logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsSnapshot())

    private val _selectedTab = MutableStateFlow(MainTab.DECKS)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _studyState = MutableStateFlow(StudyUiState())
    val studyState: StateFlow<StudyUiState> = _studyState.asStateFlow()

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postToast(message: String) {
        _toastMessage.value = message
    }

    // --- Deck CRUD ---
    fun saveDeck(
        existing: DeckEntity?,
        name: String,
        description: String,
        kanjiBadge: String,
        accent: DeckAccent,
        newPerDay: Int,
        maxReviews: Int
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        viewModelScope.launch {
            val deck = existing?.copy(
                name = trimmedName,
                nameEn = trimmedName,
                nameJa = trimmedName,
                description = description.trim(),
                descriptionEn = description.trim(),
                descriptionJa = description.trim(),
                kanjiBadge = kanjiBadge.trim().ifEmpty { trimmedName.take(1) },
                accentTag = accent.code,
                newCardsPerDay = newPerDay.coerceIn(1, 200),
                maxReviewsPerDay = maxReviews.coerceIn(10, 1000)
            ) ?: DeckEntity(
                id = UUID.randomUUID().toString(),
                name = trimmedName,
                nameEn = trimmedName,
                nameJa = trimmedName,
                description = description.trim(),
                descriptionEn = description.trim(),
                descriptionJa = description.trim(),
                kanjiBadge = kanjiBadge.trim().ifEmpty { trimmedName.take(1) },
                accentTag = accent.code,
                newCardsPerDay = newPerDay.coerceIn(1, 200),
                maxReviewsPerDay = maxReviews.coerceIn(10, 1000)
            )
            repository.saveDeck(deck)
        }
    }

    fun deleteDeck(deckId: String) {
        viewModelScope.launch {
            repository.softDeleteDeck(deckId)
        }
    }

    // --- Card CRUD ---
    fun saveCard(card: CardEntity) {
        if (card.front.isBlank()) return
        viewModelScope.launch {
            repository.saveCard(card)
        }
    }

    fun deleteCard(cardId: String) {
        viewModelScope.launch {
            repository.softDeleteCard(cardId)
        }
    }

    fun toggleSuspendCard(cardId: String) {
        viewModelScope.launch {
            repository.toggleSuspendCard(cardId)
        }
    }

    fun resetCardProgress(cardId: String) {
        viewModelScope.launch {
            repository.resetCardProgress(cardId)
        }
    }

    // --- Study Session ---
    fun startStudy(deck: DeckEntity) {
        viewModelScope.launch {
            val prefs = preferences.value
            val now = System.currentTimeMillis()
            val queue = repository.buildStudyQueue(
                deckId = deck.id,
                dailyNewLimitOverride = minOf(deck.newCardsPerDay, prefs.dailyNewLimit),
                dailyReviewLimitOverride = minOf(deck.maxReviewsPerDay, prefs.dailyReviewLimit),
                nowMillis = now
            )
            val previews = queue.firstOrNull()?.let { computePreviews(it, prefs, now) }.orEmpty()
            _studyState.value = StudyUiState(
                isActive = true,
                deck = deck,
                queue = queue,
                isAnswerRevealed = false,
                showFuriganaOverride = null,
                showRomajiOverride = null,
                cardShownAtMillis = now,
                previews = previews,
                isSessionComplete = queue.isEmpty()
            )
        }
    }

    fun closeStudy() {
        _studyState.value = StudyUiState(isActive = false)
    }

    fun revealAnswer() {
        _studyState.update { it.copy(isAnswerRevealed = true) }
    }

    fun toggleSessionFurigana() {
        val globalShow = preferences.value.furiganaMode == FuriganaMode.ALWAYS
        _studyState.update { state ->
            val current = state.showFuriganaOverride ?: globalShow
            state.copy(showFuriganaOverride = !current)
        }
    }

    fun toggleSessionRomaji() {
        val globalShow = preferences.value.showRomaji
        _studyState.update { state ->
            val current = state.showRomajiOverride ?: globalShow
            state.copy(showRomajiOverride = !current)
        }
    }

    fun rateCurrentCard(rating: Rating) {
        val state = _studyState.value
        val card = state.currentCard ?: return
        val prefs = preferences.value
        val now = System.currentTimeMillis()
        val durationMs = (now - state.cardShownAtMillis).coerceIn(0L, 300_000L)
        val result = state.previews[rating] ?: SchedulerFactory.get(prefs.schedulerType).schedule(
            card = card,
            rating = rating,
            nowMillis = now,
            options = buildOptions(prefs)
        )

        viewModelScope.launch {
            val log = repository.commitReview(
                updatedCard = result.updatedCard,
                rating = rating.value,
                schedulerUsed = prefs.schedulerType.code,
                previousState = card.cardState,
                newState = result.newState.code,
                scheduledDays = result.scheduledDays,
                elapsedDays = result.elapsedDays,
                durationMs = durationMs,
                reviewedAtMillis = now
            )

            val remaining = state.queue.drop(1).toMutableList()
            // Re-insert learning / relearning cards into current session if scheduled within 30 min
            if ((result.newState == CardState.LEARNING || result.newState == CardState.RELEARNING) &&
                result.intervalMillis <= 30 * 60_000L
            ) {
                val insertAt = if (rating == Rating.AGAIN) minOf(1, remaining.size) else minOf(3, remaining.size)
                remaining.add(insertAt, result.updatedCard)
            }

            val nextCard = remaining.firstOrNull()
            val nextPreviews = nextCard?.let { computePreviews(it, prefs, now) }.orEmpty()
            val isGoodOrEasy = rating == Rating.GOOD || rating == Rating.EASY

            _studyState.value = state.copy(
                queue = remaining,
                isAnswerRevealed = false,
                cardShownAtMillis = now,
                reviewedInSession = state.reviewedInSession + 1,
                goodOrEasyInSession = state.goodOrEasyInSession + if (isGoodOrEasy) 1 else 0,
                undoStack = state.undoStack + UndoSnapshot(card, log.id, rating),
                previews = nextPreviews,
                isSessionComplete = remaining.isEmpty()
            )
        }
    }

    fun undoLastRating() {
        val state = _studyState.value
        val last = state.undoStack.lastOrNull() ?: return
        val prefs = preferences.value
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.undoReview(last.previousCard, last.logId)
            val filtered = state.queue.filterNot { it.id == last.previousCard.id }
            val restoredQueue = listOf(last.previousCard) + filtered
            val wasGoodOrEasy = last.rating == Rating.GOOD || last.rating == Rating.EASY
            _studyState.value = state.copy(
                queue = restoredQueue,
                isAnswerRevealed = false,
                cardShownAtMillis = now,
                reviewedInSession = (state.reviewedInSession - 1).coerceAtLeast(0),
                goodOrEasyInSession = (state.goodOrEasyInSession - if (wasGoodOrEasy) 1 else 0).coerceAtLeast(0),
                undoStack = state.undoStack.dropLast(1),
                previews = computePreviews(last.previousCard, prefs, now),
                isSessionComplete = false
            )
        }
    }

    private fun buildOptions(prefs: AppPreferences): SchedulingOptions = SchedulingOptions(
        desiredRetention = prefs.desiredRetention.toDouble(),
        learningStepsMinutes = SchedulerFactory.parseLearningSteps(prefs.learningStepsMinutes)
    )

    private fun computePreviews(
        card: CardEntity,
        prefs: AppPreferences,
        nowMillis: Long
    ): Map<Rating, SchedulingResult> =
        SchedulerFactory.get(prefs.schedulerType).previewAll(card, nowMillis, buildOptions(prefs))

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(lang) }
    }

    fun setSchedulerType(type: SchedulerType) {
        viewModelScope.launch {
            prefsRepo.setSchedulerType(type)
            // Refresh study previews if active
            val current = _studyState.value.currentCard
            if (current != null) {
                val updatedPrefs = preferences.value.copy(schedulerType = type)
                _studyState.update {
                    it.copy(previews = computePreviews(current, updatedPrefs, System.currentTimeMillis()))
                }
            }
        }
    }

    fun setDesiredRetention(value: Float) {
        viewModelScope.launch { prefsRepo.setDesiredRetention(value) }
    }

    fun setLearningSteps(value: String) {
        viewModelScope.launch { prefsRepo.setLearningSteps(value) }
    }

    fun setFuriganaMode(mode: FuriganaMode) {
        viewModelScope.launch { prefsRepo.setFuriganaMode(mode) }
    }

    fun setShowRomaji(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowRomaji(show) }
    }

    fun setAutoPlayAudio(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoPlayAudio(enabled) }
    }

    fun setDailyNewLimit(limit: Int) {
        viewModelScope.launch { prefsRepo.setDailyNewLimit(limit) }
    }

    fun setDailyReviewLimit(limit: Int) {
        viewModelScope.launch { prefsRepo.setDailyReviewLimit(limit) }
    }

    // --- Multi-format Import / Export ---
    fun exportPackage(
        context: Context,
        uri: Uri,
        format: ExportFormat,
        selectedDeckId: String?,
        includeScheduling: Boolean,
        successWithDecksFmt: String,
        successCardsOnlyFmt: String,
        emptyErrorMsg: String,
        genericErrorMsg: String
    ) {
        if (_isExporting.value) return
        _isExporting.value = true
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val allDecks = repository.getAllDecksSync()
                    val allCards = repository.getAllCardsSync()
                    val targetDecks = if (selectedDeckId != null) {
                        allDecks.filter { it.id == selectedDeckId }
                    } else {
                        allDecks
                    }
                    val targetDeckIds = targetDecks.map { it.id }.toSet()
                    val targetCards = allCards.filter { it.deckId in targetDeckIds }
                    val logs = if (includeScheduling && (format == ExportFormat.APKG || format == ExportFormat.COLPKG)) {
                        repository.getAllReviewLogsSync().filter { it.deckId in targetDeckIds }
                    } else {
                        emptyList()
                    }
                    AnkiPackageExporter.exportToUri(
                        context = context.applicationContext,
                        uri = uri,
                        format = format,
                        decks = targetDecks,
                        cards = targetCards,
                        reviewLogs = logs,
                        includeScheduling = includeScheduling
                    )
                }
                result.onSuccess { exported ->
                    val msg = if (exported.deckCount > 0) {
                        String.format(successWithDecksFmt, exported.deckCount, exported.cardCount)
                    } else {
                        String.format(successCardsOnlyFmt, exported.cardCount)
                    }
                    postToast(msg)
                }.onFailure { err ->
                    val msg = when ((err as? ExportException)?.reason) {
                        ExportErrorReason.EMPTY_EXPORT -> emptyErrorMsg
                        else -> genericErrorMsg
                    }
                    postToast(msg)
                }
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun importPackage(
        context: Context,
        uri: Uri,
        targetDeckId: String?,
        createDeckFromFilename: Boolean,
        successWithDecksFmt: String,
        successCardsOnlyFmt: String,
        zstdErrorMsg: String,
        emptyErrorMsg: String,
        genericErrorMsg: String
    ) {
        if (_isImporting.value) return
        _isImporting.value = true
        viewModelScope.launch {
            try {
                val existingDecks = decksWithStats.value.map { it.deck }
                val result = withContext(Dispatchers.IO) {
                    AnkiPackageImporter.importFromUri(
                        context = context.applicationContext,
                        uri = uri,
                        existingDecks = existingDecks,
                        targetDeckId = targetDeckId,
                        createDeckFromFilename = createDeckFromFilename
                    )
                }
                result.onSuccess { pkg ->
                    repository.importDecksAndCards(pkg.decks, pkg.cards)
                    val msg = if (pkg.decks.isNotEmpty()) {
                        String.format(successWithDecksFmt, pkg.decks.size, pkg.cards.size)
                    } else {
                        String.format(successCardsOnlyFmt, pkg.cards.size)
                    }
                    postToast(msg)
                }.onFailure { err ->
                    val msg = when ((err as? ImportException)?.reason) {
                        ImportErrorReason.ZSTD_ONLY_APKG -> zstdErrorMsg
                        ImportErrorReason.EMPTY_FILE -> emptyErrorMsg
                        else -> genericErrorMsg
                    }
                    postToast(msg)
                }
            } finally {
                _isImporting.value = false
            }
        }
    }

    // --- Optional Cloud Sync ---
    fun triggerCloudSync(doneFmt: String, failFmt: String) {
        if (_syncStatus.value is SyncStatus.Syncing) return
        _syncStatus.value = SyncStatus.Syncing
        viewModelScope.launch {
            cloudSyncRepo.syncAll()
                .onSuccess { summary ->
                    prefsRepo.setLastCloudSync(summary.syncedAtMillis)
                    _syncStatus.value = SyncStatus.Success(summary)
                    val up = summary.decksUploaded + summary.cardsUploaded + summary.logsUploaded
                    val down = summary.decksDownloaded + summary.cardsDownloaded + summary.logsDownloaded
                    postToast(String.format(doneFmt, up, down))
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Sync error"
                    _syncStatus.value = SyncStatus.Error(msg)
                    postToast(String.format(failFmt, msg))
                }
        }
    }

    fun resetSyncStatus() {
        _syncStatus.value = SyncStatus.Idle
    }

    private fun computeStats(cards: List<CardEntity>, logs: List<ReviewLogEntity>): StatsSnapshot {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val todayStart = CardsRepository.startOfDayMillis(now)

        val reviewedToday = logs.count { it.reviewedAtMillis >= todayStart }
        val passCount = logs.count { it.rating >= Rating.HARD.value }
        val retention = if (logs.isEmpty()) 0 else ((passCount * 100f) / logs.size).toInt()

        // Streak calculation
        val daysWithReviews = logs.map { CardsRepository.startOfDayMillis(it.reviewedAtMillis) }.toSet()
        var streak = 0
        var checkDay = if (daysWithReviews.contains(todayStart)) todayStart else todayStart - dayMs
        while (daysWithReviews.contains(checkDay)) {
            streak++
            checkDay -= dayMs
        }

        // 12-week (84 days) heatmap ending today
        val heatmap = MutableList(84) { 0 }
        logs.forEach { log ->
            val logDay = CardsRepository.startOfDayMillis(log.reviewedAtMillis)
            val daysAgo = ((todayStart - logDay) / dayMs).toInt()
            if (daysAgo in 0 until 84) {
                heatmap[83 - daysAgo] += 1
            }
        }

        // 7-day forecast
        val forecast = MutableList(7) { 0 }
        cards.filter { !it.isSuspended }.forEach { card ->
            val state = CardState.fromCode(card.cardState)
            if (state == CardState.REVIEW || state == CardState.LEARNING || state == CardState.RELEARNING) {
                val dueDay = CardsRepository.startOfDayMillis(card.dueAtMillis)
                val diffDays = ((dueDay - todayStart) / dayMs).toInt()
                val bucket = diffDays.coerceAtLeast(0)
                if (bucket in 0 until 7) {
                    forecast[bucket] += 1
                }
            }
        }

        val newCount = cards.count { CardState.fromCode(it.cardState) == CardState.NEW }
        val learnCount = cards.count {
            val s = CardState.fromCode(it.cardState)
            s == CardState.LEARNING || s == CardState.RELEARNING
        }
        val youngReview = cards.count {
            CardState.fromCode(it.cardState) == CardState.REVIEW && it.intervalDays < 21.0
        }
        val matureCount = cards.count {
            CardState.fromCode(it.cardState) == CardState.REVIEW && it.intervalDays >= 21.0
        }

        return StatsSnapshot(
            totalReviews = logs.size,
            reviewedToday = reviewedToday,
            retentionPercent = retention,
            currentStreakDays = streak,
            newCards = newCount,
            learningCards = learnCount,
            reviewCards = youngReview,
            matureCards = matureCount,
            heatmapCounts = heatmap,
            forecast7Days = forecast
        )
    }

    companion object {
        fun dayLabelShort(daysAhead: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, daysAhead)
            return "${cal.get(Calendar.DAY_OF_MONTH)}"
        }
    }
}
