package org.dofopensource.dofalarmclock.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class TriggerOccurrence(
    val triggerAt: LocalDateTime,
    val source: TriggerSource,
)

class NextTriggerCalculator(
    private val ruleEngine: RuleEngine = RuleEngine(),
    private val searchHorizonDays: Int = 366 * 12,
) {
    fun nextOccurrences(
        alarm: AlarmItem,
        fromExclusive: LocalDateTime,
        holidayProvider: HolidayProvider,
    ): List<TriggerOccurrence> {
        if (!alarm.enabled) {
            return emptyList()
        }

        val targetSources: Set<TriggerSource> = when (alarm.overlapPolicy) {
            OverlapPolicy.DEDUPLICATE -> {
                if (!alarm.smartWorkdayEnabled && !alarm.manualCycleEnabled) {
                    return emptyList()
                }
                setOf(TriggerSource.DEDUPLICATED)
            }

            OverlapPolicy.SOUND_BOTH -> buildSet {
                if (alarm.smartWorkdayEnabled) add(TriggerSource.SMART_WORKDAY)
                if (alarm.manualCycleEnabled) add(TriggerSource.MANUAL_CYCLE)
            }.also {
                if (it.isEmpty()) return emptyList()
            }
        }

        val found = linkedMapOf<TriggerSource, TriggerOccurrence>()
        val alarmTime = LocalTime.of(alarm.hour, alarm.minute)
        var date: LocalDate = fromExclusive.toLocalDate()

        repeat(searchHorizonDays) {
            val candidate = date.atTime(alarmTime)
            if (candidate.isAfter(fromExclusive)) {
                val match = ruleEngine.evaluate(alarm, date, holidayProvider)
                when (alarm.overlapPolicy) {
                    OverlapPolicy.DEDUPLICATE -> {
                        if (match.isHit) {
                            found[TriggerSource.DEDUPLICATED] = TriggerOccurrence(
                                triggerAt = candidate,
                                source = TriggerSource.DEDUPLICATED,
                            )
                        }
                    }

                    OverlapPolicy.SOUND_BOTH -> {
                        match.sources.forEach { source ->
                            if (source in targetSources && source !in found) {
                                found[source] = TriggerOccurrence(
                                    triggerAt = candidate,
                                    source = source,
                                )
                            }
                        }
                    }
                }
            }

            if (found.keys.containsAll(targetSources)) {
                return found.values.sortedWith(
                    compareBy<TriggerOccurrence> { it.triggerAt }
                        .thenBy { it.source.ordinal },
                )
            }
            date = date.plusDays(1)
        }

        return found.values.sortedWith(
            compareBy<TriggerOccurrence> { it.triggerAt }
                .thenBy { it.source.ordinal },
        )
    }
}
