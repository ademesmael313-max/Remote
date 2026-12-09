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

/** Remembers last TV IP, IR profile and MAC so the app auto-reconnects. */
class PreferencesRepository(private val context: Context) {

    private object Keys {
        val TV_IP = stringPreferencesKey("tv_ip")
        val TV_MAC = stringPreferencesKey("tv_mac")
        val IR_PROFILE = stringPreferencesKey("ir_profile")
        val MODE = stringPreferencesKey("mode") // WIFI_ADB | IR
    }

    val tvIp: Flow<String> = context.dataStore.data.map { it[Keys.TV_IP] ?: "" }
    val tvMac: Flow<String> = context.dataStore.data.map { it[Keys.TV_MAC] ?: "" }
    val irProfile: Flow<String> = context.dataStore.data.map { it[Keys.IR_PROFILE] ?: IrProfile.SYINIX_TCL.name }
    val mode: Flow<String> = context.dataStore.data.map { it[Keys.MODE] ?: "WIFI_ADB" }

    suspend fun saveTvIp(ip: String) { context.dataStore.edit { it[Keys.TV_IP] = ip.trim() } }
    suspend fun saveTvMac(mac: String) { context.dataStore.edit { it[Keys.TV_MAC] = mac.trim() } }
    suspend fun saveIrProfile(name: String) { context.dataStore.edit { it[Keys.IR_PROFILE] = name } }
    suspend fun saveMode(mode: String) { context.dataStore.edit { it[Keys.MODE] = mode } }
}
