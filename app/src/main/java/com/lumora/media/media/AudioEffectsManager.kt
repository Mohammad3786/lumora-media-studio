package com.lumora.media.media

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.lumora.media.data.model.EqualizerPresets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqualizerState(
    val enabled: Boolean = false,
    val presetId: String = "flat",
    val bandLevelsDb: List<Float> = List(10) { 0f },
    val bassBoost: Float = 0f,
    val minDb: Float = -12f,
    val maxDb: Float = 12f,
    val bandFrequencies: List<String> = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k"),
    val hardwareAttached: Boolean = false
)

class AudioEffectsManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        releaseEffects()
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val range = eq.bandLevelRange
            val minDb = (range.getOrNull(0) ?: -1500) / 100f
            val maxDb = (range.getOrNull(1) ?: 1500) / 100f
            eq.enabled = _state.value.enabled
            equalizer = eq
            attachedSessionId = audioSessionId

            val bb = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            bb?.enabled = _state.value.enabled
            bassBoost = bb

            _state.value = _state.value.copy(
                minDb = minDb.coerceIn(-15f, -6f),
                maxDb = maxDb.coerceIn(6f, 15f),
                hardwareAttached = true
            )
            applyToHardware(_state.value)
        }.onFailure {
            _state.value = _state.value.copy(hardwareAttached = false)
        }
    }

    fun setEnabled(enabled: Boolean) {
        val next = _state.value.copy(enabled = enabled)
        _state.value = next
        applyToHardware(next)
    }

    fun applyPreset(presetId: String) {
        val preset = EqualizerPresets.ALL.firstOrNull { it.id == presetId } ?: return
        val next = _state.value.copy(
            presetId = preset.id,
            bandLevelsDb = preset.bandLevelsDb,
            bassBoost = preset.bassBoost
        )
        _state.value = next
        applyToHardware(next)
    }

    fun setBandLevel(index: Int, levelDb: Float) {
        val current = _state.value
        if (index !in current.bandLevelsDb.indices) return
        val updated = current.bandLevelsDb.toMutableList()
        updated[index] = levelDb.coerceIn(current.minDb, current.maxDb)
        val next = current.copy(bandLevelsDb = updated, presetId = "custom")
        _state.value = next
        applyToHardware(next)
    }

    fun setBassBoost(amount: Float) {
        val next = _state.value.copy(bassBoost = amount.coerceIn(0f, 1f))
        _state.value = next
        applyToHardware(next)
    }

    private fun applyToHardware(st: EqualizerState) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = st.enabled
                val hwBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                for (b in 0 until hwBands) {
                    val mappedIdx = if (hwBands == 1) 0 else {
                        ((b.toFloat() / (hwBands - 1)) * (st.bandLevelsDb.size - 1)).toInt()
                    }.coerceIn(0, st.bandLevelsDb.lastIndex)
                    val targetMb = (st.bandLevelsDb[mappedIdx] * 100f).toInt().coerceIn(minMb, maxMb)
                    eq.setBandLevel(b.toShort(), targetMb.toShort())
                }
            }
            bassBoost?.let { bb ->
                bb.enabled = st.enabled && st.bassBoost > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((st.bassBoost * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }

    fun release() {
        releaseEffects()
        attachedSessionId = 0
    }
}
