package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DnsCategory
import com.example.model.DnsProtocol
import com.example.model.DnsServer
import com.example.model.PresetDnsServers
import com.example.model.RoutingScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.arenaDataStore: DataStore<Preferences> by preferencesDataStore(name = "arena_guard_prefs")

data class StoredSettings(
    val selectedServerId: String = "electro",
    val protocol: DnsProtocol = DnsProtocol.UDP,
    val routingScope: RoutingScope = RoutingScope.ALL_APPS,
    val autoReconnect: Boolean = true,
    val vpnDisclosureAccepted: Boolean = false,
    val manualCarrierName: String? = null,
    val customServers: List<DnsServer> = emptyList(),
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_SERVER_ID = stringPreferencesKey("selected_server_id")
        val PROTOCOL = stringPreferencesKey("dns_protocol")
        val ROUTING_SCOPE = stringPreferencesKey("routing_scope")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val VPN_DISCLOSURE_ACCEPTED = booleanPreferencesKey("vpn_disclosure_accepted")
        val MANUAL_CARRIER_NAME = stringPreferencesKey("manual_carrier_name")
        val CUSTOM_SERVERS_JSON = stringPreferencesKey("custom_servers_json")
    }

    val settingsFlow: Flow<StoredSettings> = context.arenaDataStore.data.map { prefs ->
        val protocolName = prefs[Keys.PROTOCOL] ?: DnsProtocol.UDP.name
        val scopeName = prefs[Keys.ROUTING_SCOPE] ?: RoutingScope.ALL_APPS.name
        val customJson = prefs[Keys.CUSTOM_SERVERS_JSON] ?: "[]"

        StoredSettings(
            selectedServerId = prefs[Keys.SELECTED_SERVER_ID] ?: PresetDnsServers.DEFAULT_SERVERS.first().id,
            protocol = runCatching { DnsProtocol.valueOf(protocolName) }.getOrDefault(DnsProtocol.UDP),
            routingScope = runCatching { RoutingScope.valueOf(scopeName) }.getOrDefault(RoutingScope.ALL_APPS),
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            vpnDisclosureAccepted = prefs[Keys.VPN_DISCLOSURE_ACCEPTED] ?: false,
            manualCarrierName = prefs[Keys.MANUAL_CARRIER_NAME]?.takeIf { it.isNotBlank() },
            customServers = decodeCustomServers(customJson),
        )
    }

    suspend fun setSelectedServer(serverId: String) {
        context.arenaDataStore.edit { it[Keys.SELECTED_SERVER_ID] = serverId }
    }

    suspend fun setProtocol(protocol: DnsProtocol) {
        context.arenaDataStore.edit { it[Keys.PROTOCOL] = protocol.name }
    }

    suspend fun setRoutingScope(scope: RoutingScope) {
        context.arenaDataStore.edit { it[Keys.ROUTING_SCOPE] = scope.name }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.arenaDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setVpnDisclosureAccepted(accepted: Boolean) {
        context.arenaDataStore.edit { it[Keys.VPN_DISCLOSURE_ACCEPTED] = accepted }
    }

    suspend fun setManualCarrierName(name: String?) {
        context.arenaDataStore.edit {
            if (name.isNullOrBlank()) {
                it.remove(Keys.MANUAL_CARRIER_NAME)
            } else {
                it[Keys.MANUAL_CARRIER_NAME] = name
            }
        }
    }

    suspend fun saveCustomServer(server: DnsServer) {
        context.arenaDataStore.edit { prefs ->
            val current = decodeCustomServers(prefs[Keys.CUSTOM_SERVERS_JSON] ?: "[]").toMutableList()
            val idx = current.indexOfFirst { it.id == server.id }
            if (idx >= 0) {
                current[idx] = server
            } else {
                current.add(server)
            }
            prefs[Keys.CUSTOM_SERVERS_JSON] = encodeCustomServers(current)
        }
    }

    suspend fun deleteCustomServer(serverId: String) {
        context.arenaDataStore.edit { prefs ->
            val current = decodeCustomServers(prefs[Keys.CUSTOM_SERVERS_JSON] ?: "[]")
                .filterNot { it.id == serverId }
            prefs[Keys.CUSTOM_SERVERS_JSON] = encodeCustomServers(current)
            if (prefs[Keys.SELECTED_SERVER_ID] == serverId) {
                prefs[Keys.SELECTED_SERVER_ID] = PresetDnsServers.DEFAULT_SERVERS.first().id
            }
        }
    }

    private fun encodeCustomServers(servers: List<DnsServer>): String {
        val array = JSONArray()
        servers.forEach { s ->
            val obj = JSONObject().apply {
                put("id", s.id)
                put("nameFa", s.nameFa)
                put("subtitle", s.subtitle)
                put("primaryDns", s.primaryDns)
                put("secondaryDns", s.secondaryDns)
                put("dohUrl", s.dohUrl ?: "")
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeCustomServers(json: String): List<DnsServer> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val doh = obj.optString("dohUrl").ifBlank { null }
                    add(
                        DnsServer(
                            id = obj.getString("id"),
                            nameFa = obj.getString("nameFa"),
                            subtitle = obj.optString("subtitle", "Custom DNS"),
                            primaryDns = obj.getString("primaryDns"),
                            secondaryDns = obj.optString("secondaryDns", ""),
                            dohUrl = doh,
                            category = DnsCategory.CUSTOM,
                            isCustom = true,
                            badgeFa = "سرور دلخواه",
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
