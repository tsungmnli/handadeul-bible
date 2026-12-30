package com.tsungmn.handadeulbible.domain.model

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.core.database.CanonicalBibleCatalog
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

@Immutable
data class ReadingChapterCoord(
    val bookId: Int,
    val chapter: Int,
)

@Immutable
data class ReadingChapterProgress(
    val bookId: Int,
    val chapter: Int,
    val completedAtEpochMs: Long,
)

@Immutable
data class ReadingPlanPreset(
    val key: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val durationDays: Int,
    val bookIds: List<Int>,
) {
    val totalChapters: Int
        get() = ReadingPlanCalculator.totalChapters(bookIds)

    val dailyChapters: Int
        get() = ReadingPlanCalculator.dailyChaptersForDuration(totalChapters, durationDays)

    companion object {
        val PRESETS: List<ReadingPlanPreset> = listOf(
            ReadingPlanPreset(
                key = "year_1",
                title = "1년 1독",
                subtitle = "하루 약 4장씩 성경 전체 66권을 완독해요",
                badgeText = "추천",
                durationDays = 365,
                bookIds = (1..66).toList(),
            ),
            ReadingPlanPreset(
                key = "nt_90",
                title = "신약 90일 집중",
                subtitle = "하루 약 3장씩 신약 27권을 부담 없이 읽어요",
                badgeText = "입문",
                durationDays = 90,
                bookIds = (40..66).toList(),
            ),
            ReadingPlanPreset(
                key = "ps_prov_30",
                title = "시편 · 잠언 30일",
                subtitle = "매일 시편과 잠언으로 깊게 묵상해요",
                badgeText = "묵상",
                durationDays = 30,
                bookIds = listOf(19, 20),
            ),
        )
    }
}

enum class ReadingPlanScopeOption(
    val label: String,
    val subtitle: String,
) {
    FULL_BIBLE("성경 전체 (66권)", "창세기~요한계시록 · 총 1,189장"),
    OLD_TESTAMENT("구약 (39권)", "창세기~말라기 · 총 929장"),
    NEW_TESTAMENT("신약 (27권)", "마태복음~요한계시록 · 총 260장"),
    GOSPELS("사복음서 (4권)", "마태·마가·누가·요한복음 · 총 89장"),
    CUSTOM_BOOKS("원하는 책 직접 선택", "읽고 싶은 성경 권을 자유롭게 골라요"),
}

@Immutable
data class ReadingPlanRecord(
    val id: String,
    val title: String,
    val presetKey: String? = null,
    val bookIds: List<Int>,
    val startDate: String,
    val endDate: String,
    val dailyChapters: Int,
    val alarmEnabled: Boolean = false,
    val alarmTime: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val completed: List<ReadingChapterProgress> = emptyList(),
)

@Immutable
data class TodayReadingChapterItem(
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val isCompleted: Boolean,
)

@Immutable
data class BookReadingProgressItem(
    val bookId: Int,
    val bookName: String,
    val completedChapters: Int,
    val totalChapters: Int,
    val nextUnreadChapter: Int?,
) {
    val progressFraction: Float
        get() = if (totalChapters <= 0) 0f else (completedChapters.toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f)
}

@Immutable
data class BibleReadingPlanChapterStatus(
    val planId: String,
    val planTitle: String,
    val bookId: Int,
    val chapter: Int,
    val isCompleted: Boolean,
    val completedChapters: Int,
    val totalChapters: Int,
    val nextUnread: ReadingChapterCoord?,
    val nextUnreadLabel: String?,
)

object ReadingPlanCalculator {
    private val chapterCountByBookId: Map<Int, Int> =
        CanonicalBibleCatalog.books.associate { it.id to it.chapters }

    fun chapterCountForBook(bookId: Int): Int = chapterCountByBookId[bookId] ?: 1

    fun bookIdsForScope(
        scope: ReadingPlanScopeOption,
        customSelected: Set<Int> = emptySet(),
    ): List<Int> = when (scope) {
        ReadingPlanScopeOption.FULL_BIBLE -> (1..66).toList()
        ReadingPlanScopeOption.OLD_TESTAMENT -> (1..39).toList()
        ReadingPlanScopeOption.NEW_TESTAMENT -> (40..66).toList()
        ReadingPlanScopeOption.GOSPELS -> listOf(40, 41, 42, 43)
        ReadingPlanScopeOption.CUSTOM_BOOKS -> customSelected.sorted()
    }

    fun defaultBookIdsForPreset(presetKey: String?): List<Int> = when (presetKey) {
        "year_1" -> (1..66).toList()
        "nt_90" -> (40..66).toList()
        "ps_prov_30" -> listOf(19, 20)
        else -> (1..66).toList()
    }

    fun totalChapters(bookIds: List<Int>): Int =
        bookIds.distinct().sumOf { chapterCountForBook(it) }

    fun dailyChaptersForDuration(totalChapters: Int, durationDays: Int): Int {
        if (totalChapters <= 0) return 1
        val safeDays = durationDays.coerceAtLeast(1)
        return ((totalChapters + safeDays - 1) / safeDays).coerceAtLeast(1)
    }

    fun durationDaysForDailyChapters(totalChapters: Int, dailyChapters: Int): Int {
        if (totalChapters <= 0) return 1
        val safeDaily = dailyChapters.coerceAtLeast(1)
        return ((totalChapters + safeDaily - 1) / safeDaily).coerceAtLeast(1)
    }

    fun computeEndDateIso(startDateIso: String, durationDays: Int): String = runCatching {
        val start = LocalDate.parse(startDateIso)
        start.plus(DatePeriod(days = (durationDays - 1).coerceAtLeast(0))).toString()
    }.getOrDefault(startDateIso)

    fun buildReadingOrder(bookIds: List<Int>): List<ReadingChapterCoord> = buildList {
        bookIds.distinct().forEach { bookId ->
            val count = chapterCountForBook(bookId)
            for (ch in 1..count) {
                add(ReadingChapterCoord(bookId = bookId, chapter = ch))
            }
        }
    }

    fun computeTodayAssignments(
        ordered: List<ReadingChapterCoord>,
        completedSet: Set<ReadingChapterCoord>,
        completedTodaySet: Set<ReadingChapterCoord>,
        dailyChapters: Int,
    ): List<ReadingChapterCoord> {
        if (ordered.isEmpty()) return emptyList()
        val orderedSet = ordered.toSet()
        val todayCompletedInOrder = ordered.filter { it in completedTodaySet && it in orderedSet }
        val targetCount = maxOf(dailyChapters.coerceAtLeast(1), todayCompletedInOrder.size)
        val result = todayCompletedInOrder.toMutableList()
        val alreadyIncluded = result.toMutableSet()

        if (result.size < targetCount) {
            for (coord in ordered) {
                if (coord !in completedSet && coord !in alreadyIncluded) {
                    result.add(coord)
                    alreadyIncluded.add(coord)
                    if (result.size >= targetCount) break
                }
            }
        }
        return result.sortedBy { ordered.indexOf(it) }
    }

    fun findNextUnread(
        ordered: List<ReadingChapterCoord>,
        completedSet: Set<ReadingChapterCoord>,
        after: ReadingChapterCoord? = null,
    ): ReadingChapterCoord? {
        if (ordered.isEmpty()) return null
        if (after != null) {
            val startIdx = ordered.indexOf(after)
            if (startIdx >= 0) {
                for (idx in (startIdx + 1) until ordered.size) {
                    if (ordered[idx] !in completedSet) return ordered[idx]
                }
            }
        }
        return ordered.firstOrNull { it !in completedSet }
    }
}
