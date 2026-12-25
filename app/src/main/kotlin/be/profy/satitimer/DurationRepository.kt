package be.profy.satitimer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import be.profy.satitimer.core.DEFAULT_DURATIONS
import be.profy.satitimer.core.formatDurations
import be.profy.satitimer.core.parseDurations
import be.profy.satitimer.core.withRecentDuration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.durationDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "duration_settings")

class DurationRepository(
    private val context: Context,
) {
    companion object {
        private val RECENT_DURATIONS_KEY = stringPreferencesKey("recent_durations")
    }

    val recentDurations: Flow<List<Int>> =
        context.durationDataStore.data.map { preferences ->
            parseDurations(preferences[RECENT_DURATIONS_KEY])
        }

    suspend fun addRecentDuration(durationSeconds: Int) {
        context.durationDataStore.edit { preferences ->
            val durations = parseDurations(preferences[RECENT_DURATIONS_KEY])
            preferences[RECENT_DURATIONS_KEY] =
                formatDurations(withRecentDuration(durations, durationSeconds))
        }
    }

    suspend fun resetToDefaults() {
        context.durationDataStore.edit { preferences ->
            preferences[RECENT_DURATIONS_KEY] = formatDurations(DEFAULT_DURATIONS)
        }
    }
}
