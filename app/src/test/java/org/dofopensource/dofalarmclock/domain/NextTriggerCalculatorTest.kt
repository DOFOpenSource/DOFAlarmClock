package org.dofopensource.dofalarmclock.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NextTriggerCalculatorTest {
    private val calculator = NextTriggerCalculator()
    private val calendar = HolidayCalendar(
        (1..8).map { day ->
            HolidayDayInfo(
                date = LocalDate.of(2025, 10, day),
                type = HolidayDayType.STATUTORY_HOLIDAY,
                name = "国庆节",
            )
        },
    )

    @Test
    fun `deduplicate schedules next matching day once`() {
        val alarm = AlarmItem(
            hour = 7,
            minute = 30,
            smartWorkdayEnabled = true,
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Weekly(setOf(DayOfWeek.MONDAY)),
            overlapPolicy = OverlapPolicy.DEDUPLICATE,
        )

        val result = calculator.nextOccurrences(
            alarm = alarm,
            fromExclusive = LocalDateTime.of(2025, 3, 3, 6, 0),
            holidayProvider = calendar,
        )

        assertEquals(
            listOf(
                TriggerOccurrence(
                    LocalDateTime.of(2025, 3, 3, 7, 30),
                    TriggerSource.DEDUPLICATED,
                ),
            ),
            result,
        )
    }

    @Test
    fun `sound both schedules separate events for overlapping rules`() {
        val alarm = AlarmItem(
            hour = 7,
            minute = 0,
            smartWorkdayEnabled = true,
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Weekly(setOf(DayOfWeek.MONDAY)),
            overlapPolicy = OverlapPolicy.SOUND_BOTH,
        )

        val result = calculator.nextOccurrences(
            alarm = alarm,
            fromExclusive = LocalDateTime.of(2025, 3, 3, 6, 0),
            holidayProvider = calendar,
        )

        assertEquals(2, result.size)
        assertEquals(LocalDateTime.of(2025, 3, 3, 7, 0), result[0].triggerAt)
        assertEquals(TriggerSource.SMART_WORKDAY, result[0].source)
        assertEquals(LocalDateTime.of(2025, 3, 3, 7, 0), result[1].triggerAt)
        assertEquals(TriggerSource.MANUAL_CYCLE, result[1].source)
    }

    @Test
    fun `sound both schedules independent next dates for each source`() {
        val alarm = AlarmItem(
            hour = 7,
            minute = 0,
            smartWorkdayEnabled = true,
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Weekly(setOf(DayOfWeek.TUESDAY)),
            overlapPolicy = OverlapPolicy.SOUND_BOTH,
        )

        val result = calculator.nextOccurrences(
            alarm = alarm,
            fromExclusive = LocalDateTime.of(2025, 3, 3, 6, 0),
            holidayProvider = calendar,
        )

        assertEquals(
            listOf(
                TriggerOccurrence(
                    LocalDateTime.of(2025, 3, 3, 7, 0),
                    TriggerSource.SMART_WORKDAY,
                ),
                TriggerOccurrence(
                    LocalDateTime.of(2025, 3, 4, 7, 0),
                    TriggerSource.MANUAL_CYCLE,
                ),
            ),
            result,
        )
    }

    @Test
    fun `smart workday skips statutory holiday block`() {
        val alarm = AlarmItem(
            hour = 7,
            minute = 0,
            smartWorkdayEnabled = true,
            manualCycleEnabled = false,
            overlapPolicy = OverlapPolicy.DEDUPLICATE,
        )

        val result = calculator.nextOccurrences(
            alarm = alarm,
            fromExclusive = LocalDateTime.of(2025, 9, 30, 8, 0),
            holidayProvider = calendar,
        )

        assertEquals(
            listOf(
                TriggerOccurrence(
                    LocalDateTime.of(2025, 10, 9, 7, 0),
                    TriggerSource.DEDUPLICATED,
                ),
            ),
            result,
        )
    }

    @Test
    fun `monthly rule finds next month containing selected day`() {
        val alarm = AlarmItem(
            hour = 7,
            minute = 0,
            smartWorkdayEnabled = false,
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Monthly(setOf(31)),
            overlapPolicy = OverlapPolicy.DEDUPLICATE,
        )

        val result = calculator.nextOccurrences(
            alarm = alarm,
            fromExclusive = LocalDateTime.of(2025, 4, 30, 8, 0),
            holidayProvider = calendar,
        )

        assertEquals(
            listOf(
                TriggerOccurrence(
                    LocalDateTime.of(2025, 5, 31, 7, 0),
                    TriggerSource.DEDUPLICATED,
                ),
            ),
            result,
        )
    }

    @Test
    fun `disabled alarm has no next trigger`() {
        val result = calculator.nextOccurrences(
            alarm = AlarmItem(enabled = false),
            fromExclusive = LocalDateTime.of(2025, 3, 3, 6, 0),
            holidayProvider = calendar,
        )

        assertTrue(result.isEmpty())
    }
}
