package com.example.data.service

import android.content.Context
import android.net.Uri
import com.example.data.model.CardEntity
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID

/**
 * Anki-compatible TSV (Tab-Separated Values) importer and exporter via Storage Access Framework.
 * Format columns: front \t reading \t romaji \t meaningRu \t meaningEn \t exampleJp \t exampleRu \t notes \t tags
 */
object TsvImportExport {
    private const val HEADER = "front\treading\tromaji\tmeaningRu\tmeaningEn\texampleJp\texampleRu\texampleEn\tnotes\ttags"

    fun exportCards(context: Context, uri: Uri, cards: List<CardEntity>): Result<Int> {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.write(HEADER)
                    writer.write("\n")
                    cards.forEach { c ->
                        val row = listOf(
                            c.front, c.reading, c.romaji, c.meaningRu, c.meaningEn,
                            c.exampleJp, c.exampleTranslationRu, c.exampleTranslationEn,
                            c.notes, c.tags
                        ).joinToString("\t") { sanitizeField(it) }
                        writer.write(row)
                        writer.write("\n")
                    }
                }
            } ?: return Result.failure(IllegalStateException("Unable to open output stream"))
            Result.success(cards.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importCards(context: Context, uri: Uri, targetDeckId: String): Result<List<CardEntity>> {
        return try {
            val now = System.currentTimeMillis()
            val imported = mutableListOf<CardEntity>()
            context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { lines ->
                    lines.forEachIndexed { index, rawLine ->
                        val line = rawLine.trimEnd('\r')
                        if (line.isBlank() || line.startsWith("#")) return@forEachIndexed
                        val parts = if (line.contains("\t")) line.split("\t") else line.split(",")
                        if (index == 0 && parts.firstOrNull()?.equals("front", ignoreCase = true) == true) {
                            return@forEachIndexed
                        }
                        val front = parts.getOrNull(0)?.trim().orEmpty()
                        if (front.isEmpty()) return@forEachIndexed
                        // Support simple 2-column Anki TSV (front \t meaning) as well as full 10-column format
                        val isShort = parts.size <= 3
                        imported.add(
                            CardEntity(
                                id = UUID.randomUUID().toString(),
                                deckId = targetDeckId,
                                front = front,
                                reading = if (isShort) "" else parts.getOrNull(1)?.trim().orEmpty(),
                                romaji = if (isShort) "" else parts.getOrNull(2)?.trim().orEmpty(),
                                meaningRu = if (isShort) parts.getOrNull(1)?.trim().orEmpty() else parts.getOrNull(3)?.trim().orEmpty(),
                                meaningEn = if (isShort) parts.getOrNull(1)?.trim().orEmpty() else parts.getOrNull(4)?.trim().orEmpty(),
                                exampleJp = if (isShort) "" else parts.getOrNull(5)?.trim().orEmpty(),
                                exampleTranslationRu = if (isShort) "" else parts.getOrNull(6)?.trim().orEmpty(),
                                exampleTranslationEn = if (isShort) "" else parts.getOrNull(7)?.trim().orEmpty(),
                                notes = if (isShort) parts.getOrNull(2)?.trim().orEmpty() else parts.getOrNull(8)?.trim().orEmpty(),
                                tags = if (isShort) "imported" else parts.getOrNull(9)?.trim().orEmpty(),
                                dueAtMillis = now,
                                createdAt = now + index,
                                updatedAt = now + index
                            )
                        )
                    }
                }
            } ?: return Result.failure(IllegalStateException("Unable to open input stream"))
            Result.success(imported)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sanitizeField(value: String): String =
        value.replace("\t", " ").replace("\n", " ").replace("\r", " ")
}
