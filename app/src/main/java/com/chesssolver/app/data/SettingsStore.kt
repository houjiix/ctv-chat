package com.chesssolver.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppSettings(
    val theme: String = "system",
    val language: String = "auto",
    val boardTheme: String = "green",
    val showHints: Boolean = true,
    val highlightLastMove: Boolean = true,
    val showCoordinates: Boolean = true,
    val reducedMotion: Boolean = false,
    val engineDepth: Int = 3,
    val engineTimeMs: Long = 2000L
)

private val Context.settingsDataStore by preferencesDataStore(name = "chesssolver_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val language = stringPreferencesKey("language")
        val boardTheme = stringPreferencesKey("board_theme")
        val showHints = booleanPreferencesKey("show_hints")
        val highlightLastMove = booleanPreferencesKey("highlight_last_move")
        val showCoordinates = booleanPreferencesKey("show_coordinates")
        val reducedMotion = booleanPreferencesKey("reduced_motion")
        val engineDepth = intPreferencesKey("engine_depth")
        val engineTimeMs = longPreferencesKey("engine_time_ms")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { values ->
        AppSettings(
            theme = values[Keys.theme] ?: "system",
            language = values[Keys.language] ?: "auto",
            boardTheme = values[Keys.boardTheme] ?: "green",
            showHints = values[Keys.showHints] ?: true,
            highlightLastMove = values[Keys.highlightLastMove] ?: true,
            showCoordinates = values[Keys.showCoordinates] ?: true,
            reducedMotion = values[Keys.reducedMotion] ?: false,
            engineDepth = (values[Keys.engineDepth] ?: 3).coerceIn(1, 4),
            engineTimeMs = (values[Keys.engineTimeMs] ?: 2000L).coerceIn(250L, 8000L)
        )
    }

    suspend fun setTheme(value: String) = context.settingsDataStore.edit { it[Keys.theme] = value }
    suspend fun setLanguage(value: String) = context.settingsDataStore.edit { it[Keys.language] = value }
    suspend fun setBoardTheme(value: String) = context.settingsDataStore.edit { it[Keys.boardTheme] = value }
    suspend fun setShowHints(value: Boolean) = context.settingsDataStore.edit { it[Keys.showHints] = value }
    suspend fun setHighlightLastMove(value: Boolean) = context.settingsDataStore.edit { it[Keys.highlightLastMove] = value }
    suspend fun setShowCoordinates(value: Boolean) = context.settingsDataStore.edit { it[Keys.showCoordinates] = value }
    suspend fun setReducedMotion(value: Boolean) = context.settingsDataStore.edit { it[Keys.reducedMotion] = value }
    suspend fun setEngineDepth(value: Int) = context.settingsDataStore.edit { it[Keys.engineDepth] = value.coerceIn(1, 4) }
    suspend fun setEngineTimeMs(value: Long) = context.settingsDataStore.edit { it[Keys.engineTimeMs] = value.coerceIn(250L, 8000L) }
}
