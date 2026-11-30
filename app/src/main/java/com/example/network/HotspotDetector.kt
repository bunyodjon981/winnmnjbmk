package com.example.network

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.provider.Settings
import com.example.model.HotspotStatus
import java.net.Inet4Address
import java.net.NetworkInterface

object HotspotDetector {

    fun inspectHotspotStatus(context: Context): HotspotStatus {
        val apEnabledByReflection = checkWifiApReflection(context)
        var hotspotIp: String? = null
        var hotspotIface: String? = null
        var wifiClientIp: String? = null

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase()
                val ipv4List = iface.inetAddresses.toList()
                    .filterIsInstance<Inet4Address>()
                    .mapNotNull { it.hostAddress }
                    .filter { it != "127.0.0.1" }

                if (ipv4List.isEmpty()) continue
                val ip = ipv4List.first()

                val looksLikeApInterface =
                    name.startsWith("ap") ||
                        name.contains("swlan") ||
                        name.contains("softap") ||
                        name.contains("tether") ||
                        name.startsWith("rndis") ||
                        name == "wlan1" ||
                        name == "wlan2" ||
                        name.startsWith("wl0.") ||
                        name.startsWith("p2p-")

                val looksLikeApIp =
                    ip.startsWith("192.168.43.") ||
                        ip.startsWith("192.168.49.") ||
                        ip.startsWith("192.168.137.") ||
                        (ip.startsWith("192.168.") && ip.endsWith(".1")) ||
                        (ip.startsWith("172.20.10.") && ip.endsWith(".1"))

                if (looksLikeApInterface || (apEnabledByReflection == true && name.startsWith("wlan")) || looksLikeApIp) {
                    if (hotspotIp == null) {
                        hotspotIp = ip
                        hotspotIface = iface.name
                    }
                } else if (name.startsWith("wlan") || name.startsWith("eth")) {
                    if (wifiClientIp == null) {
                        wifiClientIp = ip
                    }
                }
            }
        } catch (_: Exception) {
        }

        val isHotspotOn = when {
            apEnabledByReflection == true && hotspotIp != null -> true
            apEnabledByReflection == true && wifiClientIp != null -> {
                hotspotIp = wifiClientIp
                true
            }
            hotspotIp != null -> true
            else -> false
        }

        val gatewayIp = detectWifiGatewayIp(context)

        return HotspotStatus(
            isHotspotOn = isHotspotOn,
            hotspotIp = hotspotIp,
            wifiClientIp = wifiClientIp,
            suggestedGatewayIp = gatewayIp,
            interfaceName = hotspotIface
        )
    }

    private fun checkWifiApReflection(context: Context): Boolean? {
        return try {
            val wifiManager =
                context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    ?: return null
            val method = wifiManager.javaClass.getDeclaredMethod("isWifiApEnabled")
            method.isAccessible = true
            method.invoke(wifiManager) as? Boolean
        } catch (_: Exception) {
            null
        }
    }

    private fun detectWifiGatewayIp(context: Context): String? {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm != null) {
                val activeNetwork = cm.activeNetwork
                val caps = cm.getNetworkCapabilities(activeNetwork)
                if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    val linkProps = cm.getLinkProperties(activeNetwork)
                    val routeGateway = linkProps?.routes
                        ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
                        ?.gateway?.hostAddress
                    if (!routeGateway.isNullOrBlank() && routeGateway != "0.0.0.0") {
                        return routeGateway
                    }
                }
            }
        } catch (_: Exception) {
        }
        @Suppress("DEPRECATION")
        return try {
            val wifiManager =
                context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val dhcp = wifiManager?.dhcpInfo
            val gw = dhcp?.gateway ?: 0
            if (gw != 0) {
                "${gw and 0xff}.${gw shr 8 and 0xff}.${gw shr 16 and 0xff}.${gw shr 24 and 0xff}"
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun openHotspotSettings(context: Context) {
        val tetherIntent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(
                "com.android.settings",
                "com.android.settings.TetherSettings"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(tetherIntent)
            return
        } catch (_: Exception) {
        }
        try {
            val wirelessIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(wirelessIntent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}
