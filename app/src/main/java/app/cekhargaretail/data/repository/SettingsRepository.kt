package app.cekhargaretail.data.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.cekhargaretail.domain.model.AppSettings
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.domain.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "cekharga_settings")

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val preferredRetailer = stringPreferencesKey("preferred_retailer")
        val freshnessHours = intPreferencesKey("freshness_hours")
        val warningDays = intPreferencesKey("warning_days")
        val soundEnabled = booleanPreferencesKey("sound_enabled")
        val hapticsEnabled = booleanPreferencesKey("haptics_enabled")
        val continuousScan = booleanPreferencesKey("continuous_scan")
        val memberAlfamidi = booleanPreferencesKey("member_alfamidi")
        val memberIndomaret = booleanPreferencesKey("member_indomaret")
        val themeMode = stringPreferencesKey("theme_mode")
        val lastProductSyncAt = longPreferencesKey("last_product_sync_at")
        val profileName = stringPreferencesKey("profile_name")

        fun branch(retailerId: String) = stringPreferencesKey("branch_$retailerId")
    }

    val settings: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map(::toSettings)

    suspend fun current(): AppSettings = settings.first()

    suspend fun setPreferredRetailer(retailerId: String) {
        if (!Retailers.isValid(retailerId)) return
        dataStore.edit { it[Keys.preferredRetailer] = retailerId }
    }

    suspend fun setBranch(retailerId: String, branchId: String?) {
        if (!Retailers.isValid(retailerId)) return
        dataStore.edit { preferences ->
            if (branchId.isNullOrBlank()) {
                preferences.remove(Keys.branch(retailerId))
            } else {
                preferences[Keys.branch(retailerId)] = branchId
            }
        }
    }

    suspend fun setFreshness(freshnessHours: Int, warningDays: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.freshnessHours] = freshnessHours.coerceIn(1, 720)
            preferences[Keys.warningDays] = warningDays.coerceIn(1, 90)
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.soundEnabled] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.hapticsEnabled] = enabled }
    }

    suspend fun setContinuousScan(enabled: Boolean) {
        dataStore.edit { it[Keys.continuousScan] = enabled }
    }

    suspend fun setMember(retailerId: String, enabled: Boolean) {
        val key = when (retailerId) {
            Retailers.ALFAMIDI -> Keys.memberAlfamidi
            Retailers.INDOMARET -> Keys.memberIndomaret
            else -> return
        }
        dataStore.edit { it[key] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.themeMode] = mode.name }
    }

    suspend fun setLastProductSyncAt(value: Long) {
        dataStore.edit { it[Keys.lastProductSyncAt] = value }
    }

    suspend fun setProfileName(name: String) {
        dataStore.edit { preferences ->
            val clean = name.trim().take(40)
            if (clean.isEmpty()) {
                preferences.remove(Keys.profileName)
            } else {
                preferences[Keys.profileName] = clean
            }
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun toSettings(preferences: Preferences): AppSettings {
        val branchIds = Retailers.all.mapNotNull { retailer ->
            preferences[Keys.branch(retailer.id)]
                ?.takeIf { it.isNotBlank() }
                ?.let { retailer.id to it }
        }.toMap()
        val preferred = preferences[Keys.preferredRetailer]
            ?.takeIf { Retailers.isValid(it) }
            ?: Retailers.ALFAMIDI
        val theme = preferences[Keys.themeMode]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        return AppSettings(
            preferredRetailerId = preferred,
            branchIds = branchIds,
            freshnessHours = (preferences[Keys.freshnessHours] ?: 24).coerceIn(1, 720),
            warningDays = (preferences[Keys.warningDays] ?: 7).coerceIn(1, 90),
            soundEnabled = preferences[Keys.soundEnabled] ?: true,
            hapticsEnabled = preferences[Keys.hapticsEnabled] ?: true,
            continuousScan = preferences[Keys.continuousScan] ?: false,
            memberAlfamidi = preferences[Keys.memberAlfamidi] ?: false,
            memberIndomaret = preferences[Keys.memberIndomaret] ?: false,
            themeMode = theme,
            lastProductSyncAt = preferences[Keys.lastProductSyncAt]?.takeIf { it > 0L },
            profileName = preferences[Keys.profileName].orEmpty(),
        )
    }
}
