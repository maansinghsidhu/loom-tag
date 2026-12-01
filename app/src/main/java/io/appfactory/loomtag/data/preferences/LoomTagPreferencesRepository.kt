package io.appfactory.loomtag.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.loomtag.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.loomTagPrefsDataStore by preferencesDataStore(
    name = "loomtag_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class UserPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val useDynamicColor: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val claheEnabled: Boolean = true,
    val useFahrenheit: Boolean = false,
    val plannedLoadSummary: String = "No load planned yet",
    val activeStainName: String = "",
    val activeFabricName: String = "",
    val activeStainStep: Int = 0,
    val byokGeminiKey: String = "",
)

private object PrefKeys {
    val themePreference = stringPreferencesKey("theme_preference")
    val useDynamicColor = booleanPreferencesKey("use_dynamic_color")
    val hapticsEnabled = booleanPreferencesKey("haptics_enabled")
    val claheEnabled = booleanPreferencesKey("clahe_enabled")
    val useFahrenheit = booleanPreferencesKey("use_fahrenheit")
    val plannedLoadSummary = stringPreferencesKey("planned_load_summary")
    val activeStainName = stringPreferencesKey("active_stain_name")
    val activeFabricName = stringPreferencesKey("active_fabric_name")
    val activeStainStep = intPreferencesKey("active_stain_step")
    val byokGeminiKey = stringPreferencesKey("byok_gemini_key")
}

class LoomTagPreferencesRepository(private val context: Context) {
    val preferences: Flow<UserPreferences> =
        context.loomTagPrefsDataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }.map(::mapPreferences)

    suspend fun getSync(): UserPreferences = preferences.first()

    suspend fun setThemePreference(pref: ThemePreference) =
        context.loomTagPrefsDataStore.safeEdit { it[PrefKeys.themePreference] = pref.name }

    suspend fun setUseDynamicColor(enabled: Boolean) =
        context.loomTagPrefsDataStore.safeEdit { it[PrefKeys.useDynamicColor] = enabled }

    suspend fun setHapticsEnabled(enabled: Boolean) =
        context.loomTagPrefsDataStore.safeEdit { it[PrefKeys.hapticsEnabled] = enabled }

    suspend fun setClaheEnabled(enabled: Boolean) =
        context.loomTagPrefsDataStore.safeEdit { it[PrefKeys.claheEnabled] = enabled }

    suspend fun setUseFahrenheit(enabled: Boolean) =
        context.loomTagPrefsDataStore.safeEdit { it[PrefKeys.useFahrenheit] = enabled }

    suspend fun setPlannedLoadSummary(summary: String) =
        context.loomTagPrefsDataStore.safeEdit { it[PrefKeys.plannedLoadSummary] = summary.take(MAX_SUMMARY_LEN) }

    suspend fun setActiveStainTimer(stainName: String, fabricName: String, step: Int) =
        context.loomTagPrefsDataStore.safeEdit { prefs ->
            prefs[PrefKeys.activeStainName] = stainName
            prefs[PrefKeys.activeFabricName] = fabricName
            prefs[PrefKeys.activeStainStep] = step
        }

    suspend fun clearActiveStainTimer() = context.loomTagPrefsDataStore.safeEdit { prefs ->
        prefs.remove(PrefKeys.activeStainName)
        prefs.remove(PrefKeys.activeFabricName)
        prefs.remove(PrefKeys.activeStainStep)
    }

    suspend fun setByokGeminiKey(key: String) =
        context.loomTagPrefsDataStore.safeEdit { it[PrefKeys.byokGeminiKey] = key.trim().take(MAX_KEY_LEN) }

    private companion object {
        const val MAX_SUMMARY_LEN = 200
        const val MAX_KEY_LEN = 256
    }
}

private suspend fun DataStore<Preferences>.safeEdit(block: (MutablePreferences) -> Unit) {
    try {
        edit(block)
    } catch (e: IOException) {
        Log.w("LoomTagPrefsRepo", "Failed to update LoomTag preferences", e)
    }
}

private fun mapPreferences(prefs: Preferences): UserPreferences {
    val rawTheme = prefs[PrefKeys.themePreference]
    val theme = ThemePreference.entries.firstOrNull { it.name == rawTheme } ?: ThemePreference.SYSTEM
    return UserPreferences(
        themePreference = theme,
        useDynamicColor = prefs[PrefKeys.useDynamicColor] ?: false,
        hapticsEnabled = prefs[PrefKeys.hapticsEnabled] ?: true,
        claheEnabled = prefs[PrefKeys.claheEnabled] ?: true,
        useFahrenheit = prefs[PrefKeys.useFahrenheit] ?: false,
        plannedLoadSummary = prefs[PrefKeys.plannedLoadSummary] ?: "No load planned yet",
        activeStainName = prefs[PrefKeys.activeStainName] ?: "",
        activeFabricName = prefs[PrefKeys.activeFabricName] ?: "",
        activeStainStep = prefs[PrefKeys.activeStainStep] ?: 0,
        byokGeminiKey = prefs[PrefKeys.byokGeminiKey] ?: "",
    )
}
