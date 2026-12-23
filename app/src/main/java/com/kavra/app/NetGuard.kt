package com.kavra.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager

// Okul (FATIH) aginda yapay zeka istegi gonderilmez
object NetGuard {
    @Suppress("DEPRECATION")
    fun check(c: Context) {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val wifi = cm.allNetworks.any {
            cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        if (!wifi) return
        val wm = c.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val granted = c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val raw = if (granted) wm.connectionInfo?.ssid.orEmpty() else ""
        val name = raw.trim('"').replace('İ', 'i').replace('ı', 'i').lowercase(java.util.Locale.ROOT)
        check(name.isNotEmpty() && !name.contains("unknown ssid")) {
            "Wi-Fi adı okunamadı. Uygulamaya kesin konum izni ver ve konumu aç."
        }
        check(!name.contains("fatih") && !name.startsWith("meb")) {
            "Okul ağında Kavra kapalı."
        }
    }
}
