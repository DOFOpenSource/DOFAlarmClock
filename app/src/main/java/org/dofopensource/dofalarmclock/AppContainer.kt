package org.dofopensource.dofalarmclock

import android.content.Context
import org.dofopensource.dofalarmclock.alarm.AlarmMaintenanceScheduler
import org.dofopensource.dofalarmclock.alarm.AlarmScheduler
import org.dofopensource.dofalarmclock.data.local.AlarmDatabase
import org.dofopensource.dofalarmclock.data.repository.AlarmRepository
import org.dofopensource.dofalarmclock.data.repository.AssetHolidayOfflineSource
import org.dofopensource.dofalarmclock.data.repository.HolidayRepository
import org.dofopensource.dofalarmclock.data.repository.HttpHolidayRemoteSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AlarmDatabase.getInstance(appContext)
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val alarmRepository = AlarmRepository(database.alarmDao(), database.importedSoundDao())
    val holidayRepository = HolidayRepository(
        holidayDao = database.holidayDao(),
        offlineSource = AssetHolidayOfflineSource(appContext),
        remoteSource = HttpHolidayRemoteSource(),
    )
    val alarmScheduler = AlarmScheduler(
        context = appContext,
        alarmRepository = alarmRepository,
        holidayRepository = holidayRepository,
    )

    fun initialize() {
        AlarmMaintenanceScheduler.schedule(appContext)
        applicationScope.launch {
            holidayRepository.ensureSeeded()
            alarmScheduler.rescheduleAll()
        }
    }
}
