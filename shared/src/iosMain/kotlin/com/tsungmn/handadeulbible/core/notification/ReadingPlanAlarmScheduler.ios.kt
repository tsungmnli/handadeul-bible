package com.tsungmn.handadeulbible.core.notification

actual fun createPlatformReadingPlanAlarmScheduler(): ReadingPlanAlarmScheduler =
    NoOpReadingPlanAlarmScheduler()
