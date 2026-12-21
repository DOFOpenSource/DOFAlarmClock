package org.dofopensource.dofalarmclock.alarm.service

import org.dofopensource.dofalarmclock.domain.TriggerSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RingingUiState(
    val active: Boolean = false,
    val alarmId: Long = 0L,
    val label: String = "",
    val hour: Int = 0,
    val minute: Int = 0,
    val source: TriggerSource? = null,
    val pausedForCall: Boolean = false,
    val queuedCount: Int = 0,
    val repeatsRemaining: Int = 0,
)

object RingingSession {
    private val mutableState = MutableStateFlow(RingingUiState())
    val state: StateFlow<RingingUiState> = mutableState.asStateFlow()

    internal fun update(state: RingingUiState) {
        mutableState.value = state
    }

    internal fun setPaused(paused: Boolean, queuedCount: Int) {
        mutableState.value = mutableState.value.copy(
            pausedForCall = paused,
            queuedCount = queuedCount,
        )
    }

    internal fun clear() {
        mutableState.value = RingingUiState()
    }
}
