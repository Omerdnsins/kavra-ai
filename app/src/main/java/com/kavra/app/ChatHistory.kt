package com.kavra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatSession(
    val id: String,
    val title: String,
    val date: String,
    val messages: List<Pair<String, String>>
)

object ChatHistory {
    private fun p(c: Context) = c.getSharedPreferences("chat_history", Context.MODE_PRIVATE)

    fun saveSession(c: Context, id: String, messages: List<Pair<String, String>>) {
        if (messages.isEmpty()) return
        val firstUser = messages.firstOrNull { it.first == "user" }?.second
            ?.replace(Regex("\\[\\[img:[A-Za-z0-9]+\\]\\]"), "")?.trim()
            ?.take(45)?.ifEmpty { "Görsel Sohbet" } ?: "Sohbet"
        val dateStr = SimpleDateFormat("dd MMM HH:mm", Locale("tr")).format(Date())

        val arr = JSONArray(p(c).getString("sessions", "[]"))
        val newArr = JSONArray()

        val msgArr = JSONArray()
        for ((r, t) in messages.takeLast(60)) {
            msgArr.put(JSONObject().put("r", r).put("t", t))
        }
        val currentObj = JSONObject()
            .put("id", id)
            .put("title", firstUser)
            .put("date", dateStr)
            .put("messages", msgArr)
        newArr.put(currentObj)

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.optString("id") != id && newArr.length() < 30) {
                newArr.put(item)
            }
        }
        p(c).edit().putString("sessions", newArr.toString()).apply()
    }

    fun getAll(c: Context): List<ChatSession> {
        val out = ArrayList<ChatSession>()
        try {
            val arr = JSONArray(p(c).getString("sessions", "[]"))
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val msgArr = obj.getJSONArray("messages")
                val msgs = ArrayList<Pair<String, String>>()
                for (j in 0 until msgArr.length()) {
                    val m = msgArr.getJSONObject(j)
                    msgs.add(m.getString("r") to m.getString("t"))
                }
                out.add(
                    ChatSession(
                        obj.getString("id"),
                        obj.getString("title"),
                        obj.optString("date", ""),
                        msgs
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    fun deleteSession(c: Context, id: String) {
        val arr = JSONArray(p(c).getString("sessions", "[]"))
        val newArr = JSONArray()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.optString("id") != id) newArr.put(item)
        }
        p(c).edit().putString("sessions", newArr.toString()).apply()
    }
}
