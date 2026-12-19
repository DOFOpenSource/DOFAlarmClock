package org.dofopensource.dofalarmclock.domain

import java.time.DayOfWeek
import java.time.LocalDate

data class RuleMatch(
    val date: LocalDate,
    val dayInfo: HolidayDayInfo,
    val sources: Set<TriggerSource>,
) {
    val isHit: Boolean
        get() = sources.isNotEmpty()
}

class HolidayCalendar(
    holidays: Iterable<HolidayDayInfo> = emptyList(),
) : HolidayProvider {
    private val entries = holidays.associateBy(HolidayDayInfo::date)

    override fun infoFor(date: LocalDate): HolidayDayInfo {
        return entries[date] ?: ordinaryDay(date)
    }

    private fun ordinaryDay(date: LocalDate): HolidayDayInfo {
        val weekend = date.dayOfWeek == DayOfWeek.SATURDAY ||
            date.dayOfWeek == DayOfWeek.SUNDAY
        return HolidayDayInfo(
            date = date,
            type = if (weekend) HolidayDayType.WEEKEND else HolidayDayType.WORKDAY,
            name = if (weekend) "周末" else "工作日",
        )
    }
}

class RuleEngine {
    fun evaluate(
        alarm: AlarmItem,
        date: LocalDate,
        holidayProvider: HolidayProvider,
    ): RuleMatch {
        if (!alarm.enabled) {
            return RuleMatch(date, holidayProvider.infoFor(date), emptySet())
        }

        val dayInfo = holidayProvider.infoFor(date)
        val sources = buildSet {
            if (alarm.smartWorkdayEnabled && isStatutoryWorkday(dayInfo.type)) {
                add(TriggerSource.SMART_WORKDAY)
            }
            if (alarm.manualCycleEnabled && matchesManualCycle(alarm.manualCycle, date)) {
                add(TriggerSource.MANUAL_CYCLE)
            }
        }
        return RuleMatch(
            date = date,
            dayInfo = dayInfo,
            sources = sources,
        )
    }

    private fun isStatutoryWorkday(type: HolidayDayType): Boolean {
        return type == HolidayDayType.WORKDAY || type == HolidayDayType.MAKEUP_WORKDAY
    }

    private fun matchesManualCycle(cycle: ManualCycle, date: LocalDate): Boolean {
        return when (cycle) {
            is ManualCycle.Weekly -> date.dayOfWeek in cycle.days
            is ManualCycle.Monthly -> date.dayOfMonth in cycle.daysOfMonth
        }
    }
}

object OverlapResolver {
    fun resolve(
        match: RuleMatch,
        policy: OverlapPolicy,
    ): List<TriggerSource> {
        if (!match.isHit) {
            return emptyList()
        }
        return when (policy) {
            OverlapPolicy.DEDUPLICATE -> listOf(TriggerSource.DEDUPLICATED)
            OverlapPolicy.SOUND_BOTH -> buildList {
                if (TriggerSource.SMART_WORKDAY in match.sources) {
                    add(TriggerSource.SMART_WORKDAY)
                }
                if (TriggerSource.MANUAL_CYCLE in match.sources) {
                    add(TriggerSource.MANUAL_CYCLE)
                }
            }
        }
    }
}
