package cn.local.waves.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferences: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class Settings(
    val bgSignIn: Boolean = false,
    val bgEnergy: Boolean = false,
    val bgKeepAlive: Boolean = false,
    val bgSeason: Boolean = false,
    val energyThresholdMin: Int = 30,
    val maskFeatureCode: Boolean = true,
    val wavesToken: String = "",
    val uploadHideUid: Boolean = true,
    val uploadConsentTs: Long = 0L,
) {
    val hasWavesToken: Boolean get() = wavesToken.isNotBlank()
}

class SettingsStore(context: Context) {

    private val store = context.applicationContext.preferences

    val settings: Flow<Settings> = store.data.map { prefs ->
        Settings(
            bgSignIn = prefs[KEY_SIGN_IN] ?: false,
            bgEnergy = prefs[KEY_ENERGY] ?: false,
            bgKeepAlive = prefs[KEY_KEEPALIVE] ?: false,
            bgSeason = prefs[KEY_SEASON] ?: false,
            energyThresholdMin = prefs[KEY_THRESHOLD] ?: 30,
            maskFeatureCode = prefs[KEY_MASK_CODE] ?: true,
            wavesToken = prefs[KEY_WAVES_TOKEN] ?: "",
            uploadHideUid = prefs[KEY_HIDE_UID] ?: true,
            uploadConsentTs = prefs[KEY_CONSENT_TS] ?: 0L,
        )
    }

    suspend fun setSignIn(value: Boolean) = mutate { it[KEY_SIGN_IN] = value }

    suspend fun setEnergy(value: Boolean) = mutate { it[KEY_ENERGY] = value }

    suspend fun setKeepAlive(value: Boolean) = mutate { it[KEY_KEEPALIVE] = value }

    suspend fun setSeason(value: Boolean) = mutate { it[KEY_SEASON] = value }

    suspend fun setThreshold(minutes: Int) = mutate { it[KEY_THRESHOLD] = minutes }

    suspend fun setMaskFeatureCode(value: Boolean) = mutate { it[KEY_MASK_CODE] = value }

    suspend fun setWavesToken(value: String) = mutate { it[KEY_WAVES_TOKEN] = value.trim() }

    suspend fun setHideUid(value: Boolean) = mutate { it[KEY_HIDE_UID] = value }

    suspend fun setConsent(ts: Long) = mutate { it[KEY_CONSENT_TS] = ts }

    private suspend fun mutate(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        store.edit { prefs -> block(prefs) }
    }

    private companion object {
        val KEY_SIGN_IN = booleanPreferencesKey("bg_sign_in")
        val KEY_ENERGY = booleanPreferencesKey("bg_energy")
        val KEY_KEEPALIVE = booleanPreferencesKey("bg_keepalive")
        val KEY_SEASON = booleanPreferencesKey("bg_season")
        val KEY_THRESHOLD = intPreferencesKey("energy_threshold_min")
        val KEY_MASK_CODE = booleanPreferencesKey("mask_feature_code")
        val KEY_WAVES_TOKEN = stringPreferencesKey("waves_token")
        val KEY_HIDE_UID = booleanPreferencesKey("upload_hide_uid")
        val KEY_CONSENT_TS = longPreferencesKey("upload_consent_ts")
    }
}
