package com.example.jaasremote.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.domain.model.UiStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private val Context.jaasDataStore: DataStore<Preferences> by preferencesDataStore(name = "jaas_remote_prefs")

/**
 * Local-only DataStore persistence for saved TVs and P1 preferences.
 * Zero cloud sync, zero analytics, zero sensitive private keys stored here.
 */
@Singleton
class JaasPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val SAVED_DEVICES_JSON = stringPreferencesKey("saved_devices_json")
        val SELECTED_DEVICE_ID = stringPreferencesKey("selected_device_id")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val AUTO_CONNECT = booleanPreferencesKey("auto_connect")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val TOUCHPAD_SENSITIVITY = androidx.datastore.preferences.core.floatPreferencesKey("touchpad_sensitivity")
        val SHOW_FAVORITE_APPS_STRIP = booleanPreferencesKey("show_favorite_apps_strip")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val PREFERRED_TRANSPORT = stringPreferencesKey("preferred_transport")
        val LAST_BT_HOST_ADDRESS = stringPreferencesKey("last_bt_host_address")
        val LAST_BT_HOST_NAME = stringPreferencesKey("last_bt_host_name")
        val BT_HID_AVAILABLE = stringPreferencesKey("bt_hid_available")
        val ACTIVE_INPUT_PROFILE_ID = stringPreferencesKey("active_input_profile_id")
        val USE_PHONE_VOLUME_KEYS = booleanPreferencesKey("use_phone_volume_keys")
    }

    val devicesFlow: Flow<List<TvDevice>> = context.jaasDataStore.data.map { prefs ->
        decodeDevices(prefs[Keys.SAVED_DEVICES_JSON].orEmpty())
    }

    val activeInputProfileIdFlow: Flow<String> = context.jaasDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_INPUT_PROFILE_ID]?.takeIf { it.isNotBlank() }
            ?: com.example.jaasremote.domain.model.InputStudioProfile.ID_STD_KB
    }

    val settingsFlow: Flow<AppSettings> = context.jaasDataStore.data.map { prefs ->
        AppSettings(
            selectedDeviceId = prefs[Keys.SELECTED_DEVICE_ID],
            uiStyle = prefs[Keys.UI_STYLE]?.let { raw ->
                runCatching { UiStyle.valueOf(raw) }.getOrNull()
            } ?: UiStyle.CLASSIC,
            autoConnect = prefs[Keys.AUTO_CONNECT] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            touchpadSensitivity = (prefs[Keys.TOUCHPAD_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.0f),
            showFavoriteAppsStrip = prefs[Keys.SHOW_FAVORITE_APPS_STRIP] ?: true,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID]?.takeIf { it.isNotBlank() } ?: RemoteProfile.ID_STANDARD,
            themeMode = prefs[Keys.APP_THEME_MODE]?.let { raw ->
                runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
            } ?: AppThemeMode.SYSTEM,
            preferredTransport = prefs[Keys.PREFERRED_TRANSPORT]?.let { raw ->
                runCatching { RemoteTransport.valueOf(raw) }.getOrNull()
            } ?: RemoteTransport.BLUETOOTH,
            lastBtHostAddress = prefs[Keys.LAST_BT_HOST_ADDRESS]?.takeIf { it.isNotBlank() },
            lastBtHostName = prefs[Keys.LAST_BT_HOST_NAME]?.takeIf { it.isNotBlank() },
            btHidAvailable = when (prefs[Keys.BT_HID_AVAILABLE]) {
                "true" -> true
                "false" -> false
                else -> null
            },
            usePhoneVolumeKeys = prefs[Keys.USE_PHONE_VOLUME_KEYS] ?: true,
        )
    }

    suspend fun upsertDevice(device: TvDevice, select: Boolean = true) {
        context.jaasDataStore.edit { prefs ->
            val current = decodeDevices(prefs[Keys.SAVED_DEVICES_JSON].orEmpty()).toMutableList()
            val existingIdx = current.indexOfFirst { it.id == device.id || it.host == device.host }
            if (existingIdx >= 0) {
                val old = current[existingIdx]
                current[existingIdx] = device.copy(
                    isPaired = device.isPaired || old.isPaired,
                    lastConnectedProtocol = device.lastConnectedProtocol ?: old.lastConnectedProtocol,
                    lastConnectedAtMs = maxOf(device.lastConnectedAtMs, old.lastConnectedAtMs),
                )
            } else {
                current.add(device)
            }
            prefs[Keys.SAVED_DEVICES_JSON] = encodeDevices(current)
            if (select) {
                prefs[Keys.SELECTED_DEVICE_ID] = device.id
            }
        }
    }

    suspend fun selectDevice(deviceId: String) {
        context.jaasDataStore.edit { prefs ->
            prefs[Keys.SELECTED_DEVICE_ID] = deviceId
        }
    }

    suspend fun markDeviceConnected(deviceId: String, protocol: ActiveProtocol, isPaired: Boolean? = null) {
        context.jaasDataStore.edit { prefs ->
            val current = decodeDevices(prefs[Keys.SAVED_DEVICES_JSON].orEmpty()).toMutableList()
            val idx = current.indexOfFirst { it.id == deviceId }
            if (idx >= 0) {
                val old = current[idx]
                current[idx] = old.copy(
                    lastConnectedProtocol = protocol,
                    lastConnectedAtMs = System.currentTimeMillis(),
                    isPaired = isPaired ?: old.isPaired,
                )
                prefs[Keys.SAVED_DEVICES_JSON] = encodeDevices(current)
            }
        }
    }

    suspend fun updateDeviceProtocol(deviceId: String, protocolType: ProtocolType) {
        context.jaasDataStore.edit { prefs ->
            val current = decodeDevices(prefs[Keys.SAVED_DEVICES_JSON].orEmpty()).toMutableList()
            val idx = current.indexOfFirst { it.id == deviceId }
            if (idx >= 0) {
                current[idx] = current[idx].copy(preferredProtocol = protocolType)
                prefs[Keys.SAVED_DEVICES_JSON] = encodeDevices(current)
            }
        }
    }

    suspend fun updateDeviceHost(deviceId: String, newHost: String) {
        if (newHost.isBlank()) return
        context.jaasDataStore.edit { prefs ->
            val current = decodeDevices(prefs[Keys.SAVED_DEVICES_JSON].orEmpty()).toMutableList()
            val idx = current.indexOfFirst { it.id == deviceId }
            if (idx >= 0) {
                current[idx] = current[idx].copy(host = newHost.trim())
                prefs[Keys.SAVED_DEVICES_JSON] = encodeDevices(current)
            }
        }
    }

    suspend fun removeDevice(deviceId: String) {
        context.jaasDataStore.edit { prefs ->
            val updated = decodeDevices(prefs[Keys.SAVED_DEVICES_JSON].orEmpty())
                .filterNot { it.id == deviceId }
            prefs[Keys.SAVED_DEVICES_JSON] = encodeDevices(updated)
            if (prefs[Keys.SELECTED_DEVICE_ID] == deviceId) {
                val nextId = updated.firstOrNull()?.id
                if (nextId != null) {
                    prefs[Keys.SELECTED_DEVICE_ID] = nextId
                } else {
                    prefs.remove(Keys.SELECTED_DEVICE_ID)
                }
            }
        }
    }

    suspend fun setUiStyle(style: UiStyle) {
        context.jaasDataStore.edit { it[Keys.UI_STYLE] = style.name }
    }

    suspend fun setAutoConnect(enabled: Boolean) {
        context.jaasDataStore.edit { it[Keys.AUTO_CONNECT] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.jaasDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.jaasDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.jaasDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setTouchpadSensitivity(value: Float) {
        context.jaasDataStore.edit { it[Keys.TOUCHPAD_SENSITIVITY] = value.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setShowFavoriteAppsStrip(enabled: Boolean) {
        context.jaasDataStore.edit { it[Keys.SHOW_FAVORITE_APPS_STRIP] = enabled }
    }

    suspend fun setActiveProfileId(profileId: String) {
        context.jaasDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    private fun encodeDevices(devices: List<TvDevice>): String {
        val arr = JSONArray()
        for (d in devices) {
            val obj = JSONObject().apply {
                put("id", d.id)
                put("name", d.name)
                put("host", d.host)
                put("model", d.model)
                put("preferredProtocol", d.preferredProtocol.name)
                put("miLinkPort", d.miLinkPort)
                put("remotePort", d.remotePort)
                put("pairingPort", d.pairingPort)
                put("isPaired", d.isPaired)
                d.lastConnectedProtocol?.let { put("lastConnectedProtocol", it.name) }
                put("lastConnectedAtMs", d.lastConnectedAtMs)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.jaasDataStore.edit { it[Keys.APP_THEME_MODE] = mode.name }
    }

    suspend fun setPreferredTransport(transport: RemoteTransport) {
        context.jaasDataStore.edit { it[Keys.PREFERRED_TRANSPORT] = transport.name }
    }

    suspend fun setLastBtHost(address: String?, name: String?) {
        context.jaasDataStore.edit { prefs ->
            if (address.isNullOrBlank()) {
                prefs.remove(Keys.LAST_BT_HOST_ADDRESS)
                prefs.remove(Keys.LAST_BT_HOST_NAME)
            } else {
                prefs[Keys.LAST_BT_HOST_ADDRESS] = address
                prefs[Keys.LAST_BT_HOST_NAME] = name.orEmpty().ifBlank { "Bluetooth TV" }
            }
        }
    }

    suspend fun setBtHidAvailable(available: Boolean?) {
        context.jaasDataStore.edit { prefs ->
            when (available) {
                true -> prefs[Keys.BT_HID_AVAILABLE] = "true"
                false -> prefs[Keys.BT_HID_AVAILABLE] = "false"
                null -> prefs.remove(Keys.BT_HID_AVAILABLE)
            }
        }
    }

    suspend fun setActiveInputProfileId(profileId: String) {
        context.jaasDataStore.edit { it[Keys.ACTIVE_INPUT_PROFILE_ID] = profileId }
    }

    suspend fun setUsePhoneVolumeKeys(enabled: Boolean) {
        context.jaasDataStore.edit { it[Keys.USE_PHONE_VOLUME_KEYS] = enabled }
    }

    private fun decodeDevices(json: String): List<TvDevice> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val prefProto = runCatching {
                        ProtocolType.valueOf(obj.optString("preferredProtocol", ProtocolType.AUTO.name))
                    }.getOrDefault(ProtocolType.AUTO)
                    val lastProto = obj.optString("lastConnectedProtocol").takeIf { it.isNotBlank() }?.let {
                        runCatching { ActiveProtocol.valueOf(it) }.getOrNull()
                    }
                    add(
                        TvDevice(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            host = obj.getString("host"),
                            model = obj.optString("model", "MIBOX4"),
                            preferredProtocol = prefProto,
                            miLinkPort = obj.optInt("miLinkPort", TvDevice.DEFAULT_MILINK_PORT),
                            remotePort = obj.optInt("remotePort", TvDevice.DEFAULT_REMOTE_PORT),
                            pairingPort = obj.optInt("pairingPort", TvDevice.DEFAULT_PAIRING_PORT),
                            isPaired = obj.optBoolean("isPaired", false),
                            lastConnectedProtocol = lastProto,
                            lastConnectedAtMs = obj.optLong("lastConnectedAtMs", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
