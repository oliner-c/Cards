package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.CardEntity
import com.example.data.model.DeckEntity
import com.example.data.model.ReviewLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardsDao {
    // Decks
    @Query("SELECT * FROM decks WHERE isDeleted = 0 ORDER BY createdAt ASC")
    fun observeActiveDecks(): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks")
    suspend fun getAllDecksSync(): List<DeckEntity>

    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    suspend fun getDeckById(deckId: String): DeckEntity?

    @Query("SELECT COUNT(*) FROM decks")
    suspend fun countDecks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeck(deck: DeckEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDecks(decks: List<DeckEntity>)

    @Update
    suspend fun updateDeck(deck: DeckEntity)

    // Cards
    @Query("SELECT * FROM cards WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAllActiveCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND isDeleted = 0 ORDER BY createdAt ASC")
    fun observeCardsByDeck(deckId: String): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND isDeleted = 0 AND isSuspended = 0")
    suspend fun getStudyCandidates(deckId: String): List<CardEntity>

    @Query("SELECT * FROM cards")
    suspend fun getAllCardsSync(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE id = :cardId LIMIT 1")
    suspend fun getCardById(cardId: String): CardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCard(card: CardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCards(cards: List<CardEntity>)

    @Update
    suspend fun updateCard(card: CardEntity)

    // Review logs
    @Query("SELECT * FROM review_logs ORDER BY reviewedAtMillis DESC")
    fun observeAllReviewLogs(): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs ORDER BY reviewedAtMillis DESC")
    suspend fun getAllReviewLogsSync(): List<ReviewLogEntity>

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAtMillis >= :startOfDayMillis AND deckId = :deckId AND previousState = 'NEW'")
    suspend fun countNewReviewedTodayForDeck(deckId: String, startOfDayMillis: Long): Int

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAtMillis >= :startOfDayMillis AND deckId = :deckId AND previousState = 'REVIEW'")
    suspend fun countReviewsTodayForDeck(deckId: String, startOfDayMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewLog(log: ReviewLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewLogs(logs: List<ReviewLogEntity>)

    @Query("DELETE FROM review_logs WHERE id = :logId")
    suspend fun deleteReviewLogById(logId: String)

    @Transaction
    suspend fun commitReview(updatedCard: CardEntity, log: ReviewLogEntity) {
        updateCard(updatedCard)
        insertReviewLog(log)
    }

    @Transaction
    suspend fun undoReview(previousCard: CardEntity, logId: String) {
        updateCard(previousCard)
        deleteReviewLogById(logId)
    }

    @Transaction
    suspend fun upsertDecksAndCards(decks: List<DeckEntity>, cards: List<CardEntity>) {
        if (decks.isNotEmpty()) upsertDecks(decks)
        if (cards.isNotEmpty()) upsertCards(cards)
    }
}
