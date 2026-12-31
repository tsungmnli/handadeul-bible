package com.tsungmn.handadeulbible.domain.bible

import com.tsungmn.handadeulbible.domain.model.BibleVerseInsert
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 표준 퍼블릭 도메인 성경 JSON 포맷(Format A/B/C) 파서 및 텍스트 정규화기.
 */
object BiblePackParser {
    private val json = Json { ignoreUnknownKeys = true }
    private val controlCharsRegex = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")
    private val strayFootnoteArtifactRegex = Regex("\\s*\"\\s*\\([^)]*\\)\\.?")
    private val spaceBeforePunctuationRegex = Regex("\\s+([,.;:?!])")
    private val paddedStraightQuoteRegex = Regex("\"\\s*([^\"]+?)\\s*\"")
    private val multiSpaceRegex = Regex("\\s{2,}")

    fun cleanVerseText(raw: String): String {
        var text = raw
            .removePrefix("\uFEFF")
            .replace(controlCharsRegex, "")
            .replace(strayFootnoteArtifactRegex, "")
            .replace(spaceBeforePunctuationRegex, "$1")
        text = paddedStraightQuoteRegex.replace(text) { match ->
            "\"${match.groupValues[1].trim()}\""
        }
        return text
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    fun parse(rawText: String): List<BibleVerseInsert> {
        val cleaned = rawText.removePrefix("\uFEFF")
        val root = json.parseToJsonElement(cleaned)
        val rows = ArrayList<BibleVerseInsert>(31_200)

        when (root) {
            is JsonObject -> {
                val booksElement = root["books"]
                val flatVersesElement = root["verses"]
                when {
                    booksElement is JsonArray -> {
                        // Format A: scrollmapper { books: [{ chapters: [{ chapter, verses: [{ verse, text }] }] }] }
                        booksElement.forEachIndexed { bookIdx, bookEl ->
                            val bookId = bookIdx + 1
                            if (bookId !in 1..66) return@forEachIndexed
                            val chapters = (bookEl as? JsonObject)?.get("chapters") as? JsonArray
                                ?: return@forEachIndexed
                            chapters.forEachIndexed { chIdx, chEl ->
                                val chObj = chEl as? JsonObject ?: return@forEachIndexed
                                val chapterNum = chObj["chapter"]?.jsonPrimitive?.intOrNull ?: (chIdx + 1)
                                val verses = chObj["verses"] as? JsonArray ?: return@forEachIndexed
                                verses.forEachIndexed { vIdx, vEl ->
                                    val vObj = vEl as? JsonObject ?: return@forEachIndexed
                                    val verseNum = vObj["verse"]?.jsonPrimitive?.intOrNull ?: (vIdx + 1)
                                    val text = cleanVerseText(vObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty())
                                    if (chapterNum > 0 && verseNum > 0 && text.isNotEmpty()) {
                                        rows.add(BibleVerseInsert(bookId, chapterNum, verseNum, text))
                                    }
                                }
                            }
                        }
                    }

                    flatVersesElement is JsonArray -> {
                        // Format C: flat { verses: [{ book | book_id, chapter, verse, text }] }
                        flatVersesElement.forEach { vEl ->
                            val vObj = vEl as? JsonObject ?: return@forEach
                            val bookId = vObj["book"]?.jsonPrimitive?.intOrNull
                                ?: vObj["book_id"]?.jsonPrimitive?.intOrNull
                                ?: return@forEach
                            val chapterNum = vObj["chapter"]?.jsonPrimitive?.intOrNull ?: return@forEach
                            val verseNum = vObj["verse"]?.jsonPrimitive?.intOrNull ?: return@forEach
                            val text = cleanVerseText(vObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty())
                            if (bookId in 1..66 && chapterNum > 0 && verseNum > 0 && text.isNotEmpty()) {
                                rows.add(BibleVerseInsert(bookId, chapterNum, verseNum, text))
                            }
                        }
                    }

                    else -> throw IllegalArgumentException("Unrecognized Bible JSON object format.")
                }
            }

            is JsonArray -> {
                // Format B: thiagobodruk [{ abbrev, chapters: [["v1", "v2"], ...] }]
                root.forEachIndexed { bookIdx, bookEl ->
                    val bookId = bookIdx + 1
                    if (bookId !in 1..66) return@forEachIndexed
                    val chapters = bookEl.jsonObject["chapters"]?.jsonArray ?: return@forEachIndexed
                    chapters.forEachIndexed { chIdx, chEl ->
                        val chapterNum = chIdx + 1
                        val verses = chEl as? JsonArray ?: return@forEachIndexed
                        verses.forEachIndexed { vIdx, vEl ->
                            val verseNum = vIdx + 1
                            val text = cleanVerseText(vEl.jsonPrimitive.contentOrNull.orEmpty())
                            if (text.isNotEmpty()) {
                                rows.add(BibleVerseInsert(bookId, chapterNum, verseNum, text))
                            }
                        }
                    }
                }
            }

            else -> throw IllegalArgumentException("Unrecognized Bible JSON format.")
        }

        return rows
    }
}
