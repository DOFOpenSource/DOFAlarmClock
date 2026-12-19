package org.dofopensource.dofalarmclock.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.dofopensource.dofalarmclock.MainActivity
import org.dofopensource.dofalarmclock.data.repository.AlarmRepository
import org.dofopensource.dofalarmclock.data.repository.HolidayRepository
import org.dofopensource.dofalarmclock.domain.AlarmItem
import org.dofopensource.dofalarmclock.domain.HolidayCalendar
import org.dofopensource.dofalarmclock.domain.NextTriggerCalculator
import org.dofopensource.dofalarmclock.domain.TriggerOccurrence
import org.dofopensource.dofalarmclock.domain.TriggerSource
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AlarmScheduler(
    context: Context,
    private val alarmRepository: AlarmRepository,
    private val holidayRepository: HolidayRepository,
    private val calculator: NextTriggerCalculator = NextTriggerCalculator(),
    private val now: () -> LocalDateTime = { LocalDateTime.now() },
) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    suspend fun scheduleAlarm(alarm: AlarmItem) = withContext(Dispatchers.IO) {
        val calendar = holidayRepository.calendar()
        scheduleInternal(alarm, calendar)
    }

    suspend fun rescheduleAlarm(alarmId: Long) = withContext(Dispatchers.IO) {
        val alarm = alarmRepository.getById(alarmId)
        if (alarm == null || !alarm.enabled) {
            cancel(alarmId)
            return@withContext
        }
        val calendar = holidayRepository.calendar()
        scheduleInternal(alarm, calendar)
    }

    suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
        val calendar = holidayRepository.calendar()
        val alarms = alarmRepository.getAll()
        alarms.forEach { alarm -> scheduleInternal(alarm, calendar) }
    }

    suspend fun rescheduleAfterTrigger(
        alarmId: Long,
        firedSource: TriggerSource,
    ) = withContext(Dispatchers.IO) {
        val alarm = alarmRepository.getById(alarmId)
        if (alarm == null || !alarm.enabled) {
            cancelSource(alarmId, firedSource)
            return@withContext
        }
        val calendar = holidayRepository.calendar()
        val nextOccurrence = calculator.nextOccurrences(
            alarm = alarm,
            fromExclusive = now(),
            holidayProvider = calendar,
        ).firstOrNull { occurrence -> occurrence.source == firedSource }
        cancelSource(alarmId, firedSource)
        if (nextOccurrence != null) {
            registerOccurrence(alarmId, nextOccurrence)
        }
    }

    suspend fun cancelAlarm(alarmId: Long) = withContext(Dispatchers.IO) {
        cancel(alarmId)
    }

    fun scheduleSnooze(
        alarmId: Long,
        source: TriggerSource,
        label: String,
        triggerAtMillis: Long,
    ) {
        val operation = snoozePendingIntent(
            alarmId = alarmId,
            source = source,
            triggerAtMillis = triggerAtMillis,
            label = label,
        )
        registerAlarmClock(
            triggerAtMillis = triggerAtMillis,
            operation = operation,
            showIntent = showAlarmPendingIntent(alarmId),
        )
    }

    private fun scheduleInternal(
        alarm: AlarmItem,
        calendar: HolidayCalendar,
    ) {
        cancel(alarm.id)
        if (!alarm.enabled) return

        val occurrences = calculator.nextOccurrences(
            alarm = alarm,
            fromExclusive = now(),
            holidayProvider = calendar,
        )
        val zoneId = ZoneId.systemDefault()
        occurrences.forEach { occurrence ->
            registerOccurrence(alarm.id, occurrence, zoneId)
        }
    }

    private fun registerOccurrence(
        alarmId: Long,
        occurrence: TriggerOccurrence,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        val triggerAtMillis = occurrence.triggerAt
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val operation = triggerPendingIntent(
            alarmId = alarmId,
            source = occurrence.source,
            snooze = false,
        )
        registerAlarmClock(
            triggerAtMillis = triggerAtMillis,
            operation = operation,
            showIntent = showAlarmPendingIntent(alarmId),
        )
    }

    private fun registerAlarmClock(
        triggerAtMillis: Long,
        operation: PendingIntent,
        showIntent: PendingIntent,
    ) {
        val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        try {
            alarmManager.setAlarmClock(clockInfo, operation)
        } catch (_: SecurityException) {
            // Some OEM builds restrict exact alarms even with targetSdk 29.
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operation,
            )
        }
    }

    private fun cancel(alarmId: Long) {
        TriggerSource.entries.forEach { source ->
            cancelSource(alarmId, source)
        }
    }

    private fun cancelSource(alarmId: Long, source: TriggerSource) {
        val triggerPendingIntent = PendingIntent.getBroadcast(
            appContext,
            triggerRequestCode(alarmId, source),
            triggerIntent(alarmId, source, snooze = false),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (triggerPendingIntent != null) {
            alarmManager.cancel(triggerPendingIntent)
            triggerPendingIntent.cancel()
        }

        val snoozePendingIntent = PendingIntent.getBroadcast(
            appContext,
            snoozeRequestCode(alarmId, source),
            snoozeIntent(alarmId, source, label = ""),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (snoozePendingIntent != null) {
            alarmManager.cancel(snoozePendingIntent)
            snoozePendingIntent.cancel()
        }
    }

    private fun triggerPendingIntent(
        alarmId: Long,
        source: TriggerSource,
        snooze: Boolean,
    ): PendingIntent {
        return PendingIntent.getBroadcast(
            appContext,
            triggerRequestCode(alarmId, source),
            triggerIntent(alarmId, source, snooze),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun snoozePendingIntent(
        alarmId: Long,
        source: TriggerSource,
        triggerAtMillis: Long,
        label: String,
    ): PendingIntent {
        return PendingIntent.getBroadcast(
            appContext,
            snoozeRequestCode(alarmId, source),
            snoozeIntent(alarmId, source, label),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun snoozeIntent(
        alarmId: Long,
        source: TriggerSource,
        label: String,
    ): Intent {
        return triggerIntent(alarmId, source, snooze = true)
            .setData(Uri.parse("dofalarmclock://snooze/$alarmId/${source.name}"))
            .putExtra(AlarmTriggerReceiver.EXTRA_SNOOZE_LABEL, label)
    }

    private fun triggerIntent(
        alarmId: Long,
        source: TriggerSource,
        snooze: Boolean,
    ): Intent {
        return Intent(appContext, AlarmTriggerReceiver::class.java)
            .setAction(AlarmTriggerReceiver.ACTION_TRIGGER)
            .setData(
                Uri.parse(
                    "dofalarmclock://alarm/$alarmId/${source.name}/snooze=$snooze",
                ),
            )
            .putExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, alarmId)
            .putExtra(AlarmTriggerReceiver.EXTRA_SOURCE, source.name)
            .putExtra(AlarmTriggerReceiver.EXTRA_SNOOZE, snooze)
    }

    private fun showAlarmPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java)
            .setAction(ACTION_SHOW_ALARM)
            .setData(Uri.parse("dofalarmclock://show/$alarmId"))
            .putExtra(MainActivity.EXTRA_EDIT_ALARM_ID, alarmId)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            appContext,
            encodeRequestCode(alarmId, TriggerSource.DEDUPLICATED, 7),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun triggerRequestCode(alarmId: Long, source: TriggerSource): Int {
        return encodeRequestCode(alarmId, source, 0)
    }

    private fun snoozeRequestCode(alarmId: Long, source: TriggerSource): Int {
        return encodeRequestCode(alarmId, source, 19)
    }

    private fun encodeRequestCode(
        alarmId: Long,
        source: TriggerSource,
        salt: Int,
    ): Int {
        val foldedId = (alarmId xor (alarmId ushr 32)).toInt()
        return 31 * (31 * foldedId + source.ordinal) + salt
    }

    private companion object {
        const val ACTION_SHOW_ALARM = "org.dofopensource.dofalarmclock.action.SHOW_ALARM"
    }
}
