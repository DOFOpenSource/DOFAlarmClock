package org.dofopensource.dofalarmclock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import org.dofopensource.dofalarmclock.domain.AlarmItem
import org.dofopensource.dofalarmclock.domain.CallPolicy
import org.dofopensource.dofalarmclock.domain.ManualCycle
import org.dofopensource.dofalarmclock.domain.OverlapPolicy

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun AlarmEditorScreen(
    state: AlarmEditorState,
    phonePermissionGranted: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onUpdateDraft: ((AlarmItem) -> AlarmItem) -> Unit,
    onSave: () -> Unit,
) {
    val draft = state.draft
    val timeState = rememberTimePickerState(
        initialHour = draft.hour,
        initialMinute = draft.minute,
        is24Hour = true,
    )

    LaunchedEffect(timeState.hour, timeState.minute) {
        if (timeState.hour != draft.hour || timeState.minute != draft.minute) {
            onUpdateDraft { it.copy(hour = timeState.hour, minute = timeState.minute) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isNew) "新建闹钟" else "编辑闹钟",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !state.saving,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 6.dp,
            ) {
                Button(
                    onClick = onSave,
                    enabled = !state.saving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(64.dp),
                    shape = RoundedCornerShape(32.dp),
                ) {
                    if (state.saving) {
                        LoadingIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.saving) "正在保存…" else "保存闹钟",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SectionCard(title = "时间与标签") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        TimeInput(state = timeState)
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = draft.label,
                        onValueChange = { value ->
                            onUpdateDraft { it.copy(label = value.take(40)) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("闹钟标签（可选）") },
                        placeholder = { Text("例如：上班、吃药、周末跑步") },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                    )
                }
            }

            item {
                SectionCard(title = "触发规则（可同时启用）") {
                    ToggleSettingRow(
                        title = "智能法定工作日",
                        description = "普通工作日与调休补班日响铃；周末、法定节假日不响。",
                        checked = draft.smartWorkdayEnabled,
                        onCheckedChange = { checked ->
                            onUpdateDraft { it.copy(smartWorkdayEnabled = checked) }
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    ToggleSettingRow(
                        title = "手动循环",
                        description = "按每周指定星期几，或每月指定日期独立循环。",
                        checked = draft.manualCycleEnabled,
                        onCheckedChange = { checked ->
                            onUpdateDraft { it.copy(manualCycleEnabled = checked) }
                        },
                    )

                    if (draft.manualCycleEnabled) {
                        Spacer(Modifier.height(14.dp))
                        ManualCycleEditor(
                            cycle = draft.manualCycle,
                            onCycleChange = { cycle ->
                                onUpdateDraft { it.copy(manualCycle = cycle) }
                            },
                        )
                    }
                }
            }

            item {
                SectionCard(title = "重叠策略") {
                    Text(
                        text = "当智能工作日与手动循环在同一天同时命中时，决定响铃方式。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = draft.overlapPolicy == OverlapPolicy.DEDUPLICATE,
                            onClick = {
                                onUpdateDraft {
                                    it.copy(overlapPolicy = OverlapPolicy.DEDUPLICATE)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) {
                            Text("去重一次")
                        }
                        SegmentedButton(
                            selected = draft.overlapPolicy == OverlapPolicy.SOUND_BOTH,
                            onClick = {
                                onUpdateDraft {
                                    it.copy(overlapPolicy = OverlapPolicy.SOUND_BOTH)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) {
                            Text("按来源各响")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (draft.overlapPolicy == OverlapPolicy.DEDUPLICATE) {
                            "任意一条命中即响一次；两条同时命中只生成一个响铃事件。"
                        } else {
                            "两条规则同时命中时不去重，按来源分别触发，并在队列中依次响铃。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SectionCard(title = "通话联动") {
                    if (!phonePermissionGranted) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "尚未授权电话状态：应用会降级为不感知通话，闹钟照常响。可在主页授权。",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = draft.callPolicy == CallPolicy.DELAY_AFTER_CALL,
                            onClick = {
                                onUpdateDraft {
                                    it.copy(callPolicy = CallPolicy.DELAY_AFTER_CALL)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) {
                            Text("通话后响")
                        }
                        SegmentedButton(
                            selected = draft.callPolicy == CallPolicy.SILENT_SKIP,
                            onClick = {
                                onUpdateDraft {
                                    it.copy(callPolicy = CallPolicy.SILENT_SKIP)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) {
                            Text("静默跳过")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (draft.callPolicy == CallPolicy.DELAY_AFTER_CALL) {
                            "触发时正在通话：等待通话结束后再响；响铃中来电或去电会暂停，通话结束后自动恢复。"
                        } else {
                            "触发时正在通话：本次静默跳过；若响铃中进入通话，仍会暂停并在通话结束后恢复当前响铃。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SectionCard(title = "响铃行为") {
                    ToggleSettingRow(
                        title = "响铃时振动",
                        description = "使用系统振动器按间歇节奏振动；音频使用 USAGE_ALARM 音频流。",
                        checked = draft.vibrate,
                        onCheckedChange = { checked ->
                            onUpdateDraft { it.copy(vibrate = checked) }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    Text(
                        text = "声音：系统默认闹钟铃声。单个触发最多响铃 60 秒；多个闹钟或 SOUND_BOTH 来源同时到达时，使用单一播放器按队列依次响铃，不混音。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (state.validationMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Text(
                            text = state.validationMessage,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ManualCycleEditor(
    cycle: ManualCycle,
    onCycleChange: (ManualCycle) -> Unit,
) {
    val monthly = cycle is ManualCycle.Monthly
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !monthly,
            onClick = {
                if (cycle !is ManualCycle.Weekly) {
                    onCycleChange(
                        ManualCycle.Weekly(
                            setOf(
                                DayOfWeek.MONDAY,
                                DayOfWeek.TUESDAY,
                                DayOfWeek.WEDNESDAY,
                                DayOfWeek.THURSDAY,
                                DayOfWeek.FRIDAY,
                            ),
                        ),
                    )
                }
            },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) {
            Text("每周")
        }
        SegmentedButton(
            selected = monthly,
            onClick = {
                if (cycle !is ManualCycle.Monthly) {
                    onCycleChange(ManualCycle.Monthly(setOf(1)))
                }
            },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) {
            Text("每月")
        }
    }

    Spacer(Modifier.height(12.dp))
    when (cycle) {
        is ManualCycle.Weekly -> {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DayOfWeek.entries.forEach { day ->
                    ToggleButton(
                        checked = day in cycle.days,
                        onCheckedChange = { checked ->
                            val updated = cycle.days.toMutableSet().apply {
                                if (checked) add(day) else remove(day)
                            }
                            onCycleChange(ManualCycle.Weekly(updated))
                        },
                    ) {
                        Text(dayLabel(day))
                    }
                }
            }
        }

        is ManualCycle.Monthly -> {
            FlowRow(
                maxItemsInEachRow = 7,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (1..31).forEach { day ->
                    FilterChip(
                        selected = day in cycle.daysOfMonth,
                        onClick = {
                            val updated = cycle.daysOfMonth.toMutableSet().apply {
                                if (day in this) remove(day) else add(day)
                            }
                            onCycleChange(ManualCycle.Monthly(updated))
                        },
                        label = { Text(day.toString()) },
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = if (monthly) {
            "选择 1–31 日；若当月没有所选日期，则该日不会触发。"
        } else {
            "可同时选择多个星期；未选择任何一天时无法保存。"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun dayLabel(day: DayOfWeek): String {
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
