package com.tsungmn.handadeulbible.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class DrawingToolType {
    PEN,
    HIGHLIGHTER,
}

@Immutable
@Serializable
data class DrawingPoint(
    val x: Float,
    val y: Float,
)

@Immutable
@Serializable
data class DrawingStroke(
    val tool: DrawingToolType,
    val colorKey: String,
    val widthRatio: Float,
    val points: List<DrawingPoint>,
)

@Immutable
@Serializable
data class DrawingDocument(
    val version: Int = CURRENT_VERSION,
    val aspectRatio: Float = DEFAULT_ASPECT_RATIO,
    val strokes: List<DrawingStroke> = emptyList(),
) {
    companion object {
        const val CURRENT_VERSION = 1
        const val DEFAULT_ASPECT_RATIO = 1.4f
    }
}

object DrawingDocumentCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(document: DrawingDocument): String? {
        if (document.strokes.isEmpty()) return null
        return json.encodeToString(DrawingDocument.serializer(), document)
    }

    fun decode(rawJson: String?): DrawingDocument {
        if (rawJson.isNullOrBlank()) return DrawingDocument()
        return runCatching {
            json.decodeFromString(DrawingDocument.serializer(), rawJson)
        }.getOrElse {
            DrawingDocument()
        }
    }
}
