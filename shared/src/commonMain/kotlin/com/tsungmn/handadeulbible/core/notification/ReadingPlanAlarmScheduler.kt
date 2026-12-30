package com.tsungmn.handadeulbible.core.notification

interface ReadingPlanAlarmScheduler {
    fun scheduleDailyReminder(planId: String, title: String, timeHHmm: String): Boolean
    fun cancelReminder(planId: String)
}

class NoOpReadingPlanAlarmScheduler : ReadingPlanAlarmScheduler {
    override fun scheduleDailyReminder(planId: String, title: String, timeHHmm: String): Boolean = false
    override fun cancelReminder(planId: String) = Unit
}

expect fun createPlatformReadingPlanAlarmScheduler(): ReadingPlanAlarmScheduler
