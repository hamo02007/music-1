package com.m7mdov.music.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, DARK, LIGHT }
enum class AccentTheme { RED, GOLD }
enum class PerfMode { AUTO, HIGH, BALANCED, LITE }
enum class SongSort { TITLE, ARTIST, RECENT }

@Immutable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val accent: AccentTheme = AccentTheme.RED,
    val perf: PerfMode = PerfMode.AUTO,
    val fadeSeconds: Int = 0,
    val onlineLyrics: Boolean = true,
    val lyricsTree: String? = null,
    val radioCountry: String = "EG",
    val eqEnabled: Boolean = false,
    val eqPreset: Int = -1,
    val eqLevels: List<Int> = emptyList(),
    val bassBoost: Int = 0,
    val songSort: SongSort = SongSort.TITLE,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

private object Keys {
    val theme = stringPreferencesKey("theme")
    val accent = stringPreferencesKey("accent")
    val perf = stringPreferencesKey("perf")
    val fade = intPreferencesKey("fade")
    val onlineLyrics = booleanPreferencesKey("online_lyrics")
    val lyricsTree = stringPreferencesKey("lyrics_tree")
    val country = stringPreferencesKey("radio_country")
    val eqEnabled = booleanPreferencesKey("eq_enabled")
    val eqPreset = intPreferencesKey("eq_preset")
    val eqLevels = stringPreferencesKey("eq_levels")
    val bass = intPreferencesKey("bass")
    val sort = stringPreferencesKey("song_sort")
}

private inline fun <reified T : Enum<T>> enumOr(value: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == value } ?: fallback

class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p -> p.toSettings() }

    private fun Preferences.toSettings() = AppSettings(
        theme = enumOr(this[Keys.theme], ThemeMode.SYSTEM),
        accent = enumOr(this[Keys.accent], AccentTheme.RED),
        perf = enumOr(this[Keys.perf], PerfMode.AUTO),
        fadeSeconds = this[Keys.fade] ?: 0,
        onlineLyrics = this[Keys.onlineLyrics] ?: true,
        lyricsTree = this[Keys.lyricsTree],
        radioCountry = this[Keys.country] ?: "EG",
        eqEnabled = this[Keys.eqEnabled] ?: false,
        eqPreset = this[Keys.eqPreset] ?: -1,
        eqLevels = this[Keys.eqLevels].orEmpty().split(',').mapNotNull { it.toIntOrNull() },
        bassBoost = this[Keys.bass] ?: 0,
        songSort = enumOr(this[Keys.sort], SongSort.TITLE),
    )

    suspend fun setTheme(v: ThemeMode) = context.dataStore.edit { it[Keys.theme] = v.name }
    suspend fun setAccent(v: AccentTheme) = context.dataStore.edit { it[Keys.accent] = v.name }
    suspend fun setPerf(v: PerfMode) = context.dataStore.edit { it[Keys.perf] = v.name }
    suspend fun setFade(v: Int) = context.dataStore.edit { it[Keys.fade] = v.coerceIn(0, 12) }
    suspend fun setOnlineLyrics(v: Boolean) = context.dataStore.edit { it[Keys.onlineLyrics] = v }
    suspend fun setLyricsTree(v: String?) = context.dataStore.edit {
        if (v == null) it.remove(Keys.lyricsTree) else it[Keys.lyricsTree] = v
    }
    suspend fun setCountry(v: String) = context.dataStore.edit { it[Keys.country] = v }
    suspend fun setEqEnabled(v: Boolean) = context.dataStore.edit { it[Keys.eqEnabled] = v }
    suspend fun setEqPreset(v: Int) = context.dataStore.edit { it[Keys.eqPreset] = v }
    suspend fun setEqLevels(v: List<Int>) = context.dataStore.edit {
        it[Keys.eqLevels] = v.joinToString(","); it[Keys.eqPreset] = -1
    }
    suspend fun setBass(v: Int) = context.dataStore.edit { it[Keys.bass] = v.coerceIn(0, 1000) }
    suspend fun setSort(v: SongSort) = context.dataStore.edit { it[Keys.sort] = v.name }
}
