package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AlapThemePalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alapDataStore: DataStore<Preferences> by preferencesDataStore(name = "alap_prefs")

data class AlapSettings(
    val themePalette: AlapThemePalette = AlapThemePalette.SERENE_SAGE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoSaveOnCallEnd: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val confirmBeforeCall: Boolean = false,
    val compactFavorites: Boolean = false,
    val emergencyName: String = "",
    val emergencyNumber: String = "",
)

class AlapPreferences(private val context: Context) {
    private object Keys {
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_SAVE_CALL_END = booleanPreferencesKey("auto_save_call_end")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val CONFIRM_BEFORE_CALL = booleanPreferencesKey("confirm_before_call")
        val COMPACT_FAVORITES = booleanPreferencesKey("compact_favorites")
        val EMERGENCY_NAME = stringPreferencesKey("emergency_name")
        val EMERGENCY_NUMBER = stringPreferencesKey("emergency_number")
    }

    val settings: Flow<AlapSettings> = context.alapDataStore.data.map { prefs ->
        AlapSettings(
            themePalette = AlapThemePalette.fromId(prefs[Keys.THEME_PALETTE] ?: "sage"),
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE] ?: "system"),
            autoSaveOnCallEnd = prefs[Keys.AUTO_SAVE_CALL_END] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            confirmBeforeCall = prefs[Keys.CONFIRM_BEFORE_CALL] ?: false,
            compactFavorites = prefs[Keys.COMPACT_FAVORITES] ?: false,
            emergencyName = prefs[Keys.EMERGENCY_NAME] ?: "",
            emergencyNumber = prefs[Keys.EMERGENCY_NUMBER] ?: "",
        )
    }

    suspend fun setThemePalette(palette: AlapThemePalette) {
        context.alapDataStore.edit { it[Keys.THEME_PALETTE] = palette.id }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.alapDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setAutoSaveOnCallEnd(enabled: Boolean) {
        context.alapDataStore.edit { it[Keys.AUTO_SAVE_CALL_END] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.alapDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setConfirmBeforeCall(enabled: Boolean) {
        context.alapDataStore.edit { it[Keys.CONFIRM_BEFORE_CALL] = enabled }
    }

    suspend fun setCompactFavorites(enabled: Boolean) {
        context.alapDataStore.edit { it[Keys.COMPACT_FAVORITES] = enabled }
    }

    suspend fun setEmergencyContact(name: String, number: String) {
        context.alapDataStore.edit {
            it[Keys.EMERGENCY_NAME] = name.trim()
            it[Keys.EMERGENCY_NUMBER] = number.trim()
        }
    }
}
