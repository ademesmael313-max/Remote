package com.syinix.remote.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "syinix_remote")

/**
 * Remembers the TV the user actually has: IR profile (built-in or learned by
 * the code finder), the learned custom code table, plus the optional
 * Wi-Fi/ADB address for Android models.
 */
class PreferencesRepository(private val context: Context) {

    private object Keys {
        val TV_IP = stringPreferencesKey("tv_ip")
        val TV_MAC = stringPreferencesKey("tv_mac")
        val IR_PROFILE = stringPreferencesKey("ir_profile")
        val CUSTOM_IR = stringPreferencesKey("custom_ir_profile")
        val MODE = stringPreferencesKey("mode") // IR | WIFI_ADB
    }

    val tvIp: Flow<String> = context.dataStore.data.map { it[Keys.TV_IP] ?: "" }
    val tvMac: Flow<String> = context.dataStore.data.map { it[Keys.TV_MAC] ?: "" }

    /** Which built-in profile id is selected (ignored when a custom one exists). */
    val irProfile: Flow<String> =
        context.dataStore.data.map { it[Keys.IR_PROFILE] ?: IrProfile.DEFAULT.id }

    /** Serialised learned profile, empty until the code finder saves one. */
    val customIrProfile: Flow<String> = context.dataStore.data.map { it[Keys.CUSTOM_IR] ?: "" }

    // IR is the default: most Syinix TVs sold are non-Android LED/LCD sets.
    val mode: Flow<String> = context.dataStore.data.map { it[Keys.MODE] ?: "IR" }

    suspend fun saveTvIp(ip: String) { context.dataStore.edit { it[Keys.TV_IP] = ip.trim() } }
    suspend fun saveTvMac(mac: String) { context.dataStore.edit { it[Keys.TV_MAC] = mac.trim() } }
    suspend fun saveIrProfile(name: String) { context.dataStore.edit { it[Keys.IR_PROFILE] = name } }
    suspend fun saveCustomIrProfile(text: String) { context.dataStore.edit { it[Keys.CUSTOM_IR] = text } }
    suspend fun clearCustomIrProfile() { context.dataStore.edit { it.remove(Keys.CUSTOM_IR) } }
    suspend fun saveMode(mode: String) { context.dataStore.edit { it[Keys.MODE] = mode } }
}
