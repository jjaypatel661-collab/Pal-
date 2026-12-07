package com.example.player

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.example.data.model.AudioFxState
import com.example.data.model.EqPreset

class AudioFxController(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    private var lastState: AudioFxState = AudioFxState()

    fun attachToSession(audioSessionId: Int, state: AudioFxState) {
        lastState = state
        if (audioSessionId <= 0) return
        if (attachedSessionId != audioSessionId) {
            release()
            attachedSessionId = audioSessionId
            runCatching {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply { enabled = true }
            }
            runCatching {
                equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            }
            runCatching {
                bassBoost = BassBoost(0, audioSessionId).apply {
                    enabled = true
                }
            }
        }
        applyAudioFx(state)
    }

    fun applyAudioFx(state: AudioFxState) {
        lastState = state
        // Volume boost: 100% -> 0 mB gain, 200% -> +1500 mB (+15 dB) loudness boost
        val gainMb = ((state.volumeBoostPercent - 100).coerceIn(0, 100) * 15)
        runCatching {
            loudnessEnhancer?.apply {
                setTargetGain(gainMb)
                enabled = gainMb > 0
            }
        }

        // 5-band Equalizer
        runCatching {
            equalizer?.let { eq ->
                val bandCount = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                for (i in 0 until bandCount) {
                    val requested = state.bandLevelsMb.getOrElse(i) { 0 }.coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(i.toShort(), requested.toShort())
                }
                eq.enabled = state.eqPreset != EqPreset.NORMAL || state.bandLevelsMb.any { it != 0 }
            }
        }

        // Bass Boost
        runCatching {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(state.bassBoostStrength.coerceIn(0, 1000).toShort())
                    bb.enabled = state.bassBoostStrength > 0
                }
            }
        }
    }

    fun getSystemVolumePercent(): Int {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return ((current * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun setSystemVolumePercent(percent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetIndex = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
        }
    }

    fun getBandFrequenciesHz(): List<Int> {
        return runCatching {
            equalizer?.let { eq ->
                (0 until eq.numberOfBands.toInt()).map { idx ->
                    eq.getCenterFreq(idx.toShort()) / 1000
                }
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: listOf(60, 230, 910, 3600, 14000)
    }

    fun presetBandsAndBass(preset: EqPreset): Pair<List<Int>, Int> {
        return when (preset) {
            EqPreset.NORMAL -> listOf(0, 0, 0, 0, 0) to 0
            EqPreset.CINEMA_SURROUND -> listOf(350, 150, -50, 250, 400) to 380
            EqPreset.BASS_BOOST -> listOf(750, 450, 100, 50, 150) to 850
            EqPreset.CRYSTAL_VOCAL -> listOf(-200, 100, 550, 450, 200) to 100
            EqPreset.NIGHT_MODE -> listOf(-300, 0, 350, 200, -150) to 50
            EqPreset.CUSTOM -> lastState.bandLevelsMb to lastState.bassBoostStrength
        }
    }

    fun release() {
        runCatching { loudnessEnhancer?.release() }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        loudnessEnhancer = null
        equalizer = null
        bassBoost = null
        attachedSessionId = 0
    }
}
