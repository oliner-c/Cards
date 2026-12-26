package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.CardsDao
import com.example.data.model.CardEntity
import com.example.data.model.DeckEntity
import com.example.data.model.ReviewLogEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class SyncSummary(
    val decksUploaded: Int,
    val decksDownloaded: Int,
    val cardsUploaded: Int,
    val cardsDownloaded: Int,
    val logsUploaded: Int,
    val logsDownloaded: Int,
    val syncedAtMillis: Long
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val dao: CardsDao
) {
    constructor(context: Context, dao: CardsDao) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        dao
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before syncing with Firestore.")
        }
        return uid
    }

    suspend fun syncAll(): Result<SyncSummary> {
        var currentPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val decksRef = userDoc.collection("decks")
            val cardsRef = userDoc.collection("cards")
            val logsRef = userDoc.collection("reviewLogs")

            // 1. Sync Decks (last-write-wins by clientUpdatedAt)
            currentPath = decksRef.path
            val localDecks = dao.getAllDecksSync().associateBy { it.id }
            val remoteDeckSnap = decksRef.get().await()
            val remoteDecks = remoteDeckSnap.documents.associate { it.id to it }

            var decksUp = 0
            var decksDown = 0
            val decksToSaveLocally = mutableListOf<DeckEntity>()

            for (doc in remoteDeckSnap.documents) {
                val remoteUpdated = (doc.get("clientUpdatedAt") as? Number)?.toLong() ?: 0L
                val local = localDecks[doc.id]
                if (local == null || remoteUpdated > local.updatedAt) {
                    decksToSaveLocally.add(doc.toDeckEntity())
                    decksDown++
                }
            }
            if (decksToSaveLocally.isNotEmpty()) {
                dao.upsertDecks(decksToSaveLocally)
            }

            for ((id, local) in localDecks) {
                val remoteDoc = remoteDecks[id]
                val remoteUpdated = (remoteDoc?.get("clientUpdatedAt") as? Number)?.toLong() ?: -1L
                if (remoteDoc == null) {
                    currentPath = "${decksRef.path}/$id"
                    decksRef.document(id).set(local.toCreateMap(uid)).await()
                    decksUp++
                } else if (local.updatedAt > remoteUpdated) {
                    currentPath = "${decksRef.path}/$id"
                    decksRef.document(id).update(local.toUpdateMap()).await()
                    decksUp++
                }
            }

            // 2. Sync Cards (last-write-wins by clientUpdatedAt)
            currentPath = cardsRef.path
            val localCards = dao.getAllCardsSync().associateBy { it.id }
            val remoteCardSnap = cardsRef.get().await()
            val remoteCards = remoteCardSnap.documents.associate { it.id to it }

            var cardsUp = 0
            var cardsDown = 0
            val cardsToSaveLocally = mutableListOf<CardEntity>()

            for (doc in remoteCardSnap.documents) {
                val remoteUpdated = (doc.get("clientUpdatedAt") as? Number)?.toLong() ?: 0L
                val local = localCards[doc.id]
                if (local == null || remoteUpdated > local.updatedAt) {
                    cardsToSaveLocally.add(doc.toCardEntity())
                    cardsDown++
                }
            }
            if (cardsToSaveLocally.isNotEmpty()) {
                dao.upsertCards(cardsToSaveLocally)
            }

            for ((id, local) in localCards) {
                val remoteDoc = remoteCards[id]
                val remoteUpdated = (remoteDoc?.get("clientUpdatedAt") as? Number)?.toLong() ?: -1L
                if (remoteDoc == null) {
                    currentPath = "${cardsRef.path}/$id"
                    cardsRef.document(id).set(local.toCreateMap(uid)).await()
                    cardsUp++
                } else if (local.updatedAt > remoteUpdated) {
                    currentPath = "${cardsRef.path}/$id"
                    cardsRef.document(id).update(local.toUpdateMap()).await()
                    cardsUp++
                }
            }

            // 3. Sync Review Logs (append-only union)
            currentPath = logsRef.path
            val localLogs = dao.getAllReviewLogsSync().associateBy { it.id }
            val remoteLogSnap = logsRef.get().await()
            val remoteLogIds = remoteLogSnap.documents.map { it.id }.toSet()

            var logsUp = 0
            var logsDown = 0
            val logsToSaveLocally = mutableListOf<ReviewLogEntity>()

            for (doc in remoteLogSnap.documents) {
                if (!localLogs.containsKey(doc.id)) {
                    logsToSaveLocally.add(doc.toReviewLogEntity())
                    logsDown++
                }
            }
            if (logsToSaveLocally.isNotEmpty()) {
                dao.upsertReviewLogs(logsToSaveLocally)
            }

            for ((id, log) in localLogs) {
                if (!remoteLogIds.contains(id)) {
                    currentPath = "${logsRef.path}/$id"
                    logsRef.document(id).set(log.toCreateMap(uid)).await()
                    logsUp++
                }
            }

            Result.success(
                SyncSummary(
                    decksUploaded = decksUp,
                    decksDownloaded = decksDown,
                    cardsUploaded = cardsUp,
                    cardsDownloaded = cardsDown,
                    logsUploaded = logsUp,
                    logsDownloaded = logsDown,
                    syncedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    private fun DeckEntity.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.take(120).ifEmpty { "Deck" },
        "nameEn" to nameEn.take(120),
        "nameJa" to nameJa.take(120),
        "description" to description.take(500),
        "descriptionEn" to descriptionEn.take(500),
        "descriptionJa" to descriptionJa.take(500),
        "kanjiBadge" to kanjiBadge.take(16),
        "accentTag" to accentTag.takeIf { it in setOf("INDIGO", "VERMILION", "MOSS", "OCHRE") }.orEmpty().ifEmpty { "INDIGO" },
        "newCardsPerDay" to newCardsPerDay.coerceIn(1, 500),
        "maxReviewsPerDay" to maxReviewsPerDay.coerceIn(1, 2000),
        "deleted" to isDeleted,
        "clientCreatedAt" to createdAt.coerceAtLeast(0L),
        "clientUpdatedAt" to updatedAt.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun DeckEntity.toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.take(120).ifEmpty { "Deck" },
        "nameEn" to nameEn.take(120),
        "nameJa" to nameJa.take(120),
        "description" to description.take(500),
        "descriptionEn" to descriptionEn.take(500),
        "descriptionJa" to descriptionJa.take(500),
        "kanjiBadge" to kanjiBadge.take(16),
        "accentTag" to accentTag.takeIf { it in setOf("INDIGO", "VERMILION", "MOSS", "OCHRE") }.orEmpty().ifEmpty { "INDIGO" },
        "newCardsPerDay" to newCardsPerDay.coerceIn(1, 500),
        "maxReviewsPerDay" to maxReviewsPerDay.coerceIn(1, 2000),
        "deleted" to isDeleted,
        "clientUpdatedAt" to updatedAt.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun CardEntity.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "deckId" to deckId,
        "front" to front.take(300).ifEmpty { "?" },
        "reading" to reading.take(300),
        "romaji" to romaji.take(300),
        "meaningRu" to meaningRu.take(500),
        "meaningEn" to meaningEn.take(500),
        "exampleJp" to exampleJp.take(600),
        "exampleTranslationRu" to exampleTranslationRu.take(600),
        "exampleTranslationEn" to exampleTranslationEn.take(600),
        "notes" to notes.take(1000),
        "tags" to tags.take(300),
        "cardState" to cardState.takeIf { it in setOf("NEW", "LEARNING", "REVIEW", "RELEARNING") }.orEmpty().ifEmpty { "NEW" },
        "dueAtMillis" to dueAtMillis.coerceAtLeast(0L),
        "intervalDays" to intervalDays.coerceAtLeast(0.0),
        "reps" to reps.coerceAtLeast(0),
        "lapses" to lapses.coerceAtLeast(0),
        "easeFactor" to easeFactor.coerceIn(1.0, 10.0),
        "learningStep" to learningStep.coerceIn(0, 100),
        "stability" to stability.coerceAtLeast(0.0),
        "difficulty" to difficulty.coerceIn(0.0, 10.0),
        "lastReviewAtMillis" to lastReviewAtMillis.coerceAtLeast(0L),
        "suspended" to isSuspended,
        "deleted" to isDeleted,
        "clientCreatedAt" to createdAt.coerceAtLeast(0L),
        "clientUpdatedAt" to updatedAt.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun CardEntity.toUpdateMap(): Map<String, Any> = mapOf(
        "deckId" to deckId,
        "front" to front.take(300).ifEmpty { "?" },
        "reading" to reading.take(300),
        "romaji" to romaji.take(300),
        "meaningRu" to meaningRu.take(500),
        "meaningEn" to meaningEn.take(500),
        "exampleJp" to exampleJp.take(600),
        "exampleTranslationRu" to exampleTranslationRu.take(600),
        "exampleTranslationEn" to exampleTranslationEn.take(600),
        "notes" to notes.take(1000),
        "tags" to tags.take(300),
        "cardState" to cardState.takeIf { it in setOf("NEW", "LEARNING", "REVIEW", "RELEARNING") }.orEmpty().ifEmpty { "NEW" },
        "dueAtMillis" to dueAtMillis.coerceAtLeast(0L),
        "intervalDays" to intervalDays.coerceAtLeast(0.0),
        "reps" to reps.coerceAtLeast(0),
        "lapses" to lapses.coerceAtLeast(0),
        "easeFactor" to easeFactor.coerceIn(1.0, 10.0),
        "learningStep" to learningStep.coerceIn(0, 100),
        "stability" to stability.coerceAtLeast(0.0),
        "difficulty" to difficulty.coerceIn(0.0, 10.0),
        "lastReviewAtMillis" to lastReviewAtMillis.coerceAtLeast(0L),
        "suspended" to isSuspended,
        "deleted" to isDeleted,
        "clientUpdatedAt" to updatedAt.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun ReviewLogEntity.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "cardId" to cardId,
        "deckId" to deckId,
        "rating" to rating.coerceIn(1, 4),
        "schedulerUsed" to schedulerUsed.takeIf { it in setOf("FSRS_V5", "SM2") }.orEmpty().ifEmpty { "FSRS_V5" },
        "previousState" to previousState.takeIf { it in setOf("NEW", "LEARNING", "REVIEW", "RELEARNING") }.orEmpty().ifEmpty { "NEW" },
        "newState" to newState.takeIf { it in setOf("NEW", "LEARNING", "REVIEW", "RELEARNING") }.orEmpty().ifEmpty { "LEARNING" },
        "scheduledDays" to scheduledDays.coerceAtLeast(0.0),
        "elapsedDays" to elapsedDays.coerceAtLeast(0.0),
        "reviewDurationMs" to reviewDurationMs.coerceAtLeast(0L),
        "reviewedAtMillis" to reviewedAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun DocumentSnapshot.toDeckEntity(): DeckEntity = DeckEntity(
        id = id,
        name = getString("name").orEmpty(),
        nameEn = getString("nameEn").orEmpty(),
        nameJa = getString("nameJa").orEmpty(),
        description = getString("description").orEmpty(),
        descriptionEn = getString("descriptionEn").orEmpty(),
        descriptionJa = getString("descriptionJa").orEmpty(),
        kanjiBadge = getString("kanjiBadge").orEmpty().ifEmpty { "語" },
        accentTag = getString("accentTag").orEmpty().ifEmpty { "INDIGO" },
        newCardsPerDay = (get("newCardsPerDay") as? Number)?.toInt() ?: 20,
        maxReviewsPerDay = (get("maxReviewsPerDay") as? Number)?.toInt() ?: 200,
        createdAt = (get("clientCreatedAt") as? Number)?.toLong() ?: System.currentTimeMillis(),
        updatedAt = (get("clientUpdatedAt") as? Number)?.toLong() ?: System.currentTimeMillis(),
        isDeleted = getBoolean("deleted") ?: false
    )

    private fun DocumentSnapshot.toCardEntity(): CardEntity = CardEntity(
        id = id,
        deckId = getString("deckId").orEmpty(),
        front = getString("front").orEmpty(),
        reading = getString("reading").orEmpty(),
        romaji = getString("romaji").orEmpty(),
        meaningRu = getString("meaningRu").orEmpty(),
        meaningEn = getString("meaningEn").orEmpty(),
        exampleJp = getString("exampleJp").orEmpty(),
        exampleTranslationRu = getString("exampleTranslationRu").orEmpty(),
        exampleTranslationEn = getString("exampleTranslationEn").orEmpty(),
        notes = getString("notes").orEmpty(),
        tags = getString("tags").orEmpty(),
        cardState = getString("cardState").orEmpty().ifEmpty { "NEW" },
        dueAtMillis = (get("dueAtMillis") as? Number)?.toLong() ?: 0L,
        intervalDays = (get("intervalDays") as? Number)?.toDouble() ?: 0.0,
        reps = (get("reps") as? Number)?.toInt() ?: 0,
        lapses = (get("lapses") as? Number)?.toInt() ?: 0,
        easeFactor = (get("easeFactor") as? Number)?.toDouble() ?: 2.5,
        learningStep = (get("learningStep") as? Number)?.toInt() ?: 0,
        stability = (get("stability") as? Number)?.toDouble() ?: 0.0,
        difficulty = (get("difficulty") as? Number)?.toDouble() ?: 0.0,
        lastReviewAtMillis = (get("lastReviewAtMillis") as? Number)?.toLong() ?: 0L,
        isSuspended = getBoolean("suspended") ?: false,
        createdAt = (get("clientCreatedAt") as? Number)?.toLong() ?: System.currentTimeMillis(),
        updatedAt = (get("clientUpdatedAt") as? Number)?.toLong() ?: System.currentTimeMillis(),
        isDeleted = getBoolean("deleted") ?: false
    )

    private fun DocumentSnapshot.toReviewLogEntity(): ReviewLogEntity = ReviewLogEntity(
        id = id,
        cardId = getString("cardId").orEmpty(),
        deckId = getString("deckId").orEmpty(),
        rating = (get("rating") as? Number)?.toInt() ?: 3,
        schedulerUsed = getString("schedulerUsed").orEmpty().ifEmpty { "FSRS_V5" },
        previousState = getString("previousState").orEmpty().ifEmpty { "NEW" },
        newState = getString("newState").orEmpty().ifEmpty { "LEARNING" },
        scheduledDays = (get("scheduledDays") as? Number)?.toDouble() ?: 0.0,
        elapsedDays = (get("elapsedDays") as? Number)?.toDouble() ?: 0.0,
        reviewDurationMs = (get("reviewDurationMs") as? Number)?.toLong() ?: 0L,
        reviewedAtMillis = (get("reviewedAtMillis") as? Number)?.toLong() ?: System.currentTimeMillis()
    )
}
