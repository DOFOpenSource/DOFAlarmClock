package org.dofopensource.dofalarmclock.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEngineTest {
    private val engine = RuleEngine()
    private val calendar = HolidayCalendar(
        listOf(
            HolidayDayInfo(
                LocalDate.of(2025, 10, 1),
                HolidayDayType.STATUTORY_HOLIDAY,
                "国庆节",
            ),
            HolidayDayInfo(
                LocalDate.of(2025, 1, 26),
                HolidayDayType.MAKEUP_WORKDAY,
                "春节调休上班",
            ),
        ),
    )

    @Test
    fun `ordinary workday hits smart workday rule`() {
        val match = engine.evaluate(
            alarm = smartAlarm(),
            date = LocalDate.of(2025, 3, 3),
            holidayProvider = calendar,
        )

        assertEquals(HolidayDayType.WORKDAY, match.dayInfo.type)
        assertEquals(setOf(TriggerSource.SMART_WORKDAY), match.sources)
    }

    @Test
    fun `weekend misses smart workday rule`() {
        val match = engine.evaluate(
            alarm = smartAlarm(),
            date = LocalDate.of(2025, 3, 8),
            holidayProvider = calendar,
        )

        assertEquals(HolidayDayType.WEEKEND, match.dayInfo.type)
        assertFalse(match.isHit)
    }

    @Test
    fun `statutory holiday misses smart workday rule`() {
        val match = engine.evaluate(
            alarm = smartAlarm(),
            date = LocalDate.of(2025, 10, 1),
            holidayProvider = calendar,
        )

        assertEquals(HolidayDayType.STATUTORY_HOLIDAY, match.dayInfo.type)
        assertFalse(match.isHit)
    }

    @Test
    fun `makeup workday hits smart workday rule`() {
        val match = engine.evaluate(
            alarm = smartAlarm(),
            date = LocalDate.of(2025, 1, 26),
            holidayProvider = calendar,
        )

        assertEquals(HolidayDayType.MAKEUP_WORKDAY, match.dayInfo.type)
        assertEquals(setOf(TriggerSource.SMART_WORKDAY), match.sources)
    }

    @Test
    fun `both rules produce both sources when both hit`() {
        val alarm = smartAlarm().copy(
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Weekly(setOf(DayOfWeek.MONDAY)),
        )

        val match = engine.evaluate(
            alarm = alarm,
            date = LocalDate.of(2025, 3, 3),
            holidayProvider = calendar,
        )

        assertEquals(
            setOf(TriggerSource.SMART_WORKDAY, TriggerSource.MANUAL_CYCLE),
            match.sources,
        )
    }

    @Test
    fun `only smart rule hits when manual weekday does not match`() {
        val alarm = smartAlarm().copy(
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Weekly(setOf(DayOfWeek.MONDAY)),
        )

        val match = engine.evaluate(
            alarm = alarm,
            date = LocalDate.of(2025, 3, 4),
            holidayProvider = calendar,
        )

        assertEquals(setOf(TriggerSource.SMART_WORKDAY), match.sources)
    }

    @Test
    fun `only manual rule hits on weekend`() {
        val alarm = smartAlarm().copy(
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Weekly(setOf(DayOfWeek.SATURDAY)),
        )

        val match = engine.evaluate(
            alarm = alarm,
            date = LocalDate.of(2025, 3, 8),
            holidayProvider = calendar,
        )

        assertEquals(setOf(TriggerSource.MANUAL_CYCLE), match.sources)
    }

    @Test
    fun `neither rule hits on ordinary weekend without matching manual day`() {
        val alarm = smartAlarm().copy(
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Weekly(setOf(DayOfWeek.MONDAY)),
        )

        val match = engine.evaluate(
            alarm = alarm,
            date = LocalDate.of(2025, 3, 9),
            holidayProvider = calendar,
        )

        assertFalse(match.isHit)
        assertTrue(match.sources.isEmpty())
    }

    @Test
    fun `monthly manual cycle matches selected day of month`() {
        val alarm = AlarmItem(
            enabled = true,
            smartWorkdayEnabled = false,
            manualCycleEnabled = true,
            manualCycle = ManualCycle.Monthly(setOf(15, 31)),
        )

        val hit = engine.evaluate(
            alarm = alarm,
            date = LocalDate.of(2025, 3, 15),
            holidayProvider = calendar,
        )
        val miss = engine.evaluate(
            alarm = alarm,
            date = LocalDate.of(2025, 3, 16),
            holidayProvider = calendar,
        )

        assertEquals(setOf(TriggerSource.MANUAL_CYCLE), hit.sources)
        assertFalse(miss.isHit)
    }

    @Test
    fun `disabled alarm never hits`() {
        val match = engine.evaluate(
            alarm = smartAlarm().copy(enabled = false),
            date = LocalDate.of(2025, 3, 3),
            holidayProvider = calendar,
        )

        assertFalse(match.isHit)
    }

    private fun smartAlarm(): AlarmItem {
        return AlarmItem(
            enabled = true,
            smartWorkdayEnabled = true,
            manualCycleEnabled = false,
        )
    }
}
