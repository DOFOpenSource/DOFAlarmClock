package org.dofopensource.dofalarmclock.alarm.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.dofopensource.dofalarmclock.AppContainer
import org.dofopensource.dofalarmclock.DOFAlarmApplication
import org.dofopensource.dofalarmclock.R
import org.dofopensource.dofalarmclock.alarm.AlarmRingingActivity
import org.dofopensource.dofalarmclock.alarm.CallStateMonitor
import org.dofopensource.dofalarmclock.domain.AlarmItem
import org.dofopensource.dofalarmclock.domain.AlarmSounds
import org.dofopensource.dofalarmclock.domain.CallAction
import org.dofopensource.dofalarmclock.domain.CallDecisionResolver
import org.dofopensource.dofalarmclock.domain.TriggerSource
import java.util.ArrayDeque
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlarmRingingService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val queue = ArrayDeque<RingEvent>()

    private var currentEvent: RingEvent? = null
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var ringTimeout: Runnable? = null
    private var repeatTimeout: Runnable? = null
    private var repeatsRemaining: Int = 0
    private var isInCall = false
    private var pausedForCall = false
    private var fallbackPaused = false
    private val callMonitor by lazy { CallStateMonitor(this) }

    private val appContainer: AppContainer
        get() = (application as DOFAlarmApplication).container

    @Suppress("DEPRECATION")
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel(this)
        ensureForeground(getString(R.string.notification_preparing))
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        callMonitor.start { inCall ->
            mainHandler.post { onCallStateChanged(inCall) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureForeground(getString(R.string.notification_preparing))
        when (intent?.action) {
            ACTION_ENQUEUE -> handleEnqueue(intent)
            ACTION_STOP_CURRENT -> stopCurrent(snooze = false)
            ACTION_SNOOZE_CURRENT -> stopCurrent(snooze = true)
            ACTION_STOP_ALL -> stopAll()
            else -> Unit
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        callMonitor.stop()
        mainHandler.removeCallbacksAndMessages(null)
        stopPlayback()
        queue.clear()
        currentEvent = null
        RingingSession.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleEnqueue(intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return
        val source = runCatching {
            TriggerSource.valueOf(intent.getStringExtra(EXTRA_SOURCE).orEmpty())
        }.getOrDefault(TriggerSource.DEDUPLICATED)
        val snooze = intent.getBooleanExtra(EXTRA_SNOOZE, false)
        val snoozeLabel = intent.getStringExtra(EXTRA_SNOOZE_LABEL)

        serviceScope.launch {
            val alarm = withContext(Dispatchers.IO) {
                appContainer.alarmRepository.getById(alarmId)
            }
            if (alarm == null) {
                if (currentEvent == null && queue.isEmpty()) stopAll()
                return@launch
            }
            val event = RingEvent(
                alarm = alarm.copy(label = alarm.label.ifBlank { snoozeLabel.orEmpty() }),
                source = source,
                snooze = snooze,
            )
            val callInProgress = callMonitor.isInCall || isInCall
            val callAction = CallDecisionResolver.decide(
                callAware = callMonitor.isCallAware,
                inCall = callInProgress,
                policy = alarm.callPolicy,
            )
            if (callAction == CallAction.SKIP) {
                if (currentEvent == null && queue.isEmpty()) finishService()
                return@launch
            }

            queue.addLast(event)
            when {
                currentEvent != null && callAction == CallAction.WAIT_FOR_CALL_END -> {
                    pauseForCallIfNeeded()
                    updateRingingNotification()
                }

                currentEvent != null -> updateRingingNotification()
                callAction == CallAction.WAIT_FOR_CALL_END -> updateWaitingNotification()
                else -> playNext()
            }
        }
    }

    private fun playNext() {
        if (currentEvent != null) return
        val next = queue.pollFirst()
        if (next == null) {
            finishService()
            return
        }

        currentEvent = next
        repeatsRemaining = next.alarm.repeatCount.coerceIn(0, 10)
        pausedForCall = false
        fallbackPaused = false
        val state = next.toUiState(queuedCount = queue.size)
        RingingSession.update(state)
        val notification = buildRingingNotification(next, pausedForCall = false)
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
        startPlayback(next.alarm)
        scheduleTimeout()
    }

    private fun scheduleTimeout() {
        ringTimeout?.let(mainHandler::removeCallbacks)
        val durationMillis = currentEvent?.alarm?.ringDurationMinutes
            ?.coerceIn(1, 30)
            ?.times(60_000L) ?: 5 * 60_000L
        val timeout = Runnable {
            currentEvent?.let { event -> finishOneRingCycle(event) }
        }
        ringTimeout = timeout
        mainHandler.postDelayed(timeout, durationMillis)
    }

    private fun stopCurrent(snooze: Boolean) {
        val event = currentEvent ?: return
        cancelRepeatTimers()
        stopPlayback()
        pausedForCall = false

        if (snooze) {
            val triggerAt = System.currentTimeMillis() + SNOOZE_DURATION_MILLIS
            appContainer.alarmScheduler.scheduleSnooze(
                alarmId = event.alarm.id,
                source = event.source,
                label = event.alarm.label,
                triggerAtMillis = triggerAt,
            )
        }

        currentEvent = null
        if (queue.isNotEmpty()) {
            if (callMonitor.isInCall || isInCall) {
                updateWaitingNotification()
            } else {
                playNext()
            }
        } else {
            finishService()
        }
    }

    private fun stopAll() {
        cancelRepeatTimers()
        stopPlayback()
        queue.clear()
        currentEvent = null
        pausedForCall = false
        finishService()
    }

    private fun finishService() {
        RingingSession.clear()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cancelRepeatTimers() {
        ringTimeout?.let(mainHandler::removeCallbacks)
        ringTimeout = null
        repeatTimeout?.let(mainHandler::removeCallbacks)
        repeatTimeout = null
    }

    private fun finishOneRingCycle(event: RingEvent) {
        if (currentEvent?.alarm?.id != event.alarm.id) return
        ringTimeout = null
        stopPlayback()
        pausedForCall = false
        val remaining = repeatsRemaining
        if (remaining > 0) {
            repeatsRemaining = remaining - 1
            // keep the current event active while waiting for the next reminder cycle
            val intervalMillis = event.alarm.repeatIntervalMinutes
                .coerceIn(1, 60)
                .times(60_000L)
            RingingSession.update(
                RingingUiState(
                    active = true,
                    alarmId = event.alarm.id,
                    label = event.alarm.label,
                    hour = event.alarm.hour,
                    minute = event.alarm.minute,
                    source = event.source,
                    pausedForCall = false,
                    queuedCount = queue.size,
                    repeatsRemaining = repeatsRemaining,
                ),
            )
            repeatTimeout = Runnable {
                repeatTimeout = null
                val active = currentEvent
                if (active?.alarm?.id == event.alarm.id) {
                    if (callMonitor.isInCall || isInCall) {
                        pauseForCallIfNeeded()
                    } else {
                        RingingSession.update(active.toUiState(queuedCount = queue.size, repeatsRemaining = repeatsRemaining))
                        startPlayback(active.alarm)
                        scheduleTimeout()
                        updateRingingNotification()
                    }
                }
            }
            mainHandler.postDelayed(repeatTimeout!!, intervalMillis)
            updateRingingNotification()
        } else {
            stopCurrent(snooze = false)
        }
    }

    private fun startPlayback(alarm: AlarmItem) {
        stopPlayback()
        val preferredUri = resolveSoundUri(alarm.soundUri)
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val uri = preferredUri ?: fallbackUri

        val player = MediaPlayer()
        val started = runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            player.setDataSource(this, uri)
            player.isLooping = true
            player.setVolume(1f, 1f)
            player.prepare()
            player.start()
        }.isSuccess

        if (started) {
            mediaPlayer = player
        } else {
            player.release()
            val ringtoneUri = if (uri == preferredUri) fallbackUri else uri
            fallbackRingtone = RingtoneManager.getRingtone(applicationContext, ringtoneUri)
                ?.also { ringtone ->
                    ringtone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    ringtone.play()
                }
        }

        startVibration(alarm)
    }

    private fun resolveSoundUri(token: String?): Uri? {
        return when {
            token.isNullOrBlank() || token == AlarmSounds.SYSTEM_DEFAULT_ID -> null
            token.startsWith(AlarmSounds.IMPORTED_PREFIX) ->
                token.removePrefix(AlarmSounds.IMPORTED_PREFIX).takeIf(String::isNotBlank)?.let(Uri::parse)
            else -> builtInSoundResId(token)?.let { resId ->
                Uri.parse("android.resource://$packageName/$resId")
            }
        }
    }

    private fun builtInSoundResId(token: String): Int? {
        return when (token) {
            AlarmSounds.DEFAULT_ID -> R.raw.alarm_sunrise_beacon
            "clear_bell" -> R.raw.alarm_clear_bell
            "deep_pulse" -> R.raw.alarm_deep_pulse
            "urgent_tri_tone" -> R.raw.alarm_urgent_tri_tone
            else -> null
        }
    }

    private fun stopPlayback() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
        runCatching { vibrator?.cancel() }
        fallbackPaused = false
    }

    private fun updateRingingNotification() {
        val event = currentEvent ?: return
        val notification = buildRingingNotification(event, pausedForCall)
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    private fun buildRingingNotification(
        event: RingEvent,
        pausedForCall: Boolean,
    ): Notification {
        val fullScreenIntent = fullScreenPendingIntent(event)
        val contentText = when {
            pausedForCall -> getString(R.string.notification_paused_for_call)
            queue.isEmpty() -> {
                getString(R.string.notification_ringing_source, sourceLabel(event.source))
            }

            else -> {
                getString(
                    R.string.notification_ringing_with_queue,
                    sourceLabel(event.source),
                    queue.size,
                )
            }
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(event.alarm.label.ifBlank { formatTime(event.alarm) })
            .setContentText(contentText)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenIntent)
            .setFullScreenIntent(fullScreenIntent, true)
            .setDeleteIntent(servicePendingIntent(ACTION_STOP_ALL, 4))
            .addAction(
                R.drawable.ic_alarm_notification,
                getString(R.string.action_snooze),
                servicePendingIntent(ACTION_SNOOZE_CURRENT, 2),
            )
            .addAction(
                R.drawable.ic_alarm_notification,
                getString(R.string.action_dismiss),
                servicePendingIntent(ACTION_STOP_CURRENT, 3),
            )
            .build()
    }

    private fun pauseForCallIfNeeded() {
        if (currentEvent == null || pausedForCall) return
        ringTimeout?.let(mainHandler::removeCallbacks)
        ringTimeout = null
        repeatTimeout?.let(mainHandler::removeCallbacks)
        repeatTimeout = null
        pausedForCall = true
        runCatching { mediaPlayer?.pause() }
        if (fallbackRingtone != null) {
            fallbackPaused = true
            runCatching { fallbackRingtone?.stop() }
        }
        runCatching { vibrator?.cancel() }
        RingingSession.setPaused(paused = true, queuedCount = queue.size)
        updateRingingNotification()
    }

    private fun resumeAfterCall() {
        val event = currentEvent ?: return
        if (!pausedForCall) return
        pausedForCall = false
        runCatching {
            mediaPlayer?.takeIf { !it.isPlaying }?.start()
        }
        if (fallbackPaused) {
            fallbackPaused = false
            runCatching { fallbackRingtone?.play() }
        }
        startVibration(event.alarm)
        RingingSession.setPaused(paused = false, queuedCount = queue.size)
        updateRingingNotification()
        if (currentEvent?.alarm?.id == event.alarm.id) {
            if (repeatsRemaining > 0) {
                val active = currentEvent ?: return
                RingingSession.update(active.toUiState(queuedCount = queue.size, repeatsRemaining = repeatsRemaining))
            }
        }
        scheduleTimeout()
    }

    private fun onCallStateChanged(inCall: Boolean) {
        isInCall = inCall
        if (inCall) {
            if (currentEvent != null) {
                pauseForCallIfNeeded()
            } else if (queue.isNotEmpty()) {
                updateWaitingNotification()
            }
        } else {
            when {
                currentEvent != null && pausedForCall -> resumeAfterCall()
                currentEvent == null && queue.isNotEmpty() -> playNext()
            }
        }
    }

    private fun updateWaitingNotification() {
        if (currentEvent != null) return
        val count = queue.size
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(getString(R.string.notification_waiting_call_title))
            .setContentText(getString(R.string.notification_waiting_call, count))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(mainActivityPendingIntent())
            .setDeleteIntent(servicePendingIntent(ACTION_STOP_ALL, 4))
            .addAction(
                R.drawable.ic_alarm_notification,
                getString(R.string.action_dismiss_all),
                servicePendingIntent(ACTION_STOP_ALL, 5),
            )
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    private fun startVibration(alarm: AlarmItem) {
        if (!alarm.vibrate) return
        val pattern = longArrayOf(0L, 700L, 500L)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun ensureForeground(text: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(mainActivityPendingIntent())
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun fullScreenPendingIntent(event: RingEvent): PendingIntent {
        val intent = Intent(this, AlarmRingingActivity::class.java)
            .setAction(ACTION_SHOW_RINGING)
            .setData(
                Uri.parse(
                    "dofalarmclock://ringing/${event.alarm.id}/${event.source.name}",
                ),
            )
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
        return PendingIntent.getActivity(
            this,
            requestCode(event, 11),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun mainActivityPendingIntent(): PendingIntent {
        val intent = Intent(this, org.dofopensource.dofalarmclock.MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            this,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun servicePendingIntent(action: String, salt: Int): PendingIntent {
        val intent = Intent(this, AlarmRingingService::class.java)
            .setAction(action)
            .setData(Uri.parse("dofalarmclock://service/$action/$salt"))
        return PendingIntent.getForegroundService(
            this,
            2000 + salt,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun requestCode(event: RingEvent, salt: Int): Int {
        val folded = (event.alarm.id xor (event.alarm.id ushr 32)).toInt()
        return 31 * (folded + event.source.ordinal) + salt
    }

    private fun sourceLabel(source: TriggerSource): String {
        return when (source) {
            TriggerSource.SMART_WORKDAY -> getString(R.string.source_smart_workday)
            TriggerSource.MANUAL_CYCLE -> getString(R.string.source_manual_cycle)
            TriggerSource.DEDUPLICATED -> getString(R.string.source_deduplicated)
        }
    }

    private fun formatTime(alarm: AlarmItem): String {
        return "%02d:%02d".format(alarm.hour, alarm.minute)
    }

    private data class RingEvent(
        val alarm: AlarmItem,
        val source: TriggerSource,
        val snooze: Boolean,
    ) {
        fun toUiState(queuedCount: Int, repeatsRemaining: Int = alarm.repeatCount.coerceIn(0, 10)): RingingUiState {
            return RingingUiState(
                active = true,
                alarmId = alarm.id,
                label = alarm.label,
                hour = alarm.hour,
                minute = alarm.minute,
                source = source,
                pausedForCall = false,
                queuedCount = queuedCount,
                repeatsRemaining = repeatsRemaining,
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "dof_alarm_ringing"
        const val NOTIFICATION_ID = 4101
        const val ACTION_ENQUEUE = "org.dofopensource.dofalarmclock.action.ENQUEUE_ALARM"
        const val ACTION_STOP_CURRENT = "org.dofopensource.dofalarmclock.action.STOP_CURRENT"
        const val ACTION_SNOOZE_CURRENT = "org.dofopensource.dofalarmclock.action.SNOOZE_CURRENT"
        const val ACTION_STOP_ALL = "org.dofopensource.dofalarmclock.action.STOP_ALL"
        private const val ACTION_SHOW_RINGING = "org.dofopensource.dofalarmclock.action.SHOW_RINGING"
        private const val EXTRA_ALARM_ID = "alarm_id"
        private const val EXTRA_SOURCE = "trigger_source"
        private const val EXTRA_SNOOZE = "snooze"
        private const val EXTRA_SNOOZE_LABEL = "snooze_label"
        private const val SNOOZE_DURATION_MILLIS = 5 * 60_000L

        fun start(
            context: Context,
            alarmId: Long,
            source: TriggerSource,
            snooze: Boolean = false,
            label: String = "",
        ) {
            val intent = Intent(context, AlarmRingingService::class.java)
                .setAction(ACTION_ENQUEUE)
                .setData(
                    Uri.parse(
                        "dofalarmclock://enqueue/$alarmId/${source.name}/snooze=$snooze",
                    ),
                )
                .putExtra(EXTRA_ALARM_ID, alarmId)
                .putExtra(EXTRA_SOURCE, source.name)
                .putExtra(EXTRA_SNOOZE, snooze)
                .putExtra(EXTRA_SNOOZE_LABEL, label)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopCurrent(context: Context) {
            startControlService(context, ACTION_STOP_CURRENT)
        }

        fun snoozeCurrent(context: Context) {
            startControlService(context, ACTION_SNOOZE_CURRENT)
        }

        fun stopAll(context: Context) {
            startControlService(context, ACTION_STOP_ALL)
        }

        private fun startControlService(context: Context, action: String) {
            val intent = Intent(context, AlarmRingingService::class.java)
                .setAction(action)
                .setData(Uri.parse("dofalarmclock://control/$action"))
            ContextCompat.startForegroundService(context, intent)
        }

        fun createNotificationChannel(context: Context) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }
}
