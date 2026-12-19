package org.dofopensource.dofalarmclock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.dofopensource.dofalarmclock.DOFAlarmApplication
import org.dofopensource.dofalarmclock.alarm.service.AlarmRingingService
import org.dofopensource.dofalarmclock.domain.TriggerSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER) return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return
        val source = runCatching {
            TriggerSource.valueOf(intent.getStringExtra(EXTRA_SOURCE).orEmpty())
        }.getOrDefault(TriggerSource.DEDUPLICATED)
        val snooze = intent.getBooleanExtra(EXTRA_SNOOZE, false)
        val snoozeLabel = intent.getStringExtra(EXTRA_SNOOZE_LABEL).orEmpty()

        AlarmRingingService.start(
            context = context,
            alarmId = alarmId,
            source = source,
            snooze = snooze,
            label = snoozeLabel,
        )

        if (!snooze) {
            val pendingResult = goAsync()
            val app = context.applicationContext as DOFAlarmApplication
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    app.container.alarmScheduler.rescheduleAfterTrigger(alarmId, source)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "org.dofopensource.dofalarmclock.action.TRIGGER_ALARM"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_SOURCE = "trigger_source"
        const val EXTRA_SNOOZE = "snooze"
        const val EXTRA_SNOOZE_LABEL = "snooze_label"
    }
}

class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in SUPPORTED_ACTIONS) return
        val pendingResult = goAsync()
        val app = context.applicationContext as DOFAlarmApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.container.alarmScheduler.rescheduleAll()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
