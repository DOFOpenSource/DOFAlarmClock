package org.dofopensource.dofalarmclock.alarm

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.dofopensource.dofalarmclock.DOFAlarmApplication
import java.util.concurrent.TimeUnit

class DailyRescheduleWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val app = applicationContext as DOFAlarmApplication
            app.container.alarmScheduler.rescheduleAll()
        }.fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() },
        )
    }
}

class HolidayRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val app = applicationContext as DOFAlarmApplication
            app.container.holidayRepository.refresh()
            app.container.alarmScheduler.rescheduleAll()
        }.fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() },
        )
    }
}

object AlarmMaintenanceScheduler {
    private const val DAILY_RESCHEDULE_WORK = "dof_daily_reschedule"
    private const val HOLIDAY_REFRESH_WORK = "dof_holiday_refresh"

    fun schedule(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val rescheduleRequest = PeriodicWorkRequestBuilder<DailyRescheduleWorker>(
            24,
            TimeUnit.HOURS,
        ).build()
        val holidayRequest = PeriodicWorkRequestBuilder<HolidayRefreshWorker>(
            24,
            TimeUnit.HOURS,
        ).build()

        workManager.enqueueUniquePeriodicWork(
            DAILY_RESCHEDULE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            rescheduleRequest,
        )
        workManager.enqueueUniquePeriodicWork(
            HOLIDAY_REFRESH_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            holidayRequest,
        )
    }
}
