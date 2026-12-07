package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioFxState
import com.example.data.model.EqPreset
import com.example.data.model.VideoAspectMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cinepulse_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val VOLUME_BOOST_PERCENT = intPreferencesKey("volume_boost_percent")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val SCREEN_BRIGHTNESS = floatPreferencesKey("screen_brightness")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val BACKGROUND_AUDIO_PLAY = booleanPreferencesKey("background_audio_play")
        val ASPECT_MODE = stringPreferencesKey("aspect_mode")
    }

    val audioFxState: Flow<AudioFxState> = context.dataStore.data.map { prefs ->
        val presetName = prefs[Keys.EQ_PRESET] ?: EqPreset.CINEMA_SURROUND.name
        val preset = runCatching { EqPreset.valueOf(presetName) }.getOrDefault(EqPreset.CINEMA_SURROUND)
        val bandsRaw = prefs[Keys.EQ_BANDS] ?: "200,100,0,150,300"
        val bands = bandsRaw.split(",").mapNotNull { it.toIntOrNull() }.ifEmpty { listOf(200, 100, 0, 150, 300) }
        val aspectName = prefs[Keys.ASPECT_MODE] ?: VideoAspectMode.FIT.name
        val aspect = runCatching { VideoAspectMode.valueOf(aspectName) }.getOrDefault(VideoAspectMode.FIT)

        AudioFxState(
            volumeBoostPercent = (prefs[Keys.VOLUME_BOOST_PERCENT] ?: 100).coerceIn(100, 200),
            eqPreset = preset,
            bandLevelsMb = bands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 250).coerceIn(0, 1000),
            screenBrightness = prefs[Keys.SCREEN_BRIGHTNESS] ?: -1f,
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.25f, 3.0f),
            backgroundAudioPlay = prefs[Keys.BACKGROUND_AUDIO_PLAY] ?: true,
            aspectMode = aspect
        )
    }

    suspend fun setVolumeBoostPercent(percent: Int) {
        context.dataStore.edit { it[Keys.VOLUME_BOOST_PERCENT] = percent.coerceIn(100, 200) }
    }

    suspend fun setEqPreset(preset: EqPreset, bands: List<Int>, bassStrength: Int) {
        context.dataStore.edit {
            it[Keys.EQ_PRESET] = preset.name
            it[Keys.EQ_BANDS] = bands.joinToString(",")
            it[Keys.BASS_BOOST] = bassStrength.coerceIn(0, 1000)
        }
    }

    suspend fun setCustomBands(bands: List<Int>) {
        context.dataStore.edit {
            it[Keys.EQ_PRESET] = EqPreset.CUSTOM.name
            it[Keys.EQ_BANDS] = bands.joinToString(",")
        }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.dataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    }

    suspend fun setScreenBrightness(brightness: Float) {
        context.dataStore.edit { it[Keys.SCREEN_BRIGHTNESS] = brightness }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.25f, 3.0f) }
    }

    suspend fun setBackgroundAudioPlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_AUDIO_PLAY] = enabled }
    }

    suspend fun setAspectMode(mode: VideoAspectMode) {
        context.dataStore.edit { it[Keys.ASPECT_MODE] = mode.name }
    }
}
