package com.kavra.app

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// Gemini ile dogal ses uretir (WAV dosyasi)
object GeminiTts {
    private const val URL_TTS = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash-lite-tts:generateContent"

    fun synth(c: Context, text: String): File? = runCatching {
        KeyVault.use(c) { key ->
            val voice = JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", "Kore"))
            val body = JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))))
                .put("generationConfig", JSONObject()
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put("speechConfig", JSONObject().put("voiceConfig", voice)))
            val con = URL(URL_TTS).openConnection() as HttpURLConnection
            try {
                con.requestMethod = "POST"
                con.connectTimeout = 8000
                con.readTimeout = 25000
                con.doOutput = true
                con.setRequestProperty("Content-Type", "application/json")
                con.setRequestProperty("x-goog-api-key", key)
                con.outputStream.use { it.write(body.toString().toByteArray()) }
                val res = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
                val data = res.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                    .getJSONArray("parts").getJSONObject(0).getJSONObject("inlineData").getString("data")
                File(c.cacheDir, "ses.wav").apply { writeBytes(Base64.decode(data, Base64.DEFAULT)) }
            } finally {
                con.disconnect()
            }
        }
    }.getOrNull()
}
