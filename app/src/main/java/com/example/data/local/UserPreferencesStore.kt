package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "backtest_prefs")

data class AppPreferencesState(
    val lastUnlockedAtMs: Long = 0L,
    val activeCycleRecoveryId: Long = 0L,
    val activeSessionStartedMs: Long = 0L,
    val lastDisciplineShownDateIso: String = "",
    val lastSelectedToolsTab: Int = 0
)

class UserPreferencesStore(private val context: Context) {
    companion object {
        private val KEY_LAST_UNLOCKED_MS = longPreferencesKey("last_unlocked_at_ms")
        private val KEY_ACTIVE_CYCLE_ID = longPreferencesKey("active_cycle_recovery_id")
        private val KEY_ACTIVE_SESSION_MS = longPreferencesKey("active_session_started_ms")
        private val KEY_LAST_DISCIPLINE_DATE = stringPreferencesKey("last_discipline_shown_date_iso")
        private val KEY_LAST_TOOLS_TAB = longPreferencesKey("last_tools_tab")
    }

    val stateFlow: Flow<AppPreferencesState> = context.dataStore.data.map { prefs ->
        AppPreferencesState(
            lastUnlockedAtMs = prefs[KEY_LAST_UNLOCKED_MS] ?: 0L,
            activeCycleRecoveryId = prefs[KEY_ACTIVE_CYCLE_ID] ?: 0L,
            activeSessionStartedMs = prefs[KEY_ACTIVE_SESSION_MS] ?: 0L,
            lastDisciplineShownDateIso = prefs[KEY_LAST_DISCIPLINE_DATE] ?: "",
            lastSelectedToolsTab = (prefs[KEY_LAST_TOOLS_TAB] ?: 0L).toInt()
        )
    }

    suspend fun getSnapshot(): AppPreferencesState = stateFlow.first()

    suspend fun setLastUnlockedAt(timestampMs: Long) {
        context.dataStore.edit { it[KEY_LAST_UNLOCKED_MS] = timestampMs }
    }

    suspend fun setActiveSessionRecovery(cycleId: Long, sessionStartMs: Long) {
        context.dataStore.edit {
            it[KEY_ACTIVE_CYCLE_ID] = cycleId
            it[KEY_ACTIVE_SESSION_MS] = sessionStartMs
        }
    }

    suspend fun setLastDisciplineShownDate(dateIso: String) {
        context.dataStore.edit { it[KEY_LAST_DISCIPLINE_DATE] = dateIso }
    }

    suspend fun setLastToolsTab(index: Int) {
        context.dataStore.edit { it[KEY_LAST_TOOLS_TAB] = index.toLong() }
    }
}
