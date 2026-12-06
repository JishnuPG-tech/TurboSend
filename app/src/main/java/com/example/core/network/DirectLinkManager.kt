package com.example.core.network

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class WifiDirectQrPayload(
    val ssid: String,
    val pass: String,
    val ip: String = "192.168.49.1",
    val port: Int = 53317,
    val fp: String = "",
    val name: String = "Device"
) {
    fun toJson(): String = runCatching { Json.encodeToString(this) }.getOrDefault("")

    companion object {
        fun fromJson(raw: String): WifiDirectQrPayload? = runCatching {
            Json { ignoreUnknownKeys = true }.decodeFromString<WifiDirectQrPayload>(raw)
        }.getOrNull()
    }
}

sealed interface DirectLinkState {
    data object Idle : DirectLinkState
    data class Active5GhzGroup(val ssid: String?, val passphrase: String?) : DirectLinkState
    data class ActiveHotspot(val ssid: String, val passphrase: String) : DirectLinkState
    data class Error(val message: String) : DirectLinkState
}

/**
 * Manages high-speed 5 GHz Wi-Fi Direct (GROUP_OWNER_BAND_5GHZ) with LocalOnlyHotspot fallback.
 */
class DirectLinkManager(private val context: Context) {
    private val _state = MutableStateFlow<DirectLinkState>(DirectLinkState.Idle)
    val state: StateFlow<DirectLinkState> = _state.asStateFlow()

    private var hotspotReservation: WifiManager.LocalOnlyHotspotReservation? = null
    private var p2pNetworkCallback: ConnectivityManager.NetworkCallback? = null

    fun connectTo5GhzGroup(ssid: String, passphrase: String, onConnected: () -> Unit = {}) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val specifier = WifiNetworkSpecifier.Builder()
            .setSsid(ssid)
            .setWpa2Passphrase(passphrase)
            .build()
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .setNetworkSpecifier(specifier)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                cm.bindProcessToNetwork(network)
                onConnected()
            }

            override fun onUnavailable() {
                _state.value = DirectLinkState.Error("5 GHz group connection declined or unavailable")
            }
        }
        p2pNetworkCallback = cb
        cm.requestNetwork(request, cb)
    }

    @SuppressLint("MissingPermission")
    fun start5GhzWifiDirectGroup() {
        try {
            val manager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
            if (manager == null) {
                startLocalOnlyHotspot()
                return
            }
            val channel = manager.initialize(context, Looper.getMainLooper(), null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val config = WifiP2pConfig.Builder()
                .setGroupOperatingBand(WifiP2pConfig.GROUP_OWNER_BAND_5GHZ)
                .enablePersistentMode(false)
                .build()
            manager.createGroup(channel, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    manager.requestGroupInfo(channel) { group ->
                        _state.value = DirectLinkState.Active5GhzGroup(
                            ssid = group?.networkName,
                            passphrase = group?.passphrase
                        )
                    }
                }

                override fun onFailure(reason: Int) {
                    startLocalOnlyHotspot()
                }
            })
        } else {
            manager.createGroup(channel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _state.value = DirectLinkState.Active5GhzGroup(null, null)
                }

                override fun onFailure(reason: Int) {
                    startLocalOnlyHotspot()
                }
            })
        }
        } catch (t: Throwable) {
            _state.value = DirectLinkState.Error(t.message ?: "Permission required for Wi-Fi Direct")
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocalOnlyHotspot() {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wifiManager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            _state.value = DirectLinkState.Error("LocalOnlyHotspot unavailable")
            return
        }
        wifiManager.startLocalOnlyHotspot(
            object : WifiManager.LocalOnlyHotspotCallback() {
                override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation) {
                    hotspotReservation = reservation
                    val config = reservation.softApConfiguration
                    val ssid = config.ssid ?: "TurboSend-5G"
                    val pass = config.passphrase ?: ""
                    _state.value = DirectLinkState.ActiveHotspot(ssid, pass)
                }

                override fun onFailed(reason: Int) {
                    _state.value = DirectLinkState.Error("Hotspot failed ($reason)")
                }
            },
            Handler(Looper.getMainLooper())
        )
        } catch (t: Throwable) {
            _state.value = DirectLinkState.Error(t.message ?: "Permission required for Hotspot")
        }
    }

    fun createQrPayload(selfName: String, port: Int, fingerprint: String): String? {
        val st = state.value
        val ip = NetworkUtils.getLocalLanIpv4Address() ?: "192.168.49.1"
        return when (st) {
            is DirectLinkState.Active5GhzGroup -> {
                val ssid = st.ssid ?: return null
                val pass = st.passphrase ?: ""
                WifiDirectQrPayload(
                    ssid = ssid,
                    pass = pass,
                    ip = ip,
                    port = port,
                    fp = fingerprint,
                    name = selfName
                ).toJson()
            }
            is DirectLinkState.ActiveHotspot -> {
                WifiDirectQrPayload(
                    ssid = st.ssid,
                    pass = st.passphrase,
                    ip = ip,
                    port = port,
                    fp = fingerprint,
                    name = selfName
                ).toJson()
            }
            else -> null
        }
    }

    fun stop() {
        p2pNetworkCallback?.let { cb ->
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { cm?.unregisterNetworkCallback(cb) }
            runCatching { cm?.bindProcessToNetwork(null) }
        }
        p2pNetworkCallback = null
        hotspotReservation?.close()
        hotspotReservation = null
        _state.value = DirectLinkState.Idle
    }
}
