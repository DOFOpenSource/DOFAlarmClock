package org.dofopensource.dofalarmclock.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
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
    onImportSound: (Uri) -> Unit,
    onRemoveImportedSound: (String) -> Unit,
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val importedSounds by viewModel.importedSounds.collectAsStateWithLifecycle()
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
    AnimatedContent(
        targetState = editorState,
        transitionSpec = {
            if (targetState != null) {
                (scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)) +
                    fadeIn() +
                    slideInHorizontally(initialOffsetX = { it / 8 }))
                    .togetherWith(scaleOut(targetScale = 0.97f) + fadeOut())
            } else {
                (fadeIn() + scaleIn(initialScale = 0.97f))
                    .togetherWith(scaleOut(targetScale = 0.94f) + fadeOut() + slideOutHorizontally(targetOffsetX = { it / 8 }))
            }
        },
        label = "alarm-editor-transition",
    ) { targetEditor ->
        if (targetEditor == null) {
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
                isEditorOpen = editor != null,
            )
        } else {
            key(targetEditor.draft.id, targetEditor.isNew) {
                AlarmEditorScreen(
                    state = targetEditor,
                    phonePermissionGranted = systemGuide.phonePermissionGranted,
                    snackbarHostState = snackbarHostState,
                    onBack = viewModel::closeEditor,
                    onUpdateDraft = viewModel::updateDraft,
                    onSave = viewModel::saveDraft,
                    importedSounds = importedSounds,
                    onImportSound = onImportSound,
                    onRemoveImportedSound = onRemoveImportedSound,
                )
            }
        }
    }
}
