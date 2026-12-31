package com.lumora.media.media

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SleepTimerState(
    val active: Boolean = false,
    val remainingSeconds: Long = 0L,
    val stopAfterCurrentTrack: Boolean = false
)

class SleepTimerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    var onTimerExpired: (() -> Unit)? = null

    fun startMinutes(minutes: Int) {
        cancel()
        if (minutes <= 0) return
        val totalSeconds = minutes * 60L
        _state.value = SleepTimerState(active = true, remainingSeconds = totalSeconds)
        timerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                _state.value = SleepTimerState(active = true, remainingSeconds = remaining)
            }
            _state.value = SleepTimerState()
            onTimerExpired?.invoke()
        }
    }

    fun setStopAfterCurrentTrack(enabled: Boolean) {
        cancel()
        if (enabled) {
            _state.value = SleepTimerState(active = true, stopAfterCurrentTrack = true)
        }
    }

    fun consumeEndOfTrack(): Boolean {
        if (_state.value.stopAfterCurrentTrack) {
            _state.value = SleepTimerState()
            return true
        }
        return false
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        _state.value = SleepTimerState()
    }
}
