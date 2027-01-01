package com.m7mdov.music.playback

import android.os.SystemClock
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
sealed interface SleepState {
    data object Off : SleepState
    data object EndOfSong : SleepState
    data class Running(val remainingMs: Long) : SleepState
}

class SleepTimer(private val hub: PlaybackHub, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow<SleepState>(SleepState.Off)
    val state: StateFlow<SleepState> = _state.asStateFlow()
    private var job: Job? = null

    fun start(minutes: Int) {
        cancel()
        val end = SystemClock.elapsedRealtime() + minutes * 60_000L
        job = scope.launch {
            while (true) {
                val left = end - SystemClock.elapsedRealtime()
                if (left <= 0) break
                _state.value = SleepState.Running(left)
                delay(1000)
            }
            for (i in 40 downTo 0) {
                hub.sleepFactor.value = i / 40f
                delay(250)
            }
            hub.player?.pause()
            hub.sleepFactor.value = 1f
            _state.value = SleepState.Off
        }
    }

    fun endOfSong() {
        cancel()
        hub.player?.pauseAtEndOfMediaItems = true
        _state.value = SleepState.EndOfSong
    }

    fun cancel() {
        job?.cancel(); job = null
        hub.player?.pauseAtEndOfMediaItems = false
        hub.sleepFactor.value = 1f
        _state.value = SleepState.Off
    }
}
