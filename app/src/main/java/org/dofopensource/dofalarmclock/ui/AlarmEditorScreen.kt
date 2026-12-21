package org.dofopensource.dofalarmclock.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.util.Locale
import org.dofopensource.dofalarmclock.data.local.ImportedSoundEntity
import org.dofopensource.dofalarmclock.domain.AlarmItem
import org.dofopensource.dofalarmclock.domain.AlarmSounds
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
    importedSounds: List<ImportedSoundEntity>,
    onImportSound: (Uri) -> Unit,
    onRemoveImportedSound: (String) -> Unit,
) {
    val draft = state.draft
    val importSoundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportSound(uri)
    }
    var showTimePicker by remember { mutableStateOf(false) }
    if (showTimePicker) {
        // Time picker is created inside the dialog so the editor always opens at the current draft time.
        val timeState = rememberTimePickerState(
            initialHour = draft.hour,
            initialMinute = draft.minute,
            is24Hour = true,
        )
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                Button(onClick = {
                    onUpdateDraft { it.copy(hour = timeState.hour, minute = timeState.minute) }
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showTimePicker = false }) { Text("取消") }
            },
            title = { Text("选择时间") },
        ) {
            TimePicker(state = timeState)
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
                SectionCard(title = "时间") {
                    Surface(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%02d:%02d", draft.hour, draft.minute),
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "点击选择时间",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = draft.label,
                        onValueChange = { value ->
                            onUpdateDraft { it.copy(label = value.take(40)) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("闹钟名称") },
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
                        description = "响铃期间按间歇节奏振动。",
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
                        text = "铃声",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    SoundChoiceList(
                        selectedSound = draft.soundUri,
                        importedSounds = importedSounds,
                        onSelect = { token ->
                            onUpdateDraft { it.copy(soundUri = token) }
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = { importSoundLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("导入音频文件")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "导入铃声只保存文件引用；在列表中向左滑动可移除记录，原文件不会被删除。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (importedSounds.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "导入的铃声",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        ImportedSoundList(
                            importedSounds = importedSounds,
                            selectedSound = draft.soundUri,
                            onSelect = { token ->
                                onUpdateDraft { it.copy(soundUri = token) }
                            },
                            onRemove = onRemoveImportedSound,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    NumberChoiceRow(
                        title = "响铃时长",
                        valueText = "${draft.ringDurationMinutes} 分钟",
                        options = listOf(1, 3, 5, 10, 15, 30),
                        selected = draft.ringDurationMinutes,
                        optionLabel = { "${it} 分钟" },
                        onSelect = { value -> onUpdateDraft { it.copy(ringDurationMinutes = value) } },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp))
                    NumberChoiceRow(
                        title = "再响次数",
                        valueText = "${draft.repeatCount} 次",
                        options = listOf(0, 1, 2, 3, 5, 10),
                        selected = draft.repeatCount,
                        optionLabel = { "${it} 次" },
                        onSelect = { value -> onUpdateDraft { it.copy(repeatCount = value) } },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp))
                    NumberChoiceRow(
                        title = "再响间隔",
                        valueText = "${draft.repeatIntervalMinutes} 分钟",
                        options = listOf(1, 3, 5, 10, 15, 30),
                        selected = draft.repeatIntervalMinutes,
                        optionLabel = { "${it} 分钟" },
                        onSelect = { value -> onUpdateDraft { it.copy(repeatIntervalMinutes = value) } },
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "每次响铃持续设定时长；结束间隔后再次响起，最多再响设定次数。",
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

@Composable
private fun SoundChoiceList(
    selectedSound: String?,
    importedSounds: List<ImportedSoundEntity>,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SoundChoiceRow(
            title = "系统默认闹钟",
            description = "使用系统设置的默认闹钟声音",
            selected = selectedSound.isNullOrBlank() || selectedSound == AlarmSounds.SYSTEM_DEFAULT_ID,
            onClick = { onSelect(AlarmSounds.SYSTEM_DEFAULT_ID) },
        )
        AlarmSounds.builtIn.forEach { option ->
            SoundChoiceRow(
                title = option.title,
                description = option.description,
                selected = selectedSound == option.id,
                onClick = { onSelect(option.id) },
            )
        }
        importedSounds.forEach { sound ->
            val token = AlarmSounds.IMPORTED_PREFIX + sound.uri
            if (selectedSound != token) {
                SoundChoiceRow(
                    title = sound.displayName,
                    description = "已导入音频",
                    selected = false,
                    onClick = { onSelect(token) },
                )
            }
        }
    }
}

@Composable
private fun SoundChoiceRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = "已选择")
            }
        }
    }
}

@Composable
private fun ImportedSoundList(
    importedSounds: List<ImportedSoundEntity>,
    selectedSound: String?,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        importedSounds.forEach { sound ->
            val token = AlarmSounds.IMPORTED_PREFIX + sound.uri
            val dismissState = rememberSwipeToDismissBoxState()
            SwipeToDismissBox(
                state = dismissState,
                enableDismissFromStartToEnd = false,
                enableDismissFromEndToStart = true,
                onDismiss = { value ->
                    if (value == SwipeToDismissBoxValue.EndToStart) {
                        onRemove(sound.uri)
                    }
                },
                backgroundContent = {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "从列表移除",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                },
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(token) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selectedSound == token) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sound.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "向左滑动可移除记录，原文件不会删除",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selectedSound == token) {
                            Icon(Icons.Rounded.Check, contentDescription = "已选择")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NumberChoiceRow(
    title: String,
    valueText: String,
    options: List<Int>,
    selected: Int,
    optionLabel: (Int) -> String,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(optionLabel(option)) },
                )
            }
        }
    }
}