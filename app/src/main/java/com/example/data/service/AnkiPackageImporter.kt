package com.example.data.service

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.CardEntity
import com.example.data.model.CardState
import com.example.data.model.DeckAccent
import com.example.data.model.DeckEntity
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

data class ImportedPackage(
    val decks: List<DeckEntity>,
    val cards: List<CardEntity>
)

enum class ImportErrorReason {
    EMPTY_FILE,
    ZSTD_ONLY_APKG,
    CORRUPT_PACKAGE,
    NO_TARGET_DECK,
    READ_FAILED
}

class ImportException(
    val reason: ImportErrorReason,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * Unified zero-permission SAF importer supporting:
 * - Anki packages: .apkg and .colpkg (ZIP + SQLite collection.anki21 / collection.anki2)
 * - Plain text & spreadsheets: .txt, .tsv, and RFC-4180 .csv (with Anki #separator / #deck column headers)
 */
object AnkiPackageImporter {
    private const val MAX_DB_BYTES = 150L * 1024L * 1024L // 150 MB zip-bomb safety cap
    private const val FIELD_SEP = '\u001F'
    private val ACCENT_CYCLE = listOf(
        DeckAccent.INDIGO,
        DeckAccent.VERMILION,
        DeckAccent.MOSS,
        DeckAccent.OCHRE
    )
    private val GLYPH_CYCLE = listOf("札", "語", "文", "漢", "詞", "音")

    fun importFromUri(
        context: Context,
        uri: Uri,
        existingDecks: List<DeckEntity>,
        targetDeckId: String?,
        createDeckFromFilename: Boolean
    ): Result<ImportedPackage> {
        return try {
            val displayName = resolveDisplayName(context, uri)
            val ext = displayName.substringAfterLast('.', "").lowercase()

            val isZip = when (ext) {
                "apkg", "colpkg", "zip" -> true
                "txt", "csv", "tsv" -> false
                else -> sniffIsZip(context, uri)
            }

            val result = if (isZip) {
                importAnkiArchive(context, uri, existingDecks)
            } else {
                val defaultDelimiter = when (ext) {
                    "csv" -> ','
                    "tsv" -> '\t'
                    else -> null // auto-detect for .txt
                }
                val baseDeckName = displayName
                    .substringBeforeLast('.')
                    .trim()
                    .ifBlank { "Imported Deck" }
                importDelimitedText(
                    context = context,
                    uri = uri,
                    defaultDelimiter = defaultDelimiter,
                    existingDecks = existingDecks,
                    targetDeckId = targetDeckId,
                    createDeckFromFilename = createDeckFromFilename,
                    fallbackDeckName = baseDeckName
                )
            }

            if (result.decks.isEmpty() && result.cards.isEmpty()) {
                Result.failure(ImportException(ImportErrorReason.EMPTY_FILE, "No decks or cards found in file"))
            } else {
                Result.success(result)
            }
        } catch (e: ImportException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(ImportException(ImportErrorReason.READ_FAILED, e.localizedMessage ?: "Import failed", e))
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0)
                if (!name.isNullOrBlank()) return name
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "import.txt"
    }

    private fun sniffIsZip(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                read == 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    // ------------------------------------------------------------------------
    // .apkg / .colpkg ZIP + SQLite Parser
    // ------------------------------------------------------------------------

    private fun importAnkiArchive(
        context: Context,
        uri: Uri,
        existingDecks: List<DeckEntity>
    ): ImportedPackage {
        val tempDir = File(context.cacheDir, "anki_import_${UUID.randomUUID()}")
        if (!tempDir.mkdirs()) {
            throw ImportException(ImportErrorReason.CORRUPT_PACKAGE, "Unable to create temporary directory")
        }

        try {
            var anki21File: File? = null
            var anki2File: File? = null
            var foundAnki21b = false

            val input = context.contentResolver.openInputStream(uri)
                ?: throw ImportException(ImportErrorReason.READ_FAILED, "Unable to open input stream")

            input.use { raw ->
                ZipInputStream(BufferedInputStream(raw)).use { zis ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (entry.isDirectory) {
                            zis.closeEntry()
                            continue
                        }
                        val name = entry.name.substringAfterLast('/')
                        when (name) {
                            "collection.anki21" -> {
                                anki21File = safeExtractEntry(zis, tempDir, "collection.anki21", buffer)
                            }
                            "collection.anki2" -> {
                                anki2File = safeExtractEntry(zis, tempDir, "collection.anki2", buffer)
                            }
                            "collection.anki21b" -> {
                                foundAnki21b = true
                            }
                        }
                        zis.closeEntry()
                    }
                }
            }

            // Try collection.anki21 first, then collection.anki2
            val candidateFiles = listOfNotNull(anki21File, anki2File)
            if (candidateFiles.isEmpty()) {
                if (foundAnki21b) {
                    throw ImportException(
                        ImportErrorReason.ZSTD_ONLY_APKG,
                        "Package uses compressed collection.anki21b format"
                    )
                }
                throw ImportException(
                    ImportErrorReason.CORRUPT_PACKAGE,
                    "No Anki collection database found in archive"
                )
            }

            var parsed: ImportedPackage? = null
            for (dbFile in candidateFiles) {
                val result = parseAnkiSqlite(dbFile, existingDecks)
                val isStubOnly = foundAnki21b && result.cards.size <= 1 && result.cards.any {
                    it.front.contains("Please update to the latest Anki", ignoreCase = true)
                }
                if (!isStubOnly && result.cards.isNotEmpty()) {
                    parsed = result
                    break
                }
                if (parsed == null && !isStubOnly) {
                    parsed = result
                }
            }

            if (parsed == null || (foundAnki21b && parsed.cards.isEmpty())) {
                throw ImportException(
                    ImportErrorReason.ZSTD_ONLY_APKG,
                    "Package uses compressed collection.anki21b format"
                )
            }
            return parsed
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun safeExtractEntry(
        zis: ZipInputStream,
        tempDir: File,
        safeFileName: String,
        buffer: ByteArray
    ): File {
        val outFile = File(tempDir, safeFileName)
        val canonicalDir = tempDir.canonicalPath
        val canonicalOut = outFile.canonicalPath
        if (!canonicalOut.startsWith(canonicalDir + File.separator)) {
            throw ImportException(ImportErrorReason.CORRUPT_PACKAGE, "Invalid archive entry path")
        }
        var totalBytes = 0L
        FileOutputStream(outFile).use { fos ->
            while (true) {
                val count = zis.read(buffer)
                if (count == -1) break
                totalBytes += count
                if (totalBytes > MAX_DB_BYTES) {
                    throw ImportException(ImportErrorReason.CORRUPT_PACKAGE, "Archive database exceeds maximum allowed size")
                }
                fos.write(buffer, 0, count)
            }
        }
        return outFile
    }

    private data class AnkiDeckMeta(val id: Long, val name: String, val desc: String)
    private data class AnkiNoteData(val modelId: Long, val fields: List<String>, val tags: String)

    private fun parseAnkiSqlite(dbFile: File, existingDecks: List<DeckEntity>): ImportedPackage {
        val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        db.use { sqlite ->
            val now = System.currentTimeMillis()
            val deckMetaMap = readAnkiDecks(sqlite)
            val modelFieldsMap = readAnkiModelFields(sqlite)

            // Read notes
            val notesMap = mutableMapOf<Long, AnkiNoteData>()
            sqlite.rawQuery("SELECT id, mid, tags, flds FROM notes", null).use { c ->
                while (c.moveToNext()) {
                    val noteId = c.getLong(0)
                    val modelId = c.getLong(1)
                    val rawTags = c.getString(2).orEmpty().trim()
                    val rawFlds = c.getString(3).orEmpty()
                    val fields = rawFlds.split(FIELD_SEP).map { stripHtml(it) }
                    if (fields.any { it.isNotBlank() }) {
                        notesMap[noteId] = AnkiNoteData(modelId, fields, rawTags)
                    }
                }
            }

            val existingByName = existingDecks.associateBy { it.name.lowercase() }
            val importedDecksByAnkiId = mutableMapOf<Long, DeckEntity>()
            val newDecks = mutableListOf<DeckEntity>()
            val importedCards = mutableListOf<CardEntity>()

            fun ensureDeckFor(ankiDeckId: Long): DeckEntity {
                importedDecksByAnkiId[ankiDeckId]?.let { return it }
                val meta = deckMetaMap[ankiDeckId]
                val rawName = meta?.name?.replace("::", " / ")?.trim().orEmpty().ifBlank { "Anki Deck" }
                val existing = existingByName[rawName.lowercase()]
                val deck = existing ?: DeckEntity(
                    id = UUID.randomUUID().toString(),
                    name = rawName.take(120),
                    nameEn = rawName.take(120),
                    nameJa = rawName.take(120),
                    description = stripHtml(meta?.desc.orEmpty()).take(400),
                    descriptionEn = stripHtml(meta?.desc.orEmpty()).take(400),
                    descriptionJa = stripHtml(meta?.desc.orEmpty()).take(400),
                    kanjiBadge = pickGlyphForName(rawName, newDecks.size),
                    accentTag = ACCENT_CYCLE[newDecks.size % ACCENT_CYCLE.size].code,
                    createdAt = now + newDecks.size,
                    updatedAt = now + newDecks.size
                ).also { newDecks.add(it) }
                importedDecksByAnkiId[ankiDeckId] = deck
                return deck
            }

            val hasCardsTable = tableExists(sqlite, "cards")
            if (hasCardsTable) {
                sqlite.rawQuery(
                    "SELECT nid, did, type, queue, ivl, factor, reps, lapses FROM cards",
                    null
                ).use { c ->
                    var idx = 0
                    val seenNoteDeck = mutableSetOf<Pair<Long, Long>>()
                    while (c.moveToNext()) {
                        val noteId = c.getLong(0)
                        val ankiDeckId = c.getLong(1)
                        val note = notesMap[noteId] ?: continue
                        // Avoid duplicating identical cards for the same note inside the same deck
                        if (!seenNoteDeck.add(noteId to ankiDeckId)) continue

                        val deck = ensureDeckFor(ankiDeckId)
                        val cardType = c.getInt(2)
                        val queue = c.getInt(3)
                        val ivl = c.getInt(4)
                        val factor = c.getInt(5)
                        val reps = c.getInt(6)
                        val lapses = c.getInt(7)

                        val mappedState = when (cardType) {
                            1 -> CardState.LEARNING
                            2 -> CardState.REVIEW
                            3 -> CardState.RELEARNING
                            else -> CardState.NEW
                        }
                        val intervalDays = if (mappedState == CardState.REVIEW && ivl > 0) ivl.toDouble() else 0.0
                        val ease = if (factor in 1300..5000) factor / 1000.0 else 2.5
                        val stability = if (intervalDays > 0.0) intervalDays else 0.0
                        val fieldNames = modelFieldsMap[note.modelId].orEmpty()

                        val card = buildCardFromNote(
                            deckId = deck.id,
                            fieldNames = fieldNames,
                            fields = note.fields,
                            tags = note.tags,
                            state = mappedState,
                            intervalDays = intervalDays,
                            easeFactor = ease,
                            reps = reps.coerceAtLeast(0),
                            lapses = lapses.coerceAtLeast(0),
                            stability = stability,
                            isSuspended = queue == -1,
                            now = now + idx
                        )
                        if (card != null) {
                            importedCards.add(card)
                            idx++
                        }
                    }
                }
            }

            // Include any decks that weren't created by cards loop (for .colpkg empty decks)
            for ((ankiDeckId, meta) in deckMetaMap) {
                if (meta.name.equals("Default", ignoreCase = true)) continue
                if (!importedDecksByAnkiId.containsKey(ankiDeckId)) {
                    ensureDeckFor(ankiDeckId)
                }
            }

            return ImportedPackage(decks = newDecks, cards = importedCards)
        }
    }

    private fun readAnkiDecks(db: SQLiteDatabase): Map<Long, AnkiDeckMeta> {
        val result = mutableMapOf<Long, AnkiDeckMeta>()
        // Classic schema: col.decks JSON
        try {
            db.rawQuery("SELECT decks FROM col LIMIT 1", null).use { c ->
                if (c.moveToFirst()) {
                    val jsonStr = c.getString(0).orEmpty()
                    if (jsonStr.startsWith("{")) {
                        val root = JSONObject(jsonStr)
                        val keys = root.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val obj = root.optJSONObject(key) ?: continue
                            val id = key.toLongOrNull() ?: obj.optLong("id", 0L)
                            val name = obj.optString("name", "").trim()
                            val desc = obj.optString("desc", "").trim()
                            if (id > 0L && name.isNotEmpty()) {
                                result[id] = AnkiDeckMeta(id, name, desc)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        // Newer Anki 2.1.28+ normalized decks table
        if (result.isEmpty() && tableExists(db, "decks")) {
            try {
                db.rawQuery("SELECT id, name FROM decks", null).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        val name = c.getString(1).orEmpty().trim()
                        if (id > 0L && name.isNotEmpty()) {
                            result[id] = AnkiDeckMeta(id, name, "")
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        return result
    }

    private fun readAnkiModelFields(db: SQLiteDatabase): Map<Long, List<String>> {
        val result = mutableMapOf<Long, List<String>>()
        try {
            db.rawQuery("SELECT models FROM col LIMIT 1", null).use { c ->
                if (c.moveToFirst()) {
                    val jsonStr = c.getString(0).orEmpty()
                    if (jsonStr.startsWith("{")) {
                        val root = JSONObject(jsonStr)
                        val keys = root.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val modelObj = root.optJSONObject(key) ?: continue
                            val mid = key.toLongOrNull() ?: modelObj.optLong("id", 0L)
                            val fldsArray = modelObj.optJSONArray("flds") ?: continue
                            val names = (0 until fldsArray.length()).mapNotNull { i ->
                                fldsArray.optJSONObject(i)?.optString("name")?.trim()
                            }
                            if (mid > 0L && names.isNotEmpty()) {
                                result[mid] = names
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (result.isEmpty() && tableExists(db, "fields")) {
            try {
                db.rawQuery("SELECT ntid, name FROM fields ORDER BY ntid, ord", null).use { c ->
                    val grouped = mutableMapOf<Long, MutableList<String>>()
                    while (c.moveToNext()) {
                        val ntid = c.getLong(0)
                        val name = c.getString(1).orEmpty().trim()
                        grouped.getOrPut(ntid) { mutableListOf() }.add(name)
                    }
                    result.putAll(grouped)
                }
            } catch (_: Exception) {
            }
        }
        return result
    }

    private fun tableExists(db: SQLiteDatabase, name: String): Boolean {
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(name)
        ).use { c ->
            return c.moveToFirst()
        }
    }

    private fun buildCardFromNote(
        deckId: String,
        fieldNames: List<String>,
        fields: List<String>,
        tags: String,
        state: CardState,
        intervalDays: Double,
        easeFactor: Double,
        reps: Int,
        lapses: Int,
        stability: Double,
        isSuspended: Boolean,
        now: Long
    ): CardEntity? {
        val lowerNames = fieldNames.map { it.lowercase() }

        fun findByKeywords(vararg keywords: String): String {
            for (kw in keywords) {
                val idx = lowerNames.indexOfFirst { it.contains(kw) }
                if (idx in fields.indices && fields[idx].isNotBlank()) return fields[idx]
            }
            return ""
        }

        val namedFront = findByKeywords("expression", "vocab", "kanji", "word", "front", "japanese", "term", "question", "слово", "кандзи", "単語")
        val namedReading = findByKeywords("reading", "furigana", "kana", "hiragana", "katakana", "yomi", "чтение", "読み", "ふりがな")
        val namedRomaji = findByKeywords("romaji", "roman", "ромадзи", "ローマ字")
        val namedMeaningRu = findByKeywords("meaningru", "russian", "ru", "перевод", "значение", "рус")
        val namedMeaningEn = findByKeywords("meaningen", "meaning", "english", "translation", "gloss", "definition", "back", "answer", "en", "意味")
        val namedExample = findByKeywords("sentence", "examplejp", "example", "context", "пример", "例文")
        val namedExampleTrans = findByKeywords("sentence_meaning", "sentence_trans", "example_trans", "exampleru", "exampleen")
        val namedNotes = findByKeywords("note", "extra", "comment", "hint", "grammar", "заметк", "メモ")

        val front = namedFront.ifBlank { fields.firstOrNull { it.isNotBlank() }.orEmpty() }
        if (front.isBlank()) return null

        val nonEmptyAfterFront = fields.drop(1).filter { it.isNotBlank() }
        val fallbackBack = nonEmptyAfterFront.firstOrNull().orEmpty()
        val meaningRu = namedMeaningRu.ifBlank { namedMeaningEn.ifBlank { fallbackBack } }
        val meaningEn = namedMeaningEn.ifBlank { namedMeaningRu.ifBlank { fallbackBack } }

        val reading = namedReading.ifBlank {
            if (nonEmptyAfterFront.size >= 2 && namedMeaningEn.isBlank() && namedMeaningRu.isBlank()) {
                val second = nonEmptyAfterFront[0]
                if (second.any { it in '\u3040'..'\u30FF' }) second else ""
            } else ""
        }

        return CardEntity(
            id = UUID.randomUUID().toString(),
            deckId = deckId,
            front = front.take(300),
            reading = reading.take(300),
            romaji = namedRomaji.take(300),
            meaningRu = meaningRu.take(500),
            meaningEn = meaningEn.take(500),
            exampleJp = namedExample.take(600),
            exampleTranslationRu = namedExampleTrans.take(600),
            exampleTranslationEn = namedExampleTrans.take(600),
            notes = namedNotes.take(1000),
            tags = tags.take(300),
            cardState = state.code,
            dueAtMillis = if (state == CardState.REVIEW && intervalDays > 0.0) {
                now + (intervalDays * 86_400_000.0).toLong()
            } else {
                now
            },
            intervalDays = intervalDays,
            reps = reps,
            lapses = lapses,
            easeFactor = easeFactor,
            stability = stability,
            difficulty = if (state == CardState.REVIEW) 5.0 else 0.0,
            isSuspended = isSuspended,
            createdAt = now,
            updatedAt = now
        )
    }

    // ------------------------------------------------------------------------
    // .txt / .csv / .tsv Parser (Anki headers + RFC-4180 quotes)
    // ------------------------------------------------------------------------

    private fun importDelimitedText(
        context: Context,
        uri: Uri,
        defaultDelimiter: Char?,
        existingDecks: List<DeckEntity>,
        targetDeckId: String?,
        createDeckFromFilename: Boolean,
        fallbackDeckName: String
    ): ImportedPackage {
        val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw ImportException(ImportErrorReason.READ_FAILED, "Unable to read text file")

        val text = rawText.removePrefix("\uFEFF")
        if (text.isBlank()) {
            throw ImportException(ImportErrorReason.EMPTY_FILE, "File is empty")
        }

        var separator: Char? = defaultDelimiter
        var deckColumnIndex: Int? = null
        var tagsColumnIndex: Int? = null
        var explicitColumns: List<String> = emptyList()

        val dataLines = mutableListOf<String>()
        for (line in text.lineSequence()) {
            val cleaned = line.trimEnd('\r')
            if (cleaned.startsWith("#")) {
                val lower = cleaned.lowercase()
                when {
                    lower.startsWith("#separator:") -> {
                        val valStr = cleaned.substringAfter(":").trim().lowercase()
                        separator = when (valStr) {
                            "tab", "\\t" -> '\t'
                            "comma", "," -> ','
                            "semicolon", ";" -> ';'
                            "pipe", "|" -> '|'
                            "space" -> ' '
                            else -> valStr.firstOrNull() ?: separator
                        }
                    }
                    lower.startsWith("#deck column:") -> {
                        deckColumnIndex = cleaned.substringAfter(":").trim().toIntOrNull()?.minus(1)
                    }
                    lower.startsWith("#tags column:") -> {
                        tagsColumnIndex = cleaned.substringAfter(":").trim().toIntOrNull()?.minus(1)
                    }
                    lower.startsWith("#columns:") -> {
                        explicitColumns = cleaned.substringAfter(":").split("\t", ",", ";")
                            .map { it.trim().lowercase() }
                    }
                }
                continue
            }
            if (cleaned.isNotBlank()) {
                dataLines.add(cleaned)
            }
        }

        if (dataLines.isEmpty()) {
            throw ImportException(ImportErrorReason.EMPTY_FILE, "No data rows found")
        }

        val delimiter = separator ?: detectDelimiter(dataLines.first())
        val rows = parseCsvRows(dataLines.joinToString("\n"), delimiter)
        if (rows.isEmpty()) {
            throw ImportException(ImportErrorReason.EMPTY_FILE, "No rows parsed")
        }

        val firstRowLower = rows.first().map { it.trim().lowercase() }
        val looksLikeHeader = firstRowLower.any {
            it in setOf("front", "word", "kanji", "expression", "question", "слово", "reading", "meaning", "meaningru", "meaningen", "back", "translation")
        }
        val columns = when {
            explicitColumns.isNotEmpty() -> explicitColumns
            looksLikeHeader -> firstRowLower
            else -> emptyList()
        }
        val bodyRows = if (looksLikeHeader) rows.drop(1) else rows
        if (bodyRows.isEmpty()) {
            throw ImportException(ImportErrorReason.EMPTY_FILE, "Header present but no card rows")
        }

        val now = System.currentTimeMillis()
        val existingById = existingDecks.associateBy { it.id }
        val existingByName = existingDecks.associateBy { it.name.lowercase() }
        val newDecks = mutableListOf<DeckEntity>()
        val createdByName = mutableMapOf<String, DeckEntity>()

        fun getOrCreateDeck(name: String): DeckEntity {
            val cleanName = name.replace("::", " / ").trim().ifBlank { fallbackDeckName }.take(120)
            val key = cleanName.lowercase()
            existingByName[key]?.let { return it }
            createdByName[key]?.let { return it }
            val created = DeckEntity(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                nameEn = cleanName,
                nameJa = cleanName,
                kanjiBadge = pickGlyphForName(cleanName, newDecks.size),
                accentTag = ACCENT_CYCLE[newDecks.size % ACCENT_CYCLE.size].code,
                createdAt = now + newDecks.size,
                updatedAt = now + newDecks.size
            )
            createdByName[key] = created
            newDecks.add(created)
            return created
        }

        val defaultTargetDeck: DeckEntity = when {
            !createDeckFromFilename && targetDeckId != null && existingById.containsKey(targetDeckId) ->
                existingById.getValue(targetDeckId)
            deckColumnIndex != null -> getOrCreateDeck(fallbackDeckName)
            else -> getOrCreateDeck(fallbackDeckName)
        }

        val cards = mutableListOf<CardEntity>()
        bodyRows.forEachIndexed { idx, rawCols ->
            val cols = rawCols.map { stripHtml(it) }
            val deckColName = deckColumnIndex?.let { cols.getOrNull(it)?.trim() }.orEmpty()
            val deck = if (deckColName.isNotEmpty()) getOrCreateDeck(deckColName) else defaultTargetDeck
            val explicitTags = tagsColumnIndex?.let { cols.getOrNull(it)?.trim() }.orEmpty()

            val card = if (columns.isNotEmpty()) {
                fun colBy(vararg names: String): String {
                    for (n in names) {
                        val i = columns.indexOfFirst { it == n || it.contains(n) }
                        if (i in cols.indices && cols[i].isNotBlank()) return cols[i]
                    }
                    return ""
                }
                val front = colBy("front", "word", "kanji", "expression", "question", "term", "слово").ifBlank {
                    cols.firstOrNull { it.isNotBlank() }.orEmpty()
                }
                if (front.isBlank()) return@forEachIndexed
                val mRu = colBy("meaningru", "russian", "перевод", "meaning", "back", "translation")
                val mEn = colBy("meaningen", "english", "meaning", "back", "translation")
                CardEntity(
                    id = UUID.randomUUID().toString(),
                    deckId = deck.id,
                    front = front.take(300),
                    reading = colBy("reading", "furigana", "kana", "чтение").take(300),
                    romaji = colBy("romaji", "ромадзи").take(300),
                    meaningRu = mRu.ifBlank { mEn }.take(500),
                    meaningEn = mEn.ifBlank { mRu }.take(500),
                    exampleJp = colBy("examplejp", "example", "sentence", "пример").take(600),
                    exampleTranslationRu = colBy("exampleru", "exampletranslationru").take(600),
                    exampleTranslationEn = colBy("exampleen", "exampletranslationen").take(600),
                    notes = colBy("notes", "note", "extra", "заметка").take(1000),
                    tags = explicitTags.ifBlank { colBy("tags", "tag") }.take(300),
                    dueAtMillis = now,
                    createdAt = now + idx,
                    updatedAt = now + idx
                )
            } else {
                // Skip deck/tags columns when reading positional fields
                val filtered = cols.filterIndexed { i, _ -> i != deckColumnIndex && i != tagsColumnIndex }
                val front = filtered.getOrNull(0).orEmpty()
                if (front.isBlank()) return@forEachIndexed
                val isShort = filtered.size <= 3
                CardEntity(
                    id = UUID.randomUUID().toString(),
                    deckId = deck.id,
                    front = front.take(300),
                    reading = if (isShort) "" else filtered.getOrNull(1).orEmpty().take(300),
                    romaji = if (isShort) "" else filtered.getOrNull(2).orEmpty().take(300),
                    meaningRu = (if (isShort) filtered.getOrNull(1) else filtered.getOrNull(3)).orEmpty().take(500),
                    meaningEn = (if (isShort) filtered.getOrNull(1) else filtered.getOrNull(4)).orEmpty().take(500),
                    exampleJp = if (isShort) "" else filtered.getOrNull(5).orEmpty().take(600),
                    exampleTranslationRu = if (isShort) "" else filtered.getOrNull(6).orEmpty().take(600),
                    exampleTranslationEn = if (isShort) "" else filtered.getOrNull(7).orEmpty().take(600),
                    notes = (if (isShort) filtered.getOrNull(2) else filtered.getOrNull(8)).orEmpty().take(1000),
                    tags = explicitTags.ifBlank { if (isShort) "imported" else filtered.getOrNull(9).orEmpty() }.take(300),
                    dueAtMillis = now,
                    createdAt = now + idx,
                    updatedAt = now + idx
                )
            }
            cards.add(card)
        }

        // Only keep newly created decks that actually received cards (or if deck column explicitly defined them)
        val usedDeckIds = cards.map { it.deckId }.toSet()
        val finalNewDecks = newDecks.filter { it.id in usedDeckIds }
        return ImportedPackage(decks = finalNewDecks, cards = cards)
    }

    private fun detectDelimiter(sampleLine: String): Char {
        val tabs = sampleLine.count { it == '\t' }
        val semis = sampleLine.count { it == ';' }
        val pipes = sampleLine.count { it == '|' }
        val commas = sampleLine.count { it == ',' }
        return when {
            tabs > 0 && tabs >= semis && tabs >= commas -> '\t'
            semis > commas && semis >= pipes -> ';'
            pipes > commas && pipes > semis -> '|'
            else -> ','
        }
    }

    /**
     * RFC-4180 compliant row parser handling quoted fields, escaped quotes (""),
     * and embedded newlines inside quotes.
     */
    internal fun parseCsvRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    delimiter -> {
                        currentRow.add(field.toString().trim())
                        field.setLength(0)
                    }
                    '\n' -> {
                        currentRow.add(field.toString().trim())
                        field.setLength(0)
                        if (currentRow.any { it.isNotEmpty() }) {
                            rows.add(currentRow.toList())
                        }
                        currentRow.clear()
                    }
                    '\r' -> { /* ignore */ }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }

    private fun pickGlyphForName(name: String, index: Int): String {
        val firstJp = name.firstOrNull { it in '\u3040'..'\u9FFF' }
        if (firstJp != null) return firstJp.toString()
        val firstLetter = name.firstOrNull { it.isLetterOrDigit() }
        return if (firstLetter != null && name.length <= 2) {
            firstLetter.uppercase()
        } else {
            GLYPH_CYCLE[index % GLYPH_CYCLE.size]
        }
    }

    private val styleScriptRegex = Regex("""<(style|script)[^>]*>.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val soundTagRegex = Regex("""\[sound:[^\]]*]""", RegexOption.IGNORE_CASE)
    private val breakTagRegex = Regex("""<(br|div|/p|/li)\s*/?>""", RegexOption.IGNORE_CASE)
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val numericEntityRegex = Regex("""&#(x?[0-9a-fA-F]+);""")
    private val multiSpaceRegex = Regex("""[ \t]+""")

    private fun stripHtml(raw: String): String {
        if (raw.isEmpty()) return ""
        var s = raw
        s = styleScriptRegex.replace(s, "")
        s = soundTagRegex.replace(s, "")
        s = breakTagRegex.replace(s, "\n")
        s = htmlTagRegex.replace(s, "")
        s = s.replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
        s = numericEntityRegex.replace(s) { m ->
            val token = m.groupValues[1]
            val code = if (token.startsWith("x", ignoreCase = true)) {
                token.drop(1).toIntOrNull(16)
            } else {
                token.toIntOrNull(10)
            }
            if (code != null && code in 1..0xFFFF) code.toChar().toString() else ""
        }
        return s.lines()
            .map { multiSpaceRegex.replace(it, " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
    }
}
