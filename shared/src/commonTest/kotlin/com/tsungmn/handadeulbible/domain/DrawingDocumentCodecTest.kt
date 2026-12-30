package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.model.DrawingDocument
import com.tsungmn.handadeulbible.domain.model.DrawingDocumentCodec
import com.tsungmn.handadeulbible.domain.model.DrawingPoint
import com.tsungmn.handadeulbible.domain.model.DrawingStroke
import com.tsungmn.handadeulbible.domain.model.DrawingToolType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DrawingDocumentCodecTest {

    @Test
    fun emptyDocumentEncodesToNull() {
        assertNull(DrawingDocumentCodec.encode(DrawingDocument()))
    }

    @Test
    fun roundTripPreservesStrokesAndPoints() {
        val original = DrawingDocument(
            strokes = listOf(
                DrawingStroke(
                    tool = DrawingToolType.PEN,
                    colorKey = "ink",
                    widthRatio = 0.007f,
                    points = listOf(DrawingPoint(0.1f, 0.2f), DrawingPoint(0.5f, 0.6f)),
                ),
                DrawingStroke(
                    tool = DrawingToolType.HIGHLIGHTER,
                    colorKey = "yellow",
                    widthRatio = 0.032f,
                    points = listOf(DrawingPoint(0.2f, 0.3f)),
                ),
            ),
        )
        val encoded = DrawingDocumentCodec.encode(original)
        assertNotNull(encoded)
        val decoded = DrawingDocumentCodec.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun malformedJsonFallsBackToEmptyDocument() {
        val decoded = DrawingDocumentCodec.decode("{invalid json")
        assertTrue(decoded.strokes.isEmpty())
    }
}
