package com.lumora.media.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lumora.media.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumora_settings")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val resumePlayback: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val gesturesEnabled: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    val autoPip: Boolean = true,
    val subtitleSizeSp: Float = 18f,
    val subtitleBgOpacity: Float = 0.55f,
    val subtitleDelayMs: Long = 0L,
    val equalizerEnabled: Boolean = false,
    val equalizerPresetId: String = "flat",
    val bassBoostLevel: Float = 0f,
    val pdfDarkInvert: Boolean = false,
    val editorFontSizeSp: Float = 14f,
    val editorWordWrap: Boolean = true,
    val editorShowLineNumbers: Boolean = true,
    val vaultPinHash: String = ""
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val GESTURES_ENABLED = booleanPreferencesKey("gestures_enabled")
        val DOUBLE_TAP_SEEK = intPreferencesKey("double_tap_seek")
        val AUTO_PIP = booleanPreferencesKey("auto_pip")
        val SUBTITLE_SIZE = floatPreferencesKey("subtitle_size")
        val SUBTITLE_BG_OPACITY = floatPreferencesKey("subtitle_bg_opacity")
        val SUBTITLE_DELAY = stringPreferencesKey("subtitle_delay")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val PDF_DARK_INVERT = booleanPreferencesKey("pdf_dark_invert")
        val EDITOR_FONT_SIZE = floatPreferencesKey("editor_font_size")
        val EDITOR_WORD_WRAP = booleanPreferencesKey("editor_word_wrap")
        val EDITOR_LINE_NUMBERS = booleanPreferencesKey("editor_line_numbers")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
    }

    val settingsFlow: Flow<UserSettings> = context.lumoraDataStore.data.map { p ->
        val themeName = p[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        UserSettings(
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK),
            dynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            resumePlayback = p[Keys.RESUME_PLAYBACK] ?: true,
            defaultPlaybackSpeed = p[Keys.DEFAULT_SPEED] ?: 1.0f,
            gesturesEnabled = p[Keys.GESTURES_ENABLED] ?: true,
            doubleTapSeekSeconds = p[Keys.DOUBLE_TAP_SEEK] ?: 10,
            autoPip = p[Keys.AUTO_PIP] ?: true,
            subtitleSizeSp = p[Keys.SUBTITLE_SIZE] ?: 18f,
            subtitleBgOpacity = p[Keys.SUBTITLE_BG_OPACITY] ?: 0.55f,
            subtitleDelayMs = p[Keys.SUBTITLE_DELAY]?.toLongOrNull() ?: 0L,
            equalizerEnabled = p[Keys.EQ_ENABLED] ?: false,
            equalizerPresetId = p[Keys.EQ_PRESET] ?: "flat",
            bassBoostLevel = p[Keys.BASS_BOOST] ?: 0f,
            pdfDarkInvert = p[Keys.PDF_DARK_INVERT] ?: false,
            editorFontSizeSp = p[Keys.EDITOR_FONT_SIZE] ?: 14f,
            editorWordWrap = p[Keys.EDITOR_WORD_WRAP] ?: true,
            editorShowLineNumbers = p[Keys.EDITOR_LINE_NUMBERS] ?: true,
            vaultPinHash = p[Keys.VAULT_PIN_HASH] ?: ""
        )
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.lumoraDataStore.edit { p ->
            val current = UserSettings(
                themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }.getOrDefault(ThemeMode.DARK),
                dynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
                onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
                resumePlayback = p[Keys.RESUME_PLAYBACK] ?: true,
                defaultPlaybackSpeed = p[Keys.DEFAULT_SPEED] ?: 1.0f,
                gesturesEnabled = p[Keys.GESTURES_ENABLED] ?: true,
                doubleTapSeekSeconds = p[Keys.DOUBLE_TAP_SEEK] ?: 10,
                autoPip = p[Keys.AUTO_PIP] ?: true,
                subtitleSizeSp = p[Keys.SUBTITLE_SIZE] ?: 18f,
                subtitleBgOpacity = p[Keys.SUBTITLE_BG_OPACITY] ?: 0.55f,
                subtitleDelayMs = p[Keys.SUBTITLE_DELAY]?.toLongOrNull() ?: 0L,
                equalizerEnabled = p[Keys.EQ_ENABLED] ?: false,
                equalizerPresetId = p[Keys.EQ_PRESET] ?: "flat",
                bassBoostLevel = p[Keys.BASS_BOOST] ?: 0f,
                pdfDarkInvert = p[Keys.PDF_DARK_INVERT] ?: false,
                editorFontSizeSp = p[Keys.EDITOR_FONT_SIZE] ?: 14f,
                editorWordWrap = p[Keys.EDITOR_WORD_WRAP] ?: true,
                editorShowLineNumbers = p[Keys.EDITOR_LINE_NUMBERS] ?: true,
                vaultPinHash = p[Keys.VAULT_PIN_HASH] ?: ""
            )
            val next = transform(current)
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.DYNAMIC_COLOR] = next.dynamicColor
            p[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            p[Keys.RESUME_PLAYBACK] = next.resumePlayback
            p[Keys.DEFAULT_SPEED] = next.defaultPlaybackSpeed
            p[Keys.GESTURES_ENABLED] = next.gesturesEnabled
            p[Keys.DOUBLE_TAP_SEEK] = next.doubleTapSeekSeconds
            p[Keys.AUTO_PIP] = next.autoPip
            p[Keys.SUBTITLE_SIZE] = next.subtitleSizeSp
            p[Keys.SUBTITLE_BG_OPACITY] = next.subtitleBgOpacity
            p[Keys.SUBTITLE_DELAY] = next.subtitleDelayMs.toString()
            p[Keys.EQ_ENABLED] = next.equalizerEnabled
            p[Keys.EQ_PRESET] = next.equalizerPresetId
            p[Keys.BASS_BOOST] = next.bassBoostLevel
            p[Keys.PDF_DARK_INVERT] = next.pdfDarkInvert
            p[Keys.EDITOR_FONT_SIZE] = next.editorFontSizeSp
            p[Keys.EDITOR_WORD_WRAP] = next.editorWordWrap
            p[Keys.EDITOR_LINE_NUMBERS] = next.editorShowLineNumbers
            p[Keys.VAULT_PIN_HASH] = next.vaultPinHash
        }
    }

    suspend fun setOnboardingCompleted(done: Boolean) = update { it.copy(onboardingCompleted = done) }
    suspend fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    suspend fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColor = enabled) }
}
