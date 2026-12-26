package com.example.data.srs

data class RubySegment(
    val text: String,
    val reading: String? = null
)

/**
 * Parses Japanese furigana notation like "食[た]べます" or "日本語[にほんご]"
 * as well as plain front + reading pairs.
 */
object FuriganaParser {
    private val bracketRegex = Regex("""([^\s\[\]]+)\[([^\[\]]+)\]""")

    fun hasInlineFurigana(text: String): Boolean = bracketRegex.containsMatchIn(text)

    fun stripFurigana(text: String): String =
        bracketRegex.replace(text) { it.groupValues[1] }

    fun parse(front: String, fallbackReading: String = ""): List<RubySegment> {
        if (hasInlineFurigana(front)) {
            val segments = mutableListOf<RubySegment>()
            var lastEnd = 0
            for (match in bracketRegex.findAll(front)) {
                if (match.range.first > lastEnd) {
                    segments.add(RubySegment(front.substring(lastEnd, match.range.first)))
                }
                segments.add(
                    RubySegment(
                        text = match.groupValues[1],
                        reading = match.groupValues[2]
                    )
                )
                lastEnd = match.range.last + 1
            }
            if (lastEnd < front.length) {
                segments.add(RubySegment(front.substring(lastEnd)))
            }
            return segments
        }

        val cleanReading = fallbackReading.trim()
        return if (cleanReading.isNotEmpty() && cleanReading != front.trim()) {
            listOf(RubySegment(text = front, reading = cleanReading))
        } else {
            listOf(RubySegment(text = front, reading = null))
        }
    }
}
