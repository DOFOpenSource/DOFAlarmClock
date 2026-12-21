package org.dofopensource.dofalarmclock.domain

import java.time.DayOfWeek
import java.time.LocalDate

enum class OverlapPolicy {
    DEDUPLICATE,
    SOUND_BOTH,
}

enum class CallPolicy {
    DELAY_AFTER_CALL,
    SILENT_SKIP,
}

sealed interface ManualCycle {
    data class Weekly(val days: Set<DayOfWeek>) : ManualCycle

    data class Monthly(val daysOfMonth: Set<Int>) : ManualCycle
}

enum class TriggerSource {
    SMART_WORKDAY,
    MANUAL_CYCLE,
    DEDUPLICATED,
}

data class AlarmItem(
    val id: Long = 0L,
    val label: String = "",
    val hour: Int = 7,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val smartWorkdayEnabled: Boolean = true,
    val manualCycleEnabled: Boolean = false,
    val manualCycle: ManualCycle = ManualCycle.Weekly(
        setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        ),
    ),
    val overlapPolicy: OverlapPolicy = OverlapPolicy.DEDUPLICATE,
    val callPolicy: CallPolicy = CallPolicy.DELAY_AFTER_CALL,
    val vibrate: Boolean = true,
    val soundUri: String? = AlarmSounds.DEFAULT_ID,
    val ringDurationMinutes: Int = 5,
    val repeatCount: Int = 3,
    val repeatIntervalMinutes: Int = 10,
)

enum class HolidayDayType {
    WORKDAY,
    WEEKEND,
    STATUTORY_HOLIDAY,
    MAKEUP_WORKDAY,
}

data class HolidayDayInfo(
    val date: LocalDate,
    val type: HolidayDayType,
    val name: String,
)

interface HolidayProvider {
    fun infoFor(date: LocalDate): HolidayDayInfo
}
