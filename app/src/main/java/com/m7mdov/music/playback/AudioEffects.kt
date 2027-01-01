package com.m7mdov.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.compose.runtime.Immutable
import androidx.media3.common.C
import com.m7mdov.music.data.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@Immutable
data class EqInfo(
    val supported: Boolean,
    val centerHz: List<Int> = emptyList(),
    val minLevel: Int = -1500,
    val maxLevel: Int = 1500,
    val presets: List<String> = emptyList(),
    val levels: List<Int> = emptyList(),
    val bassSupported: Boolean = false,
)

/** Equalizer + bass boost bound to the player's audio session. Band count depends on the device. */
class AudioEffects(
    private val hub: PlaybackHub,
    private val settings: StateFlow<AppSettings>,
    scope: CoroutineScope,
) {
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var attached = C.AUDIO_SESSION_ID_UNSET
    private val _info = MutableStateFlow<EqInfo?>(null)
    val info: StateFlow<EqInfo?> = _info.asStateFlow()

    init {
        scope.launch {
            combine(hub.audioSessionId, settings) { id, s -> id to s }.collect { (id, s) -> apply(id, s) }
        }
    }

    private fun apply(id: Int, s: AppSettings) {
        if (id == C.AUDIO_SESSION_ID_UNSET || id == 0) return
        if (id != attached) {
            release()
            try {
                eq = Equalizer(0, id)
                bass = runCatching { BassBoost(0, id) }.getOrNull()
                attached = id
            } catch (t: Throwable) {
                eq = null
                _info.value = EqInfo(supported = false)
                return
            }
        }
        val e = eq ?: return
        runCatching {
            e.enabled = s.eqEnabled
            if (s.eqEnabled) {
                if (s.eqPreset in 0 until e.numberOfPresets) e.usePreset(s.eqPreset.toShort())
                else s.eqLevels.forEachIndexed { i, lv ->
                    if (i < e.numberOfBands) e.setBandLevel(i.toShort(), lv.toShort())
                }
            }
        }
        bass?.let { b ->
            runCatching {
                b.enabled = s.eqEnabled && s.bassBoost > 0
                if (b.strengthSupported) b.setStrength(s.bassBoost.toShort())
            }
        }
        refreshInfo()
    }

    /** Live preview while a slider is being dragged (persisted on release). */
    fun previewBand(band: Int, level: Int) {
        runCatching { eq?.setBandLevel(band.toShort(), level.toShort()) }
    }

    private fun refreshInfo() {
        val e = eq ?: return
        _info.value = runCatching {
            val range = e.bandLevelRange
            EqInfo(
                supported = true,
                centerHz = (0 until e.numberOfBands).map { e.getCenterFreq(it.toShort()) / 1000 },
                minLevel = range[0].toInt(),
                maxLevel = range[1].toInt(),
                presets = (0 until e.numberOfPresets).map { e.getPresetName(it.toShort()) },
                levels = (0 until e.numberOfBands).map { e.getBandLevel(it.toShort()).toInt() },
                bassSupported = bass?.strengthSupported == true,
            )
        }.getOrElse { EqInfo(supported = false) }
    }

    private fun release() {
        runCatching { eq?.release() }
        runCatching { bass?.release() }
        eq = null; bass = null; attached = C.AUDIO_SESSION_ID_UNSET
    }
}
