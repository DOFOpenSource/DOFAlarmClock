package org.dofopensource.dofalarmclock.alarm

import android.os.Build
import android.os.Bundle
import android.app.KeyguardManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dofopensource.dofalarmclock.alarm.service.AlarmRingingService
import org.dofopensource.dofalarmclock.alarm.service.RingingSession
import org.dofopensource.dofalarmclock.domain.TriggerSource
import java.util.Locale

class AlarmRingingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreen()
        setContent {
            val ringingTheme = darkColorScheme(
                primary = Color(0xFFA8D5FF),
                secondary = Color(0xFFFFD27D),
                background = Color(0xFF101418),
                surface = Color(0xFF171D23),
                onPrimary = Color(0xFF06243A),
                onBackground = Color(0xFFE8F0F7),
                onSurface = Color(0xFFE8F0F7),
            )
            MaterialTheme(colorScheme = ringingTheme) {
                val state by RingingSession.state.collectAsStateWithLifecycle()
                var hasSeenActive by remember { mutableStateOf(state.active) }
                LaunchedEffect(state.active) {
                    if (state.active) {
                        hasSeenActive = true
                    } else if (hasSeenActive) {
                        finish()
                    }
                }
                RingingScreen(
                    label = state.label,
                    hour = state.hour,
                    minute = state.minute,
                    source = state.source,
                    queuedCount = state.queuedCount,
                    pausedForCall = state.pausedForCall,
                    active = state.active,
                    onSnooze = { AlarmRingingService.snoozeCurrent(this) },
                    onDismiss = { AlarmRingingService.stopCurrent(this) },
                    onStopAll = { AlarmRingingService.stopAll(this) },
                )
            }
        }
    }

    private fun configureLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            getSystemService(KeyguardManager::class.java)
                .requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
            )
        }
    }
}

@Composable
private fun RingingScreen(
    label: String,
    hour: Int,
    minute: Int,
    source: TriggerSource?,
    queuedCount: Int,
    pausedForCall: Boolean,
    active: Boolean,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    onStopAll: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(72.dp),
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (active) {
                        String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
                    } else {
                        "正在准备…"
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = label.ifBlank { "DOFAlarmClock" },
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = sourceLabel(source),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    fontSize = 16.sp,
                )
                if (pausedForCall) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "通话中，响铃已暂停，通话结束后自动恢复",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
                if (queuedCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "后续还有 $queuedCount 个触发，将依次响铃",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null)
                    Spacer(Modifier.size(10.dp))
                    Text("关闭当前闹钟", fontSize = 18.sp)
                }
                FilledTonalButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null)
                    Spacer(Modifier.size(10.dp))
                    Text("稍后 5 分钟", fontSize = 17.sp)
                }
                if (queuedCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        FilledTonalButton(
                            onClick = onStopAll,
                            shape = MaterialTheme.shapes.extraLarge,
                        ) {
                            Text("关闭全部")
                        }
                    }
                }
            }
        }
    }
}

private fun sourceLabel(source: TriggerSource?): String {
    return when (source) {
        TriggerSource.SMART_WORKDAY -> "智能法定工作日"
        TriggerSource.MANUAL_CYCLE -> "手动循环"
        TriggerSource.DEDUPLICATED -> "双规则命中（已去重）"
        null -> ""
    }
}
