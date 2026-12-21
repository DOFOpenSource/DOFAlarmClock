package org.dofopensource.dofalarmclock.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dofopensource.dofalarmclock.DOFAlarmApplication
import org.dofopensource.dofalarmclock.data.local.ImportedSoundEntity
import org.dofopensource.dofalarmclock.domain.AlarmItem
import org.dofopensource.dofalarmclock.domain.AlarmSounds
import org.dofopensource.dofalarmclock.domain.HolidayCalendar
import org.dofopensource.dofalarmclock.domain.ManualCycle

data class AlarmEditorState(
    val draft: AlarmItem = AlarmItem(),
    val isNew: Boolean = true,
    val saving: Boolean = false,
    val validationMessage: String? = null,
)

data class SystemGuideState(
    val phonePermissionGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val showBatteryGuide: Boolean = false,
)

class AlarmViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val container = (application as DOFAlarmApplication).container
    private val alarmRepository = container.alarmRepository
    private val alarmScheduler = container.alarmScheduler

    val importedSounds: StateFlow<List<ImportedSoundEntity>> = alarmRepository.importedSounds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val alarms: StateFlow<List<AlarmItem>> = alarmRepository.alarms.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _editor = MutableStateFlow<AlarmEditorState?>(null)
    val editor: StateFlow<AlarmEditorState?> = _editor.asStateFlow()

    private val _holidayCalendar = MutableStateFlow(HolidayCalendar())
    val holidayCalendar: StateFlow<HolidayCalendar> = _holidayCalendar.asStateFlow()

    private val _systemGuide = MutableStateFlow(readSystemGuide())
    val systemGuide: StateFlow<SystemGuideState> = _systemGuide.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            val calendar = withContext(Dispatchers.IO) {
                container.holidayRepository.calendar()
            }
            _holidayCalendar.value = calendar
        }
    }

    fun openNewAlarm() {
        _editor.value = AlarmEditorState(
            draft = AlarmItem(enabled = true),
            isNew = true,
        )
    }

    fun openAlarm(alarm: AlarmItem) {
        _editor.value = AlarmEditorState(
            draft = alarm,
            isNew = alarm.id == 0L,
        )
    }

    fun openAlarmById(alarmId: Long) {
        viewModelScope.launch {
            val alarm = withContext(Dispatchers.IO) {
                alarmRepository.getById(alarmId)
            } ?: return@launch
            openAlarm(alarm)
        }
    }

    fun closeEditor() {
        if (_editor.value?.saving != true) {
            _editor.value = null
        }
    }

    fun updateDraft(transform: (AlarmItem) -> AlarmItem) {
        _editor.value = _editor.value?.let { state ->
            state.copy(
                draft = transform(state.draft),
                validationMessage = null,
            )
        }
    }

    fun saveDraft() {
        val state = _editor.value ?: return
        if (state.saving) return
        val validation = validateDraft(state.draft)
        if (validation != null) {
            _editor.value = state.copy(validationMessage = validation)
            return
        }

        _editor.value = state.copy(saving = true, validationMessage = null)
        viewModelScope.launch {
            runCatching {
                val savedId = withContext(Dispatchers.IO) {
                    alarmRepository.save(state.draft)
                }
                val saved = state.draft.copy(id = savedId)
                alarmScheduler.scheduleAlarm(saved)
                saved
            }.onSuccess { saved ->
                _editor.value = null
                _message.value = if (saved.enabled) {
                    "闹钟已保存并完成调度"
                } else {
                    "闹钟已保存（当前未启用）"
                }
            }.onFailure { error ->
                _editor.value = _editor.value?.copy(
                    saving = false,
                    validationMessage = "保存失败：${error.message ?: "未知错误"}",
                )
            }
        }
    }

    fun setAlarmEnabled(alarm: AlarmItem, enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    alarmRepository.setEnabled(alarm.id, enabled)
                }
                if (enabled) {
                    alarmScheduler.rescheduleAlarm(alarm.id)
                } else {
                    alarmScheduler.cancelAlarm(alarm.id)
                }
            }.onSuccess {
                _message.value = if (enabled) "闹钟已启用" else "闹钟已停用"
            }.onFailure { error ->
                _message.value = "切换失败：${error.message ?: "未知错误"}"
            }
        }
    }

    fun deleteAlarm(alarm: AlarmItem) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    alarmRepository.delete(alarm.id)
                }
                alarmScheduler.cancelAlarm(alarm.id)
            }.onSuccess {
                if (_editor.value?.draft?.id == alarm.id) {
                    _editor.value = null
                }
                _message.value = "闹钟已删除"
            }.onFailure { error ->
                _message.value = "删除失败：${error.message ?: "未知错误"}"
            }
        }
    }

    fun refreshSystemGuide() {
        _systemGuide.value = readSystemGuide()
    }

    fun onPhonePermissionResult(granted: Boolean) {
        refreshSystemGuide()
        _message.value = if (granted) {
            "电话状态权限已授权，通话联动可用"
        } else {
            "未授权电话状态：将降级为不感知通话，闹钟照常响"
        }
    }

    fun importSound(uri: Uri) {
        val context = getApplication<Application>()
        val takeFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
        val permission = runCatching {
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        }
        if (permission.isFailure) {
            _message.value = "无法长期读取该文件，请选择本地音频文件"
            return
        }
        val displayName = queryDisplayName(context, uri)
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    alarmRepository.importSound(
                        uri = uri.toString(),
                        displayName = displayName,
                    )
                }
            }.onSuccess {
                _message.value = "铃声已导入"
            }.onFailure { error ->
                _message.value = "导入铃声失败：${error.message ?: "未知错误"}"
            }
        }
    }

    fun removeImportedSound(uri: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    alarmRepository.removeImportedSound(uri)
                }
            }.onSuccess {
                _message.value = "已从铃声列表移除，原文件未删除"
            }.onFailure { error ->
                _message.value = "移除铃声失败：${error.message ?: "未知错误"}"
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        val value = cursor.getString(index)
                        if (!value.isNullOrBlank()) return value
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "导入铃声"
    }

    fun dismissMessage() {
        _message.value = null
    }

    private fun validateDraft(draft: AlarmItem): String? {
        if (!draft.smartWorkdayEnabled && !draft.manualCycleEnabled) {
            return "至少启用一种触发规则"
        }
        if (draft.manualCycleEnabled) {
            when (val cycle = draft.manualCycle) {
                is ManualCycle.Weekly -> if (cycle.days.isEmpty()) {
                    return "每周循环至少选择一天"
                }

                is ManualCycle.Monthly -> if (cycle.daysOfMonth.isEmpty()) {
                    return "每月循环至少选择一个日期"
                }
            }
        }
        return null
    }

    private fun readSystemGuide(): SystemGuideState {
        val context = getApplication<Application>()
        val phoneGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        val showBatteryGuide = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !ignored
        return SystemGuideState(
            phonePermissionGranted = phoneGranted,
            batteryOptimizationIgnored = ignored,
            showBatteryGuide = showBatteryGuide,
        )
    }
}
