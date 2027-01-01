package com.m7mdov.music.playback

import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow

/** Same-process bridge between the playback service and app-level features (EQ, sleep timer). */
class PlaybackHub {
    @Volatile
    var player: ExoPlayer? = null
    val audioSessionId = MutableStateFlow(C.AUDIO_SESSION_ID_UNSET)
    /** 1 = normal volume; lowered by the sleep timer's fade-out. */
    val sleepFactor = MutableStateFlow(1f)
}
