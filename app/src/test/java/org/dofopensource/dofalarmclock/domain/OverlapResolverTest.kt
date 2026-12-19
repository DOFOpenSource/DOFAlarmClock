package org.dofopensource.dofalarmclock.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class OverlapResolverTest {
    private val date = LocalDate.of(2025, 3, 3)

    @Test
    fun `deduplicate emits one event when both rules hit`() {
        val result = OverlapResolver.resolve(
            match = matchOf(TriggerSource.SMART_WORKDAY, TriggerSource.MANUAL_CYCLE),
            policy = OverlapPolicy.DEDUPLICATE,
        )

        assertEquals(listOf(TriggerSource.DEDUPLICATED), result)
    }

    @Test
    fun `sound both emits separate smart and manual events without deduplication`() {
        val result = OverlapResolver.resolve(
            match = matchOf(TriggerSource.SMART_WORKDAY, TriggerSource.MANUAL_CYCLE),
            policy = OverlapPolicy.SOUND_BOTH,
        )

        assertEquals(
            listOf(TriggerSource.SMART_WORKDAY, TriggerSource.MANUAL_CYCLE),
            result,
        )
    }

    @Test
    fun `sound both emits one event when only one rule hits`() {
        val result = OverlapResolver.resolve(
            match = matchOf(TriggerSource.MANUAL_CYCLE),
            policy = OverlapPolicy.SOUND_BOTH,
        )

        assertEquals(listOf(TriggerSource.MANUAL_CYCLE), result)
    }

    @Test
    fun `both policies emit nothing when neither rule hits`() {
        val match = matchOf()

        assertEquals(
            emptyList<TriggerSource>(),
            OverlapResolver.resolve(match, OverlapPolicy.DEDUPLICATE),
        )
        assertEquals(
            emptyList<TriggerSource>(),
            OverlapResolver.resolve(match, OverlapPolicy.SOUND_BOTH),
        )
    }

    private fun matchOf(vararg sources: TriggerSource): RuleMatch {
        return RuleMatch(
            date = date,
            dayInfo = HolidayDayInfo(date, HolidayDayType.WORKDAY, "工作日"),
            sources = sources.toSet(),
        )
    }
}
