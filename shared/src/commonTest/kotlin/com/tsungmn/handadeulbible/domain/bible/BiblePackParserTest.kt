package com.tsungmn.handadeulbible.domain.bible

import kotlin.test.Test
import kotlin.test.assertEquals

class BiblePackParserTest {

    @Test
    fun parsesScrollmapperFormatA() {
        val raw = """
            {
              "books": [
                {
                  "name": "Genesis",
                  "chapters": [
                    {
                      "chapter": 1,
                      "verses": [
                        { "verse": 1, "text": "태초에 하나님이 천지를 창조하시니라" },
                        { "verse": 2, "text": "땅이 혼돈하고 공허하며" }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val parsed = BiblePackParser.parse(raw)
        assertEquals(2, parsed.size)
        assertEquals(1, parsed[0].bookId)
        assertEquals(1, parsed[0].chapter)
        assertEquals(1, parsed[0].verse)
        assertEquals("태초에 하나님이 천지를 창조하시니라", parsed[0].text)
    }

    @Test
    fun parsesThiagobodrukFormatBWithBomAndCleansEnWebArtifacts() {
        val raw = "\uFEFF" + """
            [
              {
                "abbrev": "gn",
                "chapters": [
                  [
                    "In the beginning , God \" (Elohim). created the heavens and the earth .",
                    "God said, \" Let there be light,\" and there was light.",
                    "God called the light \" day \", and the darkness he called \" night \"."
                  ]
                ]
              }
            ]
        """.trimIndent()
        val parsed = BiblePackParser.parse(raw)
        assertEquals(3, parsed.size)
        assertEquals("In the beginning, God created the heavens and the earth.", parsed[0].text)
        assertEquals("God said, \"Let there be light,\" and there was light.", parsed[1].text)
        assertEquals("God called the light \"day\", and the darkness he called \"night\".", parsed[2].text)
    }

    @Test
    fun parsesFlatFormatC() {
        val raw = """
            {
              "verses": [
                { "book_id": 20, "chapter": 16, "verse": 9, "text": "  사람이 마음으로 자기의 길을 계획할지라도  " }
              ]
            }
        """.trimIndent()
        val parsed = BiblePackParser.parse(raw)
        assertEquals(1, parsed.size)
        assertEquals(20, parsed[0].bookId)
        assertEquals(16, parsed[0].chapter)
        assertEquals(9, parsed[0].verse)
        assertEquals("사람이 마음으로 자기의 길을 계획할지라도", parsed[0].text)
    }

    @Test
    fun cleanVerseTextPreservesNormalQuotesAndCjk() {
        assertEquals(
            "起初，神創造天地。",
            BiblePackParser.cleanVerseText("起初，神創造天地。"),
        )
        assertEquals(
            "하나님이 말씀하시기를 \"빛이 생겨라\" 하시니",
            BiblePackParser.cleanVerseText("하나님이 말씀하시기를 \"빛이 생겨라\" 하시니"),
        )
    }
}
