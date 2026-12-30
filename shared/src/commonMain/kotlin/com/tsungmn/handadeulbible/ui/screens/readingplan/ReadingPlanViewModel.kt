package com.tsungmn.handadeulbible.ui.screens.readingplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tsungmn.handadeulbible.core.notification.ReadingPlanAlarmScheduler
import com.tsungmn.handadeulbible.core.notification.createPlatformReadingPlanAlarmScheduler
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BibleReadingPlanChapterStatus
import com.tsungmn.handadeulbible.domain.model.BookReadingProgressItem
import com.tsungmn.handadeulbible.domain.model.ReadingChapterCoord
import com.tsungmn.handadeulbible.domain.model.ReadingPlanCalculator
import com.tsungmn.handadeulbible.domain.model.ReadingPlanPreset
import com.tsungmn.handadeulbible.domain.model.ReadingPlanRecord
import com.tsungmn.handadeulbible.domain.model.TodayReadingChapterItem
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

class ReadingPlanViewModel(
    private val contentRepository: ContentRepository,
    private val userRepository: UserRepository,
    private val alarmScheduler: ReadingPlanAlarmScheduler = createPlatformReadingPlanAlarmScheduler(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReadingPlanUiState>(ReadingPlanUiState.Loading)
    val uiState: StateFlow<ReadingPlanUiState> = _uiState.asStateFlow()

    private var cachedBooks: List<BibleBookInfo> = emptyList()
    private var idSeq: Long = 1L

    init {
        refresh()
    }

    fun refresh(snackbarMessage: String? = null) {
        viewModelScope.launch {
            runCatching {
                if (cachedBooks.isEmpty()) {
                    cachedBooks = contentRepository.getLocalizedBooks("ko")
                }
                val plans = userRepository.getAllReadingPlans()
                val activeRecord = plans.firstOrNull { it.isActive }
                val activeView = activeRecord?.let { buildActiveViewData(it, cachedBooks) }
                ReadingPlanContent(
                    activePlan = activeView,
                    allPlans = plans,
                    availableBooks = cachedBooks,
                    snackbarMessage = snackbarMessage,
                )
            }.onSuccess { content ->
                _uiState.value = ReadingPlanUiState.Success(content)
            }.onFailure { err ->
                _uiState.value = ReadingPlanUiState.Error(
                    err.message?.takeIf { it.isNotBlank() } ?: "통독 계획을 불러오지 못했어요.",
                )
            }
        }
    }

    fun startPresetPlan(
        preset: ReadingPlanPreset,
        onCreated: () -> Unit = {},
    ) {
        val now = nowEpochMs()
        val startDate = todayLocalDate().toString()
        val endDate = ReadingPlanCalculator.computeEndDateIso(startDate, preset.durationDays)
        val plan = ReadingPlanRecord(
            id = "plan_${preset.key}_${now}_${++idSeq}",
            title = preset.title,
            presetKey = preset.key,
            bookIds = preset.bookIds,
            startDate = startDate,
            endDate = endDate,
            dailyChapters = preset.dailyChapters,
            alarmEnabled = false,
            alarmTime = null,
            isActive = true,
            createdAt = now,
        )
        viewModelScope.launch {
            userRepository.createReadingPlan(plan)
            refresh("${preset.title} 통독을 시작했어요.")
            onCreated()
        }
    }

    fun createCustomPlan(
        title: String,
        bookIds: List<Int>,
        durationDays: Int,
        dailyChapters: Int,
        alarmEnabled: Boolean,
        alarmTime: String?,
        startDateIso: String? = null,
        onCreated: () -> Unit = {},
    ) {
        val cleanedBooks = bookIds.distinct().sorted()
        if (cleanedBooks.isEmpty()) return
        val now = nowEpochMs()
        val startDate = startDateIso?.trim()?.takeIf { it.isNotEmpty() } ?: todayLocalDate().toString()
        val endDate = ReadingPlanCalculator.computeEndDateIso(startDate, durationDays.coerceAtLeast(1))
        val cleanTitle = title.trim().ifEmpty { "나만의 성경 통독" }
        val cleanAlarmTime = alarmTime?.trim()?.takeIf { alarmEnabled && it.isNotEmpty() }
        val plan = ReadingPlanRecord(
            id = "plan_custom_${now}_${++idSeq}",
            title = cleanTitle,
            presetKey = "custom",
            bookIds = cleanedBooks,
            startDate = startDate,
            endDate = endDate,
            dailyChapters = dailyChapters.coerceAtLeast(1),
            alarmEnabled = alarmEnabled && cleanAlarmTime != null,
            alarmTime = cleanAlarmTime,
            isActive = true,
            createdAt = now,
        )
        viewModelScope.launch {
            userRepository.createReadingPlan(plan)
            if (plan.alarmEnabled && plan.alarmTime != null) {
                alarmScheduler.scheduleDailyReminder(plan.id, plan.title, plan.alarmTime)
            }
            refresh("${plan.title} 계획을 만들었어요.")
            onCreated()
        }
    }

    fun toggleChapterCompleted(
        bookId: Int,
        chapter: Int,
        onUpdated: () -> Unit = {},
    ) {
        val active = (_uiState.value as? ReadingPlanUiState.Success)?.content?.activePlan?.plan ?: return
        val coord = ReadingChapterCoord(bookId, chapter)
        val currentlyCompleted = active.completed.any { it.bookId == bookId && it.chapter == chapter }
        val nextCompleted = !currentlyCompleted
        val now = nowEpochMs()

        viewModelScope.launch {
            userRepository.setReadingChapterCompleted(
                planId = active.id,
                bookId = bookId,
                chapter = chapter,
                completed = nextCompleted,
                timestampMs = now,
            )
            val bookName = cachedBooks.firstOrNull { it.bookId == bookId }?.fullName ?: "성경"
            val msg = if (nextCompleted) {
                "$bookName ${chapter}장 읽음 완료"
            } else {
                "$bookName ${chapter}장 읽음 표시를 취소했어요"
            }
            refresh(msg)
            onUpdated()
        }
    }

    fun updateAlarm(
        enabled: Boolean,
        alarmTime: String?,
    ) {
        val active = (_uiState.value as? ReadingPlanUiState.Success)?.content?.activePlan?.plan ?: return
        val cleanTime = alarmTime?.trim()?.takeIf { enabled && it.isNotEmpty() }
        val finalEnabled = enabled && cleanTime != null

        viewModelScope.launch {
            userRepository.updateReadingPlanAlarm(active.id, finalEnabled, cleanTime)
            if (finalEnabled && cleanTime != null) {
                alarmScheduler.scheduleDailyReminder(active.id, active.title, cleanTime)
                refresh("매일 $cleanTime 알림을 설정했어요.")
            } else {
                alarmScheduler.cancelReminder(active.id)
                refresh("통독 알림을 껐어요.")
            }
        }
    }

    fun switchActivePlan(
        planId: String,
        onSwitched: () -> Unit = {},
    ) {
        viewModelScope.launch {
            userRepository.setActiveReadingPlan(planId)
            refresh("활성 통독 계획을 변경했어요.")
            onSwitched()
        }
    }

    fun deleteActivePlan(onDeleted: () -> Unit = {}) {
        val active = (_uiState.value as? ReadingPlanUiState.Success)?.content?.activePlan?.plan ?: return
        alarmScheduler.cancelReminder(active.id)
        viewModelScope.launch {
            userRepository.deleteReadingPlan(active.id)
            refresh("통독 계획을 삭제했어요.")
            onDeleted()
        }
    }

    fun clearSnackbar() {
        val current = (_uiState.value as? ReadingPlanUiState.Success)?.content ?: return
        _uiState.value = ReadingPlanUiState.Success(current.copy(snackbarMessage = null))
    }

    fun statusForBibleChapter(bookId: Int, chapter: Int): BibleReadingPlanChapterStatus? {
        val content = (_uiState.value as? ReadingPlanUiState.Success)?.content ?: return null
        val activeData = content.activePlan ?: return null
        val plan = activeData.plan
        if (bookId !in plan.bookIds) return null

        val completedSet = plan.completed.map { ReadingChapterCoord(it.bookId, it.chapter) }.toSet()
        val ordered = ReadingPlanCalculator.buildReadingOrder(plan.bookIds)
        val currentCoord = ReadingChapterCoord(bookId, chapter)
        val next = ReadingPlanCalculator.findNextUnread(ordered, completedSet, after = currentCoord)
        val nextLabel = next?.let { coord ->
            val name = content.availableBooks.firstOrNull { it.bookId == coord.bookId }?.fullName
                ?: content.availableBooks.firstOrNull { it.bookId == coord.bookId }?.shortName
                ?: "성경"
            "$name ${coord.chapter}장"
        }
        return BibleReadingPlanChapterStatus(
            planId = plan.id,
            planTitle = plan.title,
            bookId = bookId,
            chapter = chapter,
            isCompleted = currentCoord in completedSet,
            completedChapters = activeData.completedCount,
            totalChapters = activeData.totalChapters,
            nextUnread = next,
            nextUnreadLabel = nextLabel,
        )
    }

    private fun buildActiveViewData(
        plan: ReadingPlanRecord,
        books: List<BibleBookInfo>,
    ): ReadingPlanActiveViewData {
        val bookNameById = books.associate { it.bookId to it.fullName }
        val ordered = ReadingPlanCalculator.buildReadingOrder(plan.bookIds)
        val orderedSet = ordered.toSet()
        val completedSet = plan.completed
            .map { ReadingChapterCoord(it.bookId, it.chapter) }
            .filter { it in orderedSet }
            .toSet()

        val tz = TimeZone.currentSystemDefault()
        val today = todayLocalDate()
        val completedTodaySet = plan.completed
            .filter { prog ->
                Instant.fromEpochMilliseconds(prog.completedAtEpochMs)
                    .toLocalDateTime(tz).date == today
            }
            .map { ReadingChapterCoord(it.bookId, it.chapter) }
            .filter { it in orderedSet }
            .toSet()

        val todayCoords = ReadingPlanCalculator.computeTodayAssignments(
            ordered = ordered,
            completedSet = completedSet,
            completedTodaySet = completedTodaySet,
            dailyChapters = plan.dailyChapters,
        )
        val todayItems = todayCoords.map { coord ->
            TodayReadingChapterItem(
                bookId = coord.bookId,
                bookName = bookNameById[coord.bookId] ?: "성경",
                chapter = coord.chapter,
                isCompleted = coord in completedSet,
            )
        }
        val bookProgress = plan.bookIds.distinct().map { bookId ->
            val total = ReadingPlanCalculator.chapterCountForBook(bookId)
            val readChapters = completedSet.filter { it.bookId == bookId }.map { it.chapter }.toSet()
            val nextUnreadCh = (1..total).firstOrNull { it !in readChapters }
            BookReadingProgressItem(
                bookId = bookId,
                bookName = bookNameById[bookId] ?: "성경",
                completedChapters = readChapters.size,
                totalChapters = total,
                nextUnreadChapter = nextUnreadCh,
            )
        }
        val total = ordered.size
        val completedCount = completedSet.size
        val fraction = if (total <= 0) 0f else (completedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val nextUnread = ReadingPlanCalculator.findNextUnread(ordered, completedSet)

        return ReadingPlanActiveViewData(
            plan = plan,
            totalChapters = total,
            completedCount = completedCount,
            progressFraction = fraction,
            todayItems = todayItems,
            todayCompletedCount = todayItems.count { it.isCompleted },
            bookProgress = bookProgress,
            nextUnread = nextUnread,
        )
    }

    private fun todayLocalDate(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    private fun nowEpochMs(): Long = Clock.System.now().toEpochMilliseconds()
}
