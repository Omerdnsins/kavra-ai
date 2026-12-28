package com.kavra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object RemoteConfig {
    private const val CONFIG_URL = "https://raw.githubusercontent.com/Omerdnsins/kavra-ai/main/remote_config.json"

    private fun prefs(c: Context) = c.getSharedPreferences("remote_cfg", Context.MODE_PRIVATE)

    fun syncAsync(c: Context, onUpdated: (() -> Unit)? = null) {
        Thread {
            try {
                val conn = (URL(CONFIG_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    useCaches = false
                }
                if (conn.responseCode == 200) {
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    val obj = JSONObject(raw)
                    prefs(c).edit()
                        .putString("bg_color", obj.optString("bg_color", "#131314"))
                        .putString("accent_color", obj.optString("accent_color", "#2563EB"))
                        .putString("welcome_title", obj.optString("welcome_title", "Merhaba {name} 👋\nBugün ne öğrenelim?"))
                        .putBoolean("banner_active", obj.optBoolean("banner_active", false))
                        .putString("banner_text", obj.optString("banner_text", ""))
                        .putString("system_patch", obj.optString("system_patch", ""))
                        .putString("api_guide_steps", obj.optJSONArray("api_guide_steps")?.toString() ?: "")
                        .apply()
                    onUpdated?.invoke()
                }
            } catch (_: Exception) {}
        }.start()
    }

    fun bgColor(c: Context): String = prefs(c).getString("bg_color", "#131314") ?: "#131314"
    fun welcomeTitle(c: Context, name: String): String =
        (prefs(c).getString("welcome_title", "Merhaba {name} 👋\nBugün ne öğrenelim?") ?: "")
            .replace("{name}", name)
    fun bannerActive(c: Context): Boolean = prefs(c).getBoolean("banner_active", false)
    fun bannerText(c: Context): String = prefs(c).getString("banner_text", "") ?: ""
    fun systemPatch(c: Context): String = prefs(c).getString("system_patch", "") ?: ""

    fun apiGuideSteps(c: Context): List<String> {
        val raw = prefs(c).getString("api_guide_steps", "") ?: ""
        if (raw.isNotEmpty()) {
            try {
                val arr = JSONArray(raw)
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) list.add(arr.getString(i))
                if (list.isNotEmpty()) return list
            } catch (_: Exception) {}
        }
        return listOf(
            "1. Aşağıdaki 'Google AI Studio Aç' butonuna dokun ve Gmail hesabınla giriş yap.",
            "2. Açılan sayfada 'Create API key' (API anahtarı oluştur) butonuna bas.",
            "3. Oluşan 'AIza...' ile başlayan anahtarı kopyala.",
            "4. Kavra AI uygulamasına dönüp 'Yapıştır' ve 'Doğrula & Kaydet' butonuna bas."
        )
    }
}
