package org.dofopensource.dofalarmclock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AlarmApp(
    viewModel: AlarmViewModel,
    snackbarHostState: SnackbarHostState,
    onRequestPhonePermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val holidayCalendar by viewModel.holidayCalendar.collectAsStateWithLifecycle()
    val systemGuide by viewModel.systemGuide.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        message?.let { text ->
            snackbarHostState.showSnackbar(text)
            viewModel.dismissMessage()
        }
    }

    BackHandler(enabled = editor != null) {
        viewModel.closeEditor()
    }

    val editorState = editor
    if (editorState == null) {
        AlarmListScreen(
            alarms = alarms,
            calendar = holidayCalendar,
            systemGuide = systemGuide,
            snackbarHostState = snackbarHostState,
            onCreateAlarm = viewModel::openNewAlarm,
            onEditAlarm = viewModel::openAlarm,
            onToggleAlarm = viewModel::setAlarmEnabled,
            onDeleteAlarm = viewModel::deleteAlarm,
            onRequestPhonePermission = onRequestPhonePermission,
            onRequestBatteryOptimization = onRequestBatteryOptimization,
        )
    } else {
        key(editorState.draft.id, editorState.isNew) {
            AlarmEditorScreen(
                state = editorState,
                phonePermissionGranted = systemGuide.phonePermissionGranted,
                snackbarHostState = snackbarHostState,
                onBack = viewModel::closeEditor,
                onUpdateDraft = viewModel::updateDraft,
                onSave = viewModel::saveDraft,
            )
        }
    }
}
