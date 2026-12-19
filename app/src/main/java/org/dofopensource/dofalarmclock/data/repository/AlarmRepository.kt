package org.dofopensource.dofalarmclock.data.repository

import org.dofopensource.dofalarmclock.data.local.AlarmDao
import org.dofopensource.dofalarmclock.data.local.AlarmEntity
import org.dofopensource.dofalarmclock.domain.AlarmItem
import org.dofopensource.dofalarmclock.domain.CallPolicy
import org.dofopensource.dofalarmclock.domain.ManualCycle
import org.dofopensource.dofalarmclock.domain.OverlapPolicy
import java.time.DayOfWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AlarmRepository(
    private val alarmDao: AlarmDao,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    val alarms: Flow<List<AlarmItem>> = alarmDao.observeAll().map { entities ->
        entities.map(AlarmMapper::toDomain)
    }

    suspend fun getAll(): List<AlarmItem> = alarmDao.getAll().map(AlarmMapper::toDomain)

    suspend fun getById(id: Long): AlarmItem? = alarmDao.getById(id)?.let(AlarmMapper::toDomain)

    suspend fun save(alarm: AlarmItem): Long {
        val existing = alarmDao.getById(alarm.id)
        val now = nowMillis()
        val entity = AlarmMapper.toEntity(alarm).copy(
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        return alarmDao.upsert(entity)
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) {
        alarmDao.setEnabled(id, enabled, nowMillis())
    }

    suspend fun delete(id: Long) {
        alarmDao.deleteById(id)
    }
}

object AlarmMapper {
    fun toDomain(entity: AlarmEntity): AlarmItem {
        val manualCycle = when (entity.manualMode) {
            ManualMode.MONTHLY.name -> ManualCycle.Monthly(
                parseDaysOfMonth(entity.monthDaysCsv),
            )

            else -> ManualCycle.Weekly(decodeWeekdays(entity.weekDaysMask))
        }
        return AlarmItem(
            id = entity.id,
            label = entity.label,
            hour = entity.hour.coerceIn(0, 23),
            minute = entity.minute.coerceIn(0, 59),
            enabled = entity.enabled,
            smartWorkdayEnabled = entity.smartWorkdayEnabled,
            manualCycleEnabled = entity.manualCycleEnabled,
            manualCycle = manualCycle,
            overlapPolicy = enumValueOrDefault(entity.overlapPolicy, OverlapPolicy.DEDUPLICATE),
            callPolicy = enumValueOrDefault(entity.callPolicy, CallPolicy.DELAY_AFTER_CALL),
            vibrate = entity.vibrate,
            soundUri = entity.soundUri,
        )
    }

    fun toEntity(alarm: AlarmItem): AlarmEntity {
        val monthly = alarm.manualCycle as? ManualCycle.Monthly
        return AlarmEntity(
            id = alarm.id,
            label = alarm.label.trim(),
            hour = alarm.hour.coerceIn(0, 23),
            minute = alarm.minute.coerceIn(0, 59),
            enabled = alarm.enabled,
            smartWorkdayEnabled = alarm.smartWorkdayEnabled,
            manualCycleEnabled = alarm.manualCycleEnabled,
            manualMode = if (monthly != null) ManualMode.MONTHLY.name else ManualMode.WEEKLY.name,
            weekDaysMask = encodeWeekdays(
                (alarm.manualCycle as? ManualCycle.Weekly)?.days.orEmpty(),
            ),
            monthDaysCsv = monthly?.daysOfMonth.orEmpty().sorted().joinToString(","),
            overlapPolicy = alarm.overlapPolicy.name,
            callPolicy = alarm.callPolicy.name,
            vibrate = alarm.vibrate,
            soundUri = alarm.soundUri,
            createdAt = 0L,
            updatedAt = 0L,
        )
    }

    private fun encodeWeekdays(days: Set<DayOfWeek>): Int {
        return days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }
    }

    private fun decodeWeekdays(mask: Int): Set<DayOfWeek> {
        return DayOfWeek.entries.filterTo(linkedSetOf()) { day ->
            mask and (1 shl (day.value - 1)) != 0
        }
    }

    private fun parseDaysOfMonth(csv: String): Set<Int> {
        if (csv.isBlank()) return emptySet()
        return csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..31 }
            .toSet()
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(
        value: String,
        default: T,
    ): T = enumValues<T>().firstOrNull { it.name == value } ?: default

    private enum class ManualMode {
        WEEKLY,
        MONTHLY,
    }
}
