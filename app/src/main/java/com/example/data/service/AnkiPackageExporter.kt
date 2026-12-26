package com.example.data.service

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.data.model.CardEntity
import com.example.data.model.CardState
import com.example.data.model.DeckEntity
import com.example.data.model.ReviewLogEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.OutputStreamWriter
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    val badge: String
) {
    APKG("apkg", "application/octet-stream", ".apkg"),
    COLPKG("colpkg", "application/octet-stream", ".colpkg"),
    TXT("txt", "text/plain", ".txt"),
    CSV("csv", "text/csv", ".csv"),
    TSV("tsv", "text/tab-separated-values", ".tsv")
}

data class ExportResult(
    val deckCount: Int,
    val cardCount: Int
)

enum class ExportErrorReason {
    EMPTY_EXPORT,
    WRITE_FAILED
}

class ExportException(
    val reason: ExportErrorReason,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * Unified zero-permission SAF exporter mirroring AnkiPackageImporter:
 * - Anki packages: .apkg and .colpkg (ZIP containing valid collection.anki2 SQLite + media JSON)
 * - Plain text & spreadsheets: .txt, .tsv, and RFC-4180 .csv with Anki headers
 */
object AnkiPackageExporter {
    private const val FIELD_SEP = '\u001F'
    private const val ANKI_MODEL_ID = 1700000001001L
    private const val DEFAULT_DECK_ID = 1L
    private val TEXT_COLUMNS = listOf(
        "deck",
        "front",
        "reading",
        "romaji",
        "meaningRu",
        "meaningEn",
        "exampleJp",
        "exampleRu",
        "exampleEn",
        "notes",
        "tags"
    )

    fun suggestedFileName(
        format: ExportFormat,
        selectedDeck: DeckEntity?
    ): String {
        val rawBase = selectedDeck?.name?.trim()?.takeIf { it.isNotEmpty() } ?: "cards_jp_export"
        val safeBase = rawBase
            .replace(Regex("""[\\/:*?"<>|]+"""), "_")
            .replace(Regex("""\s+"""), "_")
            .trim('_')
            .take(48)
            .ifBlank { "cards_jp_export" }
        return "$safeBase.${format.extension}"
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        format: ExportFormat,
        decks: List<DeckEntity>,
        cards: List<CardEntity>,
        reviewLogs: List<ReviewLogEntity>,
        includeScheduling: Boolean
    ): Result<ExportResult> {
        return try {
            if (decks.isEmpty() && cards.isEmpty()) {
                return Result.failure(
                    ExportException(ExportErrorReason.EMPTY_EXPORT, "Nothing to export")
                )
            }
            val result = when (format) {
                ExportFormat.APKG, ExportFormat.COLPKG -> exportAnkiArchive(
                    context = context,
                    uri = uri,
                    decks = decks,
                    cards = cards,
                    reviewLogs = if (includeScheduling) reviewLogs else emptyList(),
                    includeScheduling = includeScheduling
                )
                ExportFormat.TXT, ExportFormat.TSV -> exportDelimitedText(
                    context = context,
                    uri = uri,
                    delimiter = '\t',
                    separatorHeader = "tab",
                    decks = decks,
                    cards = cards
                )
                ExportFormat.CSV -> exportDelimitedText(
                    context = context,
                    uri = uri,
                    delimiter = ',',
                    separatorHeader = "comma",
                    decks = decks,
                    cards = cards
                )
            }
            Result.success(result)
        } catch (e: ExportException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                ExportException(ExportErrorReason.WRITE_FAILED, e.localizedMessage ?: "Export failed", e)
            )
        }
    }

    // ------------------------------------------------------------------------
    // .txt / .csv / .tsv Writer (Anki headers + RFC-4180 quotes)
    // ------------------------------------------------------------------------

    private fun exportDelimitedText(
        context: Context,
        uri: Uri,
        delimiter: Char,
        separatorHeader: String,
        decks: List<DeckEntity>,
        cards: List<CardEntity>
    ): ExportResult {
        val deckNamesById = decks.associate { it.id to it.name.replace(" / ", "::") }
        val exportedDeckIds = mutableSetOf<String>()

        val outStream = context.contentResolver.openOutputStream(uri)
            ?: throw ExportException(ExportErrorReason.WRITE_FAILED, "Unable to open output stream")

        outStream.use { raw ->
            OutputStreamWriter(raw, Charsets.UTF_8).use { writer ->
                // UTF-8 BOM helps spreadsheet apps open Japanese/Cyrillic text cleanly
                writer.write("\uFEFF")
                writer.write("#separator:$separatorHeader\n")
                writer.write("#html:false\n")
                writer.write("#deck column:1\n")
                writer.write("#tags column:${TEXT_COLUMNS.size}\n")
                writer.write("#columns:${TEXT_COLUMNS.joinToString(",")}\n")

                // Header row for human readability in spreadsheets
                writer.write(TEXT_COLUMNS.joinToString(delimiter.toString()) { formatCsvField(it, delimiter) })
                writer.write("\n")

                cards.forEach { card ->
                    val deckName = deckNamesById[card.deckId] ?: "Default"
                    exportedDeckIds.add(card.deckId)
                    val values = listOf(
                        deckName,
                        card.front,
                        card.reading,
                        card.romaji,
                        card.meaningRu,
                        card.meaningEn,
                        card.exampleJp,
                        card.exampleTranslationRu,
                        card.exampleTranslationEn,
                        card.notes,
                        card.tags
                    )
                    writer.write(values.joinToString(delimiter.toString()) { formatCsvField(it, delimiter) })
                    writer.write("\n")
                }
            }
        }

        val deckCount = if (exportedDeckIds.isNotEmpty()) exportedDeckIds.size else decks.size
        return ExportResult(deckCount = deckCount, cardCount = cards.size)
    }

    private fun formatCsvField(value: String, delimiter: Char): String {
        val needsQuoting = value.contains(delimiter) ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    // ------------------------------------------------------------------------
    // .apkg / .colpkg ZIP + SQLite collection.anki2 Writer
    // ------------------------------------------------------------------------

    private fun exportAnkiArchive(
        context: Context,
        uri: Uri,
        decks: List<DeckEntity>,
        cards: List<CardEntity>,
        reviewLogs: List<ReviewLogEntity>,
        includeScheduling: Boolean
    ): ExportResult {
        val tempDir = File(context.cacheDir, "anki_export_${UUID.randomUUID()}")
        if (!tempDir.mkdirs()) {
            throw ExportException(ExportErrorReason.WRITE_FAILED, "Unable to create temporary directory")
        }

        try {
            val dbFile = File(tempDir, "collection.anki2")
            buildAnkiSqliteDatabase(
                dbFile = dbFile,
                decks = decks,
                cards = cards,
                reviewLogs = reviewLogs,
                includeScheduling = includeScheduling
            )

            val outStream = context.contentResolver.openOutputStream(uri)
                ?: throw ExportException(ExportErrorReason.WRITE_FAILED, "Unable to open output stream")

            outStream.use { raw ->
                ZipOutputStream(BufferedOutputStream(raw)).use { zos ->
                    // 1. collection.anki2
                    zos.putNextEntry(ZipEntry("collection.anki2"))
                    FileInputStream(dbFile).use { fis ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val read = fis.read(buffer)
                            if (read == -1) break
                            zos.write(buffer, 0, read)
                        }
                    }
                    zos.closeEntry()

                    // 2. Empty media manifest JSON (required by Anki Desktop / AnkiDroid)
                    zos.putNextEntry(ZipEntry("media"))
                    zos.write("{}".toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }

            return ExportResult(deckCount = decks.size, cardCount = cards.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun buildAnkiSqliteDatabase(
        dbFile: File,
        decks: List<DeckEntity>,
        cards: List<CardEntity>,
        reviewLogs: List<ReviewLogEntity>,
        includeScheduling: Boolean
    ) {
        val nowMillis = System.currentTimeMillis()
        val nowSec = nowMillis / 1000L
        val crtSec = nowSec - (nowSec % 86_400L)

        // Assign deterministic positive Anki deck IDs
        val ankiDeckIds = mutableMapOf<String, Long>()
        decks.forEachIndexed { index, deck ->
            val id = 1700001000000L + index + 1L
            ankiDeckIds[deck.id] = id
        }

        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        db.use { sqlite ->
            // Use classic rollback journal so collection.anki2 is fully self-contained
            sqlite.rawQuery("PRAGMA journal_mode=DELETE;", null).use { it.moveToFirst() }

            createAnkiSchema(sqlite)

            sqlite.beginTransaction()
            try {
                val colValues = ContentValues().apply {
                    put("id", 1L)
                    put("crt", crtSec)
                    put("mod", nowMillis)
                    put("scm", nowMillis)
                    put("ver", 11)
                    put("dty", 0)
                    put("usn", 0)
                    put("ls", 0)
                    put("conf", buildCollectionConf().toString())
                    put("models", buildModelsJson(nowSec).toString())
                    put("decks", buildDecksJson(decks, ankiDeckIds, nowSec).toString())
                    put("dconf", buildDeckConfJson().toString())
                    put("tags", "{}")
                }
                sqlite.insertOrThrow("col", null, colValues)

                val ankiCardIdByLocalId = mutableMapOf<String, Long>()
                cards.forEachIndexed { index, card ->
                    val noteId = nowMillis + index + 1L
                    val cardId = nowMillis + 1_000_000L + index + 1L
                    ankiCardIdByLocalId[card.id] = cardId

                    val ankiDeckId = ankiDeckIds[card.deckId] ?: DEFAULT_DECK_ID
                    val fieldValues = listOf(
                        card.front,
                        card.reading,
                        card.romaji,
                        card.meaningRu,
                        card.meaningEn,
                        card.exampleJp,
                        card.exampleTranslationRu,
                        card.exampleTranslationEn,
                        card.notes
                    )
                    val joinedFields = fieldValues.joinToString(FIELD_SEP.toString())
                    val normalizedTags = card.tags
                        .split(Regex("""[\s,;]+"""))
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                        .let { if (it.isEmpty()) "" else " $it " }

                    val noteValues = ContentValues().apply {
                        put("id", noteId)
                        put("guid", stableGuid(card.id))
                        put("mid", ANKI_MODEL_ID)
                        put("mod", (card.updatedAt / 1000L).coerceAtLeast(1L))
                        put("usn", -1)
                        put("tags", normalizedTags)
                        put("flds", joinedFields)
                        put("sfld", card.front)
                        put("csum", fieldChecksum(card.front))
                        put("flags", 0)
                        put("data", "")
                    }
                    sqlite.insertOrThrow("notes", null, noteValues)

                    val (ankiType, ankiQueue, ivl, factor, due, reps, lapses) = mapCardSchedule(
                        card = card,
                        index = index,
                        crtSec = crtSec,
                        includeScheduling = includeScheduling
                    )

                    val cardValues = ContentValues().apply {
                        put("id", cardId)
                        put("nid", noteId)
                        put("did", ankiDeckId)
                        put("ord", 0)
                        put("mod", (card.updatedAt / 1000L).coerceAtLeast(1L))
                        put("usn", -1)
                        put("type", ankiType)
                        put("queue", ankiQueue)
                        put("due", due)
                        put("ivl", ivl)
                        put("factor", factor)
                        put("reps", reps)
                        put("lapses", lapses)
                        put("left", 0)
                        put("odue", 0)
                        put("odid", 0)
                        put("flags", 0)
                        put("data", "")
                    }
                    sqlite.insertOrThrow("cards", null, cardValues)
                }

                // Export review history for .colpkg / scheduling-enabled exports
                var lastLogId = 0L
                reviewLogs.forEach { log ->
                    val ankiCardId = ankiCardIdByLocalId[log.cardId] ?: return@forEach
                    val logId = maxOf(log.reviewedAtMillis, lastLogId + 1L)
                    lastLogId = logId
                    val revType = when (CardState.fromCode(log.previousState)) {
                        CardState.NEW, CardState.LEARNING -> 0
                        CardState.REVIEW -> 1
                        CardState.RELEARNING -> 2
                    }
                    val revValues = ContentValues().apply {
                        put("id", logId)
                        put("cid", ankiCardId)
                        put("usn", -1)
                        put("ease", log.rating.coerceIn(1, 4))
                        put("ivl", log.scheduledDays.roundToInt().coerceAtLeast(1))
                        put("lastIvl", log.elapsedDays.roundToInt().coerceAtLeast(0))
                        put("factor", 2500)
                        put("time", log.reviewDurationMs.coerceIn(0L, 60_000L))
                        put("type", revType)
                    }
                    sqlite.insertOrThrow("revlog", null, revValues)
                }

                sqlite.setTransactionSuccessful()
            } finally {
                sqlite.endTransaction()
            }
        }
    }

    private data class AnkiScheduleTuple(
        val type: Int,
        val queue: Int,
        val ivl: Int,
        val factor: Int,
        val due: Long,
        val reps: Int,
        val lapses: Int
    )

    private fun mapCardSchedule(
        card: CardEntity,
        index: Int,
        crtSec: Long,
        includeScheduling: Boolean
    ): AnkiScheduleTuple {
        if (!includeScheduling) {
            return AnkiScheduleTuple(
                type = 0,
                queue = 0,
                ivl = 0,
                factor = 2500,
                due = (index + 1).toLong(),
                reps = 0,
                lapses = 0
            )
        }
        val state = CardState.fromCode(card.cardState)
        val ankiType = when (state) {
            CardState.NEW -> 0
            CardState.LEARNING -> 1
            CardState.REVIEW -> 2
            CardState.RELEARNING -> 3
        }
        val ankiQueue = when {
            card.isSuspended -> -1
            state == CardState.NEW -> 0
            state == CardState.LEARNING || state == CardState.RELEARNING -> 1
            else -> 2
        }
        val ivl = if (state == CardState.REVIEW) card.intervalDays.roundToInt().coerceAtLeast(1) else 0
        val factor = (card.easeFactor * 1000.0).roundToInt().coerceIn(1300, 5000)
        val due = when (state) {
            CardState.NEW -> (index + 1).toLong()
            CardState.REVIEW -> ((card.dueAtMillis / 1000L - crtSec) / 86_400L).coerceAtLeast(0L)
            CardState.LEARNING, CardState.RELEARNING -> (card.dueAtMillis / 1000L).coerceAtLeast(1L)
        }
        return AnkiScheduleTuple(
            type = ankiType,
            queue = ankiQueue,
            ivl = ivl,
            factor = factor,
            due = due,
            reps = card.reps.coerceAtLeast(0),
            lapses = card.lapses.coerceAtLeast(0)
        )
    }

    private fun createAnkiSchema(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE col (
                id integer primary key,
                crt integer not null,
                mod integer not null,
                scm integer not null,
                ver integer not null,
                dty integer not null,
                usn integer not null,
                ls integer not null,
                conf text not null,
                models text not null,
                decks text not null,
                dconf text not null,
                tags text not null
            );
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE notes (
                id integer primary key,
                guid text not null,
                mid integer not null,
                mod integer not null,
                usn integer not null,
                tags text not null,
                flds text not null,
                sfld integer not null,
                csum integer not null,
                flags integer not null,
                data text not null
            );
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE cards (
                id integer primary key,
                nid integer not null,
                did integer not null,
                ord integer not null,
                mod integer not null,
                usn integer not null,
                type integer not null,
                queue integer not null,
                due integer not null,
                ivl integer not null,
                factor integer not null,
                reps integer not null,
                lapses integer not null,
                left integer not null,
                odue integer not null,
                odid integer not null,
                flags integer not null,
                data text not null
            );
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE revlog (
                id integer primary key,
                cid integer not null,
                usn integer not null,
                ease integer not null,
                ivl integer not null,
                lastIvl integer not null,
                factor integer not null,
                time integer not null,
                type integer not null
            );
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE graves (
                usn integer not null,
                oid integer not null,
                type integer not null
            );
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX ix_notes_usn ON notes (usn);")
        db.execSQL("CREATE INDEX ix_notes_csum ON notes (csum);")
        db.execSQL("CREATE INDEX ix_cards_usn ON cards (usn);")
        db.execSQL("CREATE INDEX ix_cards_nid ON cards (nid);")
        db.execSQL("CREATE INDEX ix_cards_sched ON cards (did, queue, due);")
        db.execSQL("CREATE INDEX ix_revlog_usn ON revlog (usn);")
        db.execSQL("CREATE INDEX ix_revlog_cid ON revlog (cid);")
    }

    private fun buildCollectionConf(): JSONObject = JSONObject().apply {
        put("nextPos", 1)
        put("estTimes", true)
        put("activeDecks", JSONArray().put(DEFAULT_DECK_ID))
        put("sortType", "noteFld")
        put("timeLim", 0)
        put("sortBackwards", false)
        put("addToCur", true)
        put("curDeck", DEFAULT_DECK_ID)
        put("newBury", true)
        put("newSpread", 0)
        put("dueCounts", true)
        put("curModel", ANKI_MODEL_ID.toString())
        put("collapseTime", 1200)
    }

    private fun buildDecksJson(
        decks: List<DeckEntity>,
        ankiDeckIds: Map<String, Long>,
        nowSec: Long
    ): JSONObject {
        val root = JSONObject()
        root.put(DEFAULT_DECK_ID.toString(), deckJson(DEFAULT_DECK_ID, "Default", "", nowSec))
        decks.forEach { deck ->
            val id = ankiDeckIds[deck.id] ?: return@forEach
            val ankiName = deck.name.replace(" / ", "::").ifBlank { "Deck" }
            root.put(id.toString(), deckJson(id, ankiName, deck.description, nowSec))
        }
        return root
    }

    private fun deckJson(id: Long, name: String, desc: String, nowSec: Long): JSONObject =
        JSONObject().apply {
            put("id", id)
            put("mod", nowSec)
            put("name", name)
            put("usn", -1)
            put("lrnToday", JSONArray().put(0).put(0))
            put("revToday", JSONArray().put(0).put(0))
            put("newToday", JSONArray().put(0).put(0))
            put("timeToday", JSONArray().put(0).put(0))
            put("collapsed", false)
            put("browserCollapsed", false)
            put("desc", desc)
            put("dyn", 0)
            put("conf", 1)
            put("extendNew", 0)
            put("extendRev", 0)
        }

    private fun buildDeckConfJson(): JSONObject {
        val conf = JSONObject().apply {
            put("id", 1)
            put("mod", 0)
            put("name", "Default")
            put("usn", 0)
            put("maxTaken", 60)
            put("autoplay", true)
            put("timer", 0)
            put("replayq", true)
            put(
                "new",
                JSONObject().apply {
                    put("bury", false)
                    put("delays", JSONArray().put(1).put(10))
                    put("initialFactor", 2500)
                    put("ints", JSONArray().put(1).put(4).put(0))
                    put("order", 1)
                    put("perDay", 20)
                }
            )
            put(
                "rev",
                JSONObject().apply {
                    put("bury", false)
                    put("ease4", 1.3)
                    put("ivlFct", 1.0)
                    put("maxIvl", 36500)
                    put("perDay", 200)
                    put("hardFactor", 1.2)
                }
            )
            put(
                "lapse",
                JSONObject().apply {
                    put("delays", JSONArray().put(10))
                    put("leechAction", 1)
                    put("leechFails", 8)
                    put("minInt", 1)
                    put("mult", 0.0)
                }
            )
        }
        return JSONObject().put("1", conf)
    }

    private fun buildModelsJson(nowSec: Long): JSONObject {
        val fieldNames = listOf(
            "Expression",
            "Reading",
            "Romaji",
            "MeaningRu",
            "MeaningEn",
            "ExampleJp",
            "ExampleRu",
            "ExampleEn",
            "Notes"
        )
        val flds = JSONArray()
        fieldNames.forEachIndexed { ord, name ->
            flds.put(
                JSONObject().apply {
                    put("name", name)
                    put("ord", ord)
                    put("sticky", false)
                    put("rtl", false)
                    put("font", "Arial")
                    put("size", 20)
                    put("media", JSONArray())
                }
            )
        }

        val tmpls = JSONArray().put(
            JSONObject().apply {
                put("name", "Japanese Card")
                put("ord", 0)
                put("qfmt", "<div class=\"jp\">{{Expression}}</div>")
                put(
                    "afmt",
                    "{{FrontSide}}<hr id=answer>" +
                        "{{#Reading}}<div class=\"reading\">{{Reading}}</div>{{/Reading}}" +
                        "{{#Romaji}}<div class=\"romaji\">{{Romaji}}</div>{{/Romaji}}" +
                        "<div class=\"meaning\">{{#MeaningRu}}{{MeaningRu}}{{/MeaningRu}}{{^MeaningRu}}{{MeaningEn}}{{/MeaningRu}}</div>" +
                        "{{#ExampleJp}}<div class=\"example\">{{ExampleJp}}<br><small>{{ExampleRu}}</small></div>{{/ExampleJp}}" +
                        "{{#Notes}}<div class=\"notes\">{{Notes}}</div>{{/Notes}}"
                )
                put("bqfmt", "")
                put("bafmt", "")
                put("did", JSONObject.NULL)
                put("bfont", "")
                put("bsize", 0)
            }
        )

        val model = JSONObject().apply {
            put("id", ANKI_MODEL_ID)
            put("name", "Cards JP")
            put("type", 0)
            put("mod", nowSec)
            put("usn", -1)
            put("sortf", 0)
            put("did", DEFAULT_DECK_ID)
            put("tmpls", tmpls)
            put("flds", flds)
            put(
                "css",
                ".card { font-family: sans-serif; font-size: 20px; text-align: center; }" +
                    ".jp { font-size: 40px; margin-bottom: 12px; }" +
                    ".reading { font-size: 18px; color: #555; }" +
                    ".romaji { font-size: 14px; color: #888; margin-bottom: 10px; }" +
                    ".meaning { font-size: 22px; font-weight: bold; margin: 12px 0; }" +
                    ".example { font-size: 16px; margin-top: 12px; }" +
                    ".notes { font-size: 14px; color: #666; margin-top: 8px; }"
            )
            put("latexPre", "")
            put("latexPost", "")
            put("latexsvg", false)
            put("req", JSONArray().put(JSONArray().put(0).put("any").put(JSONArray().put(0))))
            put("tags", JSONArray())
            put("vers", JSONArray())
        }
        return JSONObject().put(ANKI_MODEL_ID.toString(), model)
    }

    private fun stableGuid(id: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(id.toByteArray(Charsets.UTF_8))
        return digest.take(5).joinToString("") { "%02x".format(it) }
    }

    private fun fieldChecksum(value: String): Long {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(Charsets.UTF_8))
        var result = 0L
        for (i in 0 until 4) {
            result = (result shl 8) or (digest[i].toLong() and 0xFFL)
        }
        return abs(result)
    }
}
