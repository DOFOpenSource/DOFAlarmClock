package org.dofopensource.dofalarmclock

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import org.dofopensource.dofalarmclock.ui.AlarmApp
import org.dofopensource.dofalarmclock.ui.AlarmViewModel
import org.dofopensource.dofalarmclock.ui.DOFAlarmTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AlarmViewModel by viewModels()
    private var pendingEditAlarmId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            val darkTheme = isSystemInDarkTheme()
            LaunchedEffect(darkTheme) {
                applySystemBarAppearance(darkTheme)
            }
            DOFAlarmTheme(darkTheme = darkTheme) {
                val snackbarHostState = remember { SnackbarHostState() }
                val phonePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    viewModel.onPhonePermissionResult(granted)
                }

                LaunchedEffect(pendingEditAlarmId) {
                    pendingEditAlarmId?.let { alarmId ->
                        viewModel.openAlarmById(alarmId)
                        pendingEditAlarmId = null
                    }
                }

                AlarmApp(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    onRequestPhonePermission = {
                        phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    },
                    onRequestBatteryOptimization = ::openBatteryOptimizationSettings,
                    onImportSound = viewModel::importSound,
                    onRemoveImportedSound = viewModel::removeImportedSound,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemGuide()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val alarmId = intent?.getLongExtra(EXTRA_EDIT_ALARM_ID, -1L) ?: -1L
        if (alarmId > 0L) {
            pendingEditAlarmId = alarmId
        }
    }


    private fun applySystemBarAppearance(darkTheme: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (darkTheme) {
            0
        } else {
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }
    }
    private fun openBatteryOptimizationSettings() {
        val directIntent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:$packageName"),
        )
        runCatching {
            startActivity(directIntent)
        }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }

    companion object {
        const val EXTRA_EDIT_ALARM_ID = "edit_alarm_id"
    }
}
