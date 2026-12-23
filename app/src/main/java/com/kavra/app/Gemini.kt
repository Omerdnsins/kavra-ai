package com.kavra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

data class MediaAttachment(
    val id: String,
    val mimeType: String,
    val base64: String,
    val label: String
)

object ImageStore {
    private val map = HashMap<String, MediaAttachment>()
    fun put(att: MediaAttachment) { map[att.id] = att }
    fun get(id: String): MediaAttachment? = map[id]
    fun clear() { map.clear() }
}

object Gemini {
    private const val URL_STR =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"
    private val mediaRe = Regex("\\[\\[media:([A-Za-z0-9]+)\\]\\]")

    fun chat(ctx: Context, system: String, history: List<Pair<String, String>>): String {
        NetGuard.check(ctx)
        return KeyVault.use(ctx) { key -> call(key, system, history) }
            ?: throw IllegalStateException("API anahtarı yok. Ayarlar'dan ekleyebilirsin.")
    }

    fun testKey(ctx: Context, key: String): String =
        NetGuard.check(ctx).let { call(key.trim(), "Sadece tek kelime cevap ver.", listOf("user" to "Merhaba de.")) }

    fun friendly(e: Throwable): String {
        val m = e.message ?: ""
        return when {
            e is UnknownHostException || e is SocketTimeoutException || e is ConnectException ->
                "İnternet bağlantısı yok ya da çok yavaş. Bağlantını kontrol edip tekrar dene."
            m.contains("HTTP 400") && m.contains("API key", true) ->
                "Anahtar geçersiz görünüyor. Ayarlar'dan anahtarı yeniden gir."
            m.contains("HTTP 403") -> "Bu anahtarla erişim reddedildi. Yeni bir anahtar oluşturup gir."
            m.contains("HTTP 429") -> "Kullanım sınırına ulaştın. Biraz bekleyip tekrar dene."
            m.contains("HTTP 5") -> "Google tarafında geçici bir sorun var. Birazdan tekrar dene."
            else -> if (m.isBlank()) "Bilinmeyen bir hata oluştu." else m
        }
    }

    private fun call(key: String, system: String, history: List<Pair<String, String>>): String {
        val body = JSONObject()
        body.put(
            "systemInstruction",
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system)))
        )
        val contents = JSONArray()
        for ((idx, pair) in history.withIndex()) {
            val role = pair.first
            val text = pair.second
            val parts = JSONArray()
            if (idx >= history.size - 6) {
                for (m in mediaRe.findAll(text)) {
                    val att = ImageStore.get(m.groupValues[1])
                    if (att != null) {
                        parts.put(
                            JSONObject().put(
                                "inline_data",
                                JSONObject().put("mime_type", att.mimeType).put("data", att.base64)
                            )
                        )
                    }
                }
            }
            val clean = mediaRe.replace(text, "").trim()
            parts.put(JSONObject().put("text", if (clean.isEmpty()) "(ekli dosya)" else clean))
            contents.put(JSONObject().put("role", role).put("parts", parts))
        }
        body.put("contents", contents)

        val conn = URL(URL_STR).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20000
            conn.readTimeout = 120000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("x-goog-api-key", key)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val txt = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = try {
                    JSONObject(txt).getJSONObject("error").getString("message")
                } catch (e: Exception) { txt.take(200) }
                throw RuntimeException("HTTP $code: $msg")
            }
            val cands = JSONObject(txt).optJSONArray("candidates")
            val outParts = cands?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                ?: throw RuntimeException("Boş yanıt geldi (içerik filtrelenmiş olabilir). Soruyu başka şekilde sor.")
            val sb = StringBuilder()
            for (i in 0 until outParts.length()) sb.append(outParts.getJSONObject(i).optString("text"))
            return sb.toString().trim()
        } finally {
            conn.disconnect()
        }
    }
}
