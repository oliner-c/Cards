package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val nameEn: String = "",
    val nameJa: String = "",
    val description: String = "",
    val descriptionEn: String = "",
    val descriptionJa: String = "",
    val kanjiBadge: String = "語",
    val accentTag: String = DeckAccent.INDIGO.code,
    val newCardsPerDay: Int = 20,
    val maxReviewsPerDay: Int = 200,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId"), Index("dueAtMillis")]
)
data class CardEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val deckId: String,
    val front: String,
    val reading: String = "",
    val romaji: String = "",
    val meaningRu: String = "",
    val meaningEn: String = "",
    val exampleJp: String = "",
    val exampleTranslationRu: String = "",
    val exampleTranslationEn: String = "",
    val notes: String = "",
    val tags: String = "",
    // SRS state fields
    val cardState: String = CardState.NEW.code,
    val dueAtMillis: Long = System.currentTimeMillis(),
    val intervalDays: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    // SM-2 specific
    val easeFactor: Double = 2.5,
    val learningStep: Int = 0,
    // FSRS v5 specific
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val lastReviewAtMillis: Long = 0L,
    // Flags & sync metadata
    val isSuspended: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "review_logs",
    indices = [Index("cardId"), Index("deckId"), Index("reviewedAtMillis")]
)
data class ReviewLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val cardId: String,
    val deckId: String,
    val rating: Int,
    val schedulerUsed: String,
    val previousState: String,
    val newState: String,
    val scheduledDays: Double,
    val elapsedDays: Double,
    val reviewDurationMs: Long = 0L,
    val reviewedAtMillis: Long = System.currentTimeMillis()
)
