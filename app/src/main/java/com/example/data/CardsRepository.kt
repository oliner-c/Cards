package com.example.data

import com.example.data.local.CardsDao
import com.example.data.local.StarterDeckSeeder
import com.example.data.model.CardEntity
import com.example.data.model.CardState
import com.example.data.model.DeckEntity
import com.example.data.model.ReviewLogEntity
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.UUID

class CardsRepository(private val dao: CardsDao) {
    val activeDecks: Flow<List<DeckEntity>> = dao.observeActiveDecks()
    val allActiveCards: Flow<List<CardEntity>> = dao.observeAllActiveCards()
    val allReviewLogs: Flow<List<ReviewLogEntity>> = dao.observeAllReviewLogs()

    suspend fun ensureSeeded() {
        StarterDeckSeeder.seedIfEmpty(dao)
        StarterDeckSeeder.seedMissingUiDecks(dao)
    }

    suspend fun getAllDecksSync(): List<DeckEntity> = dao.getAllDecksSync().filter { !it.isDeleted }

    suspend fun getAllCardsSync(): List<CardEntity> = dao.getAllCardsSync().filter { !it.isDeleted }

    suspend fun getAllReviewLogsSync(): List<ReviewLogEntity> = dao.getAllReviewLogsSync()

    suspend fun saveDeck(deck: DeckEntity) {
        val now = System.currentTimeMillis()
        dao.upsertDeck(deck.copy(updatedAt = now, isDeleted = false))
    }

    suspend fun softDeleteDeck(deckId: String) {
        val existing = dao.getDeckById(deckId) ?: return
        val now = System.currentTimeMillis()
        dao.updateDeck(existing.copy(isDeleted = true, updatedAt = now))
        val deckCards = dao.getAllCardsSync().filter { it.deckId == deckId && !it.isDeleted }
        if (deckCards.isNotEmpty()) {
            dao.upsertCards(deckCards.map { it.copy(isDeleted = true, updatedAt = now) })
        }
    }

    suspend fun saveCard(card: CardEntity) {
        val now = System.currentTimeMillis()
        dao.upsertCard(card.copy(updatedAt = now, isDeleted = false))
    }

    suspend fun saveCards(cards: List<CardEntity>) {
        if (cards.isEmpty()) return
        dao.upsertCards(cards)
    }

    suspend fun importDecksAndCards(decks: List<DeckEntity>, cards: List<CardEntity>) {
        if (decks.isEmpty() && cards.isEmpty()) return
        dao.upsertDecksAndCards(decks, cards)
    }

    suspend fun softDeleteCard(cardId: String) {
        val existing = dao.getCardById(cardId) ?: return
        dao.updateCard(existing.copy(isDeleted = true, updatedAt = System.currentTimeMillis()))
    }

    suspend fun toggleSuspendCard(cardId: String) {
        val existing = dao.getCardById(cardId) ?: return
        dao.updateCard(existing.copy(isSuspended = !existing.isSuspended, updatedAt = System.currentTimeMillis()))
    }

    suspend fun resetCardProgress(cardId: String) {
        val existing = dao.getCardById(cardId) ?: return
        val now = System.currentTimeMillis()
        dao.updateCard(
            existing.copy(
                cardState = CardState.NEW.code,
                dueAtMillis = now,
                intervalDays = 0.0,
                reps = 0,
                lapses = 0,
                easeFactor = 2.5,
                learningStep = 0,
                stability = 0.0,
                difficulty = 0.0,
                lastReviewAtMillis = 0L,
                updatedAt = now
            )
        )
    }

    suspend fun buildStudyQueue(
        deckId: String,
        dailyNewLimitOverride: Int? = null,
        dailyReviewLimitOverride: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): List<CardEntity> {
        val deck = dao.getDeckById(deckId) ?: return emptyList()
        val candidates = dao.getStudyCandidates(deckId)
        val startOfDay = startOfDayMillis(nowMillis)

        val newLimit = (dailyNewLimitOverride ?: deck.newCardsPerDay).coerceAtLeast(1)
        val reviewLimit = (dailyReviewLimitOverride ?: deck.maxReviewsPerDay).coerceAtLeast(1)

        val newDoneToday = dao.countNewReviewedTodayForDeck(deckId, startOfDay)
        val reviewsDoneToday = dao.countReviewsTodayForDeck(deckId, startOfDay)

        val remainingNew = (newLimit - newDoneToday).coerceAtLeast(0)
        val remainingReviews = (reviewLimit - reviewsDoneToday).coerceAtLeast(0)

        val learning = candidates
            .filter {
                val st = CardState.fromCode(it.cardState)
                (st == CardState.LEARNING || st == CardState.RELEARNING) && it.dueAtMillis <= nowMillis + 60_000L * 20
            }
            .sortedBy { it.dueAtMillis }

        val dueReviews = candidates
            .filter { CardState.fromCode(it.cardState) == CardState.REVIEW && it.dueAtMillis <= nowMillis }
            .sortedBy { it.dueAtMillis }
            .take(remainingReviews)

        val newCards = candidates
            .filter { CardState.fromCode(it.cardState) == CardState.NEW }
            .sortedBy { it.createdAt }
            .take(remainingNew)

        return learning + dueReviews + newCards
    }

    suspend fun commitReview(
        updatedCard: CardEntity,
        rating: Int,
        schedulerUsed: String,
        previousState: String,
        newState: String,
        scheduledDays: Double,
        elapsedDays: Double,
        durationMs: Long,
        reviewedAtMillis: Long
    ): ReviewLogEntity {
        val log = ReviewLogEntity(
            id = UUID.randomUUID().toString(),
            cardId = updatedCard.id,
            deckId = updatedCard.deckId,
            rating = rating,
            schedulerUsed = schedulerUsed,
            previousState = previousState,
            newState = newState,
            scheduledDays = scheduledDays,
            elapsedDays = elapsedDays,
            reviewDurationMs = durationMs.coerceAtLeast(0L),
            reviewedAtMillis = reviewedAtMillis
        )
        dao.commitReview(updatedCard, log)
        return log
    }

    suspend fun undoReview(previousCard: CardEntity, logId: String) {
        dao.undoReview(previousCard, logId)
    }

    companion object {
        fun startOfDayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
            val cal = Calendar.getInstance()
            cal.timeInMillis = nowMillis
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}
