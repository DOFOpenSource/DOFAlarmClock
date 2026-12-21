package org.dofopensource.dofalarmclock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.dofopensource.dofalarmclock.domain.AlarmItem
import org.dofopensource.dofalarmclock.domain.AlarmSounds
import org.dofopensource.dofalarmclock.domain.CallPolicy
import org.dofopensource.dofalarmclock.domain.HolidayCalendar
import org.dofopensource.dofalarmclock.domain.ManualCycle
import org.dofopensource.dofalarmclock.domain.NextTriggerCalculator
import org.dofopensource.dofalarmclock.domain.OverlapPolicy
import org.dofopensource.dofalarmclock.domain.TriggerSource
import java.time.DayOfWeek

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun AlarmListScreen(
    alarms: List<AlarmItem>,
    calendar: HolidayCalendar,
    systemGuide: SystemGuideState,
    snackbarHostState: SnackbarHostState,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onDeleteAlarm: (AlarmItem) -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    isEditorOpen: Boolean = false,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "DOFAlarmClock",
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        Text(
                            text = "工作日 · 循环 · 通话联动",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !isEditorOpen,
                enter = scaleIn(spring(dampingRatio = 0.72f, stiffness = 520f)) + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                MediumFloatingActionButton(
                    onClick = onCreateAlarm,
                    shape = RoundedCornerShape(22.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "新建闹钟",
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 8.dp,
                end = 20.dp,
                bottom = 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HeroCard()
            }

            if (!systemGuide.phonePermissionGranted || systemGuide.showBatteryGuide) {
                item {
                    SetupGuideCard(
                        state = systemGuide,
                        onRequestPhonePermission = onRequestPhonePermission,
                        onRequestBatteryOptimization = onRequestBatteryOptimization,
                    )
                }
            }

            if (alarms.isEmpty()) {
                item {
                    EmptyAlarmCard(onCreateAlarm)
                }
            } else {
                items(
                    items = alarms,
                    key = AlarmItem::id,
                ) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        calendar = calendar,
                        onEdit = { onEditAlarm(alarm) },
                        onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                        onDelete = { onDeleteAlarm(alarm) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroCard() {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(36.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(38.dp),
                )
            }
            Spacer(Modifier.width(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "把规则交给闹钟",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "自动区分工作日、周末、法定节假日与调休补班日，多个闹钟按顺序响铃。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                )
                Text(
                    text = "内置 2025–2026 节假日与调休补班数据",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun SetupGuideCard(
    state: SystemGuideState,
    onRequestPhonePermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    isEditorOpen: Boolean = false,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "运行建议",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            GuideRow(
                icon = if (state.phonePermissionGranted) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.Call
                },
                iconTint = if (state.phonePermissionGranted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary
                },
                title = if (state.phonePermissionGranted) {
                    "通话联动已启用"
                } else {
                    "电话状态未授权"
                },
                description = if (state.phonePermissionGranted) {
                    "通话中可按每个闹钟的延迟或跳过策略处理，响铃中通话会暂停并在结束后恢复。"
                } else {
                    "拒绝权限不会影响闹钟：应用会降级为不感知通话，闹钟照常响。"
                },
                action = if (state.phonePermissionGranted) {
                    null
                } else {
                    {
                        FilledTonalButton(
                            onClick = onRequestPhonePermission,
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Text("授权电话状态")
                        }
                    }
                },
            )

            if (state.showBatteryGuide) {
                GuideRow(
                    icon = Icons.Rounded.BatteryStd,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    title = "Android 10+ 电池优化",
                    description = "建议加入电池优化白名单，减少系统延迟；此引导不阻断创建闹钟。",
                    action = {
                        FilledTonalButton(
                            onClick = onRequestBatteryOptimization,
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Text("去设置")
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun GuideRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    action: (@Composable () -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                action()
            }
        }
    }
}

@Composable
private fun EmptyAlarmCard(onCreateAlarm: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp),
            )
            Text(
                text = "还没有闹钟",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "创建一个独立配置的闹钟，可同时启用智能法定工作日与手动循环。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = onCreateAlarm,
                shape = RoundedCornerShape(24.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("创建第一个闹钟")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmCard(
    alarm: AlarmItem,
    calendar: HolidayCalendar,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val nextOccurrence = remember(alarm, calendar) {
        if (!alarm.enabled) {
            null
        } else {
            NextTriggerCalculator().nextOccurrences(
                alarm = alarm,
                fromExclusive = LocalDateTime.now(),
                holidayProvider = calendar,
            ).firstOrNull()
        }
    }

    ElevatedCard(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (alarm.enabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .animateContentSize(spring(dampingRatio = 0.76f, stiffness = 420f)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatTime(alarm.hour, alarm.minute),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text(
                        text = alarm.label.ifBlank { "未命名闹钟" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = onToggle,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (alarm.smartWorkdayEnabled) {
                    SummaryPill("智能法定工作日")
                }
                if (alarm.manualCycleEnabled) {
                    SummaryPill(manualCycleSummary(alarm.manualCycle))
                }
                SummaryPill(overlapSummary(alarm.overlapPolicy))
                SummaryPill(callSummary(alarm.callPolicy))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nextTriggerText(alarm, nextOccurrence),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (alarm.vibrate) {
                        Text(
                            text = "响铃时振动 · " + AlarmSounds.titleFor(alarm.soundUri),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "编辑闹钟",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "删除闹钟",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun manualCycleSummary(cycle: ManualCycle): String {
    return when (cycle) {
        is ManualCycle.Weekly -> {
            if (cycle.days.isEmpty()) {
                "每周未选择"
            } else {
                "每周 " + cycle.days
                    .sortedBy { it.value }
                    .joinToString("、") { weekdayShortName(it) }
            }
        }

        is ManualCycle.Monthly -> {
            if (cycle.daysOfMonth.isEmpty()) {
                "每月未选择"
            } else {
                "每月 " + cycle.daysOfMonth.sorted().joinToString("、") + " 日"
            }
        }
    }
}

private fun overlapSummary(policy: OverlapPolicy): String {
    return when (policy) {
        OverlapPolicy.DEDUPLICATE -> "重叠去重一次"
        OverlapPolicy.SOUND_BOTH -> "重叠按来源各响"
    }
}

private fun callSummary(policy: CallPolicy): String {
    return when (policy) {
        CallPolicy.DELAY_AFTER_CALL -> "通话后延迟响"
        CallPolicy.SILENT_SKIP -> "通话中静默跳过"
    }
}

private fun nextTriggerText(
    alarm: AlarmItem,
    occurrence: org.dofopensource.dofalarmclock.domain.TriggerOccurrence?,
): String {
    if (!alarm.enabled) return "已停用"
    if (occurrence == null) return "当前规则不会触发"
    val formatted = occurrence.triggerAt.format(
        DateTimeFormatter.ofPattern("M月d日 HH:mm", Locale.CHINA),
    )
    val source = when (occurrence.source) {
        TriggerSource.SMART_WORKDAY -> "智能工作日"
        TriggerSource.MANUAL_CYCLE -> "手动循环"
        TriggerSource.DEDUPLICATED -> "规则命中"
    }
    return "下次：$formatted · $source"
}

private fun formatTime(hour: Int, minute: Int): String {
    return String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
}

private fun weekdayShortName(day: DayOfWeek): String {
    return when (day) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }
}
