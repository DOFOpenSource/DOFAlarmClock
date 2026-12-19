package org.dofopensource.dofalarmclock

import android.app.Application
import org.dofopensource.dofalarmclock.alarm.service.AlarmRingingService

class DOFAlarmApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        AlarmRingingService.createNotificationChannel(this)
        container = AppContainer(this)
        container.initialize()
    }
}
